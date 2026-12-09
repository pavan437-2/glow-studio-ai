package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.BookingExpectation;
import com.glowstudio.backend.dto.BookingRequest;
import com.glowstudio.backend.dto.BookingResponse;

import com.glowstudio.backend.exception.BookingConflictException;

import com.glowstudio.backend.model.BookingSource;

import com.mongodb.MongoException;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.function.Supplier;

@Service
public class BookingManager {

    private static final int MAX_ATTEMPTS = 3;

    private final BookingTransactionService
            bookingTransactionService;

    public BookingManager(

            BookingTransactionService
                    bookingTransactionService

    ) {

        this.bookingTransactionService =
                bookingTransactionService;
    }

    // Existing public website booking method.

    public BookingResponse bookOnline(
            BookingRequest request
    ) {

        return book(

                request,

                BookingSource.ONLINE
        );
    }

    // Existing general booking method.

    public BookingResponse book(

            BookingRequest request,

            BookingSource source

    ) {

        return executeWithRetry(

                request,

                () -> bookingTransactionService
                        .createBooking(

                                request,

                                source
                        )
        );
    }

    // New method for confirmed AI bookings.

    public BookingResponse bookConfirmedAiAction(

            BookingRequest request,

            BookingExpectation expectation,

            String appointmentId

    ) {

        if (expectation == null) {

            throw new IllegalArgumentException(
                    "Booking expectation is required"
            );
        }

        if (appointmentId == null
                || appointmentId.isBlank()) {

            throw new IllegalArgumentException(
                    "Appointment ID is required"
            );
        }

        return executeWithRetry(

                request,

                () -> bookingTransactionService
                        .createBooking(

                                request,

                                BookingSource.AI_CHAT,

                                expectation,

                                appointmentId
                        )
        );
    }

    // Shared retry mechanism for booking transactions.

    private BookingResponse executeWithRetry(

            BookingRequest request,

            Supplier<BookingResponse> bookingOperation

    ) {

        for (int attempt = 1;
             attempt <= MAX_ATTEMPTS;
             attempt++) {

            try {

                return bookingOperation.get();

            } catch (RuntimeException exception) {

                // 1. Never blindly retry an uncertain commit.

                if (hasMongoLabel(

                        exception,

                        "UnknownTransactionCommitResult"

                )) {

                    throw exception;
                }

                // 2. Convert duplicate slot reservation
                // errors into booking conflicts.

                if (exception instanceof DuplicateKeyException) {

                    throw new BookingConflictException(
                            request
                    );
                }

                // 3. Retry transactions MongoDB explicitly
                // identifies as transient failures.

                if (attempt < MAX_ATTEMPTS

                        && hasMongoLabel(

                                exception,

                                "TransientTransactionError"

                        )) {

                    continue;
                }

                // 4. Propagate all other failures.

                throw exception;
            }
        }

        throw new IllegalStateException(
                "Booking attempts exhausted"
        );
    }

    // Check MongoDB error labels, including wrapped exceptions.

    private boolean hasMongoLabel(

            Throwable exception,

            String label

    ) {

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