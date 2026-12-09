package com.glowstudio.backend.ai.rag.extraction;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

@Service
public class DocumentExtractionService {

    private static final long MAX_FILE_SIZE =
            5L * 1024 * 1024;

    private static final int MAX_PDF_PAGES = 100;

    private static final int MAX_TEXT_LENGTH = 60_000;

    public ExtractedDocument extract(
            MultipartFile file) {

        validateFile(file);

        String fileName =
                sanitizeFileName(
                        file.getOriginalFilename()
                );

        String extension =
                getExtension(fileName);

        try {

            byte[] bytes = file.getBytes();

            String contentHash =
                    calculateHash(bytes);

            List<ExtractedSection> sections;

            String contentType;

            switch (extension) {

                case "pdf" -> {

                    validatePdfSignature(bytes);

                    sections = extractPdf(bytes);

                    contentType = "application/pdf";
                }

                case "docx" -> {

                    validateDocxSignature(bytes);

                    sections = extractDocx(bytes);

                    contentType =
                            "application/vnd.openxmlformats-officedocument"
                            + ".wordprocessingml.document";
                }

                case "txt" -> {

                    sections = extractText(bytes);

                    contentType = "text/plain";
                }

                default -> throw
                        new ResponseStatusException(

                                HttpStatus.UNSUPPORTED_MEDIA_TYPE,

                                "Only PDF, DOCX and TXT files are supported"
                        );
            }

            validateExtractedSections(sections);

            return new ExtractedDocument(

                    fileName,

                    contentType,

                    contentHash,

                    bytes.length,

                    List.copyOf(sections)
            );

        } catch (ResponseStatusException exception) {

            throw exception;

        } catch (IOException | RuntimeException exception) {

            throw new ResponseStatusException(

                    HttpStatus.UNPROCESSABLE_CONTENT,

                    "Unable to extract text from the uploaded document"
            );
        }
    }

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Please upload a non-empty document"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {

            throw new ResponseStatusException(

                    HttpStatus.CONTENT_TOO_LARGE,

                    "Maximum document size is 5 MB"
            );
        }
    }

    private String sanitizeFileName(
            String originalName) {

        if (originalName == null
                || originalName.isBlank()) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Document file name is required"
            );
        }

        String normalized =
                originalName.replace('\\', '/');

        String fileName =
                normalized.substring(
                        normalized.lastIndexOf('/') + 1
                );

        fileName = fileName.replaceAll(
                "\\p{Cntrl}",
                ""
        ).trim();

        if (fileName.isBlank()
                || fileName.length() > 200) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Invalid document file name"
            );
        }

        return fileName;
    }

    private String getExtension(String fileName) {

        int position = fileName.lastIndexOf('.');

        if (position <= 0
                || position == fileName.length() - 1) {

            throw new ResponseStatusException(

                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,

                    "Document extension is required"
            );
        }

        return fileName.substring(position + 1)
                .toLowerCase(Locale.ROOT);
    }

    private void validatePdfSignature(byte[] bytes) {

        if (bytes.length < 5

                || bytes[0] != '%'

                || bytes[1] != 'P'

                || bytes[2] != 'D'

                || bytes[3] != 'F'

                || bytes[4] != '-') {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Uploaded file is not a valid PDF"
            );
        }
    }

    private void validateDocxSignature(byte[] bytes) {

        if (bytes.length < 4

                || bytes[0] != 'P'

                || bytes[1] != 'K'

                || bytes[2] != 3

                || bytes[3] != 4) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Uploaded file is not a valid DOCX"
            );
        }
    }

    private List<ExtractedSection> extractPdf(
            byte[] bytes) throws IOException {

        List<ExtractedSection> sections =
                new ArrayList<>();

        try (PDDocument document =
                     Loader.loadPDF(bytes)) {

            if (document.isEncrypted()) {

                throw new ResponseStatusException(

                        HttpStatus.UNPROCESSABLE_CONTENT,

                        "Encrypted PDF files are not supported"
                );
            }

            int totalPages =
                    document.getNumberOfPages();

            if (totalPages > MAX_PDF_PAGES) {

                throw new ResponseStatusException(

                        HttpStatus.BAD_REQUEST,

                        "PDF cannot contain more than 100 pages"
                );
            }

            PDFTextStripper stripper =
                    new PDFTextStripper();

            stripper.setSortByPosition(true);

            long totalLength = 0;

            for (int page = 1;
                    page <= totalPages;
                    page++) {

                stripper.setStartPage(page);

                stripper.setEndPage(page);

                String text = normalizeText(
                        stripper.getText(document)
                );

                if (!text.isBlank()) {

                    totalLength += text.length();

                    validateTextLength(totalLength);

                    sections.add(

                            new ExtractedSection(

                                    text,

                                    page
                            )
                    );
                }
            }
        }

        return sections;
    }

    private List<ExtractedSection> extractDocx(
            byte[] bytes) throws IOException {

        StringBuilder text = new StringBuilder();

        try (

                ByteArrayInputStream input =
                        new ByteArrayInputStream(bytes);

                XWPFDocument document =
                        new XWPFDocument(input)

        ) {

            for (IBodyElement element :
                    document.getBodyElements()) {

                if (element instanceof
                        XWPFParagraph paragraph) {

                    text.append(
                            paragraph.getText()
                    ).append("\n\n");

                } else if (element instanceof
                        XWPFTable table) {

                    for (var row : table.getRows()) {

                        for (var cell :
                                row.getTableCells()) {

                            text.append(
                                    cell.getText()
                            ).append(" | ");
                        }

                        text.append("\n");

                        validateTextLength(
                                text.length()
                        );
                    }

                    text.append("\n");
                }

                validateTextLength(text.length());
            }
        }

        return List.of(

                new ExtractedSection(

                        normalizeText(text.toString()),

                        null
                )
        );
    }

    private List<ExtractedSection> extractText(
            byte[] bytes)
            throws CharacterCodingException {

        String text = StandardCharsets.UTF_8

                .newDecoder()

                .onMalformedInput(
                        CodingErrorAction.REPORT
                )

                .onUnmappableCharacter(
                        CodingErrorAction.REPORT
                )

                .decode(ByteBuffer.wrap(bytes))

                .toString();

        if (text.startsWith("\uFEFF")) {

            text = text.substring(1);
        }

        if (text.indexOf('\0') >= 0) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Invalid text document"
            );
        }

        return List.of(

                new ExtractedSection(

                        normalizeText(text),

                        null
                )
        );
    }

    private String normalizeText(String text) {

        if (text == null) {

            return "";
        }

        return text

                .replace("\r\n", "\n")

                .replace('\r', '\n')

                .replaceAll("[\\t ]+", " ")

                .replaceAll("\\n{3,}", "\n\n")

                .trim();
    }

    private void validateExtractedSections(
            List<ExtractedSection> sections) {

        long totalLength = sections.stream()

                .mapToLong(section ->
                        section.content().length())

                .sum();

        if (totalLength == 0) {

            throw new ResponseStatusException(

                    HttpStatus.UNPROCESSABLE_CONTENT,

                    "No readable text found. Scanned documents are not supported"
            );
        }

        validateTextLength(totalLength);
    }

    private void validateTextLength(long length) {

        if (length > MAX_TEXT_LENGTH) {

            throw new ResponseStatusException(

                    HttpStatus.BAD_REQUEST,

                    "Document contains too much text"
            );
        }
    }

    private String calculateHash(byte[] bytes) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            return HexFormat.of()

                    .formatHex(digest.digest(bytes));

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(

                    "SHA-256 is unavailable",

                    exception
            );
        }
    }
}