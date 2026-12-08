package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.BookingRequest;
import com.glowstudio.backend.dto.BookingResponse;

import com.glowstudio.backend.exception.BookingConflictException;

import com.glowstudio.backend.model.BookingSource;

import com.mongodb.MongoException;

import org.springframework.dao.DuplicateKeyException;

import org.springframework.stereotype.Service;

@Service
public class BookingManager {

    private static final int MAX_ATTEMPTS = 3;

    private final BookingTransactionService
            bookingTransactionService;

    public BookingManager(
            BookingTransactionService
                bookingTransactionService) {

        this.bookingTransactionService =
                bookingTransactionService;
    }

    public BookingResponse bookOnline(
            BookingRequest request) {

        return book(
                request,
                BookingSource.ONLINE
        );
    }

    public BookingResponse book(

            BookingRequest request,

            BookingSource source) {

        for (int attempt = 1;
                attempt <= MAX_ATTEMPTS;
                attempt++) {

            try {

                return bookingTransactionService
                        .createBooking(
                            request,
                            source
                        );

            } catch (DuplicateKeyException exception) {

                throw new BookingConflictException(
                        request
                );

            } catch (RuntimeException exception) {

                // Never blindly retry an uncertain commit.
                if (hasMongoLabel(
                        exception,
                        "UnknownTransactionCommitResult")) {

                    throw exception;
                }

                // Retry transactions MongoDB identifies
                // as transient failures.
                if (attempt < MAX_ATTEMPTS
                        && hasMongoLabel(
                            exception,
                            "TransientTransactionError")) {

                    continue;
                }

                throw exception;
            }
        }

        throw new IllegalStateException(
                "Booking attempts exhausted"
        );
    }

    private boolean hasMongoLabel(

            Throwable exception,

            String label) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof MongoException mongo) {

                if (mongo.hasErrorLabel(label)) {

                    return true;
                }
            }

            current = current.getCause();
        }

        return false;
    }
}