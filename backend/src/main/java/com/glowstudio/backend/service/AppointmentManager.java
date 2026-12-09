package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.AppointmentDetailsResponse;
import com.glowstudio.backend.dto.AvailableSlot;

import com.mongodb.MongoException;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

@Service
public class AppointmentManager {

    private static final int MAX_ATTEMPTS = 3;

    private final AppointmentTransactionService
            transactionService;

    public AppointmentManager(
            AppointmentTransactionService transactionService) {

        this.transactionService = transactionService;
    }

    public AppointmentDetailsResponse getAppointment(

            String appointmentId,

            String managementToken) {

        return transactionService.getAppointment(
                appointmentId,
                managementToken
        );
    }

    public List<AvailableSlot> getAvailability(

            String appointmentId,

            String managementToken,

            LocalDate date) {

        return transactionService
                .getRescheduleAvailability(
                        appointmentId,
                        managementToken,
                        date
                );
    }

    public AppointmentDetailsResponse cancelAppointment(

            String appointmentId,

            String managementToken) {

        return executeWithRetry(() ->
                transactionService.cancelAppointment(
                        appointmentId,
                        managementToken
                )
        );
    }

    public AppointmentDetailsResponse rescheduleAppointment(

            String appointmentId,

            String managementToken,

            Instant startTime) {

        return executeWithRetry(() ->
                transactionService.rescheduleAppointment(
                        appointmentId,
                        managementToken,
                        startTime
                )
        );
    }

    private <T> T executeWithRetry(
            Supplier<T> operation) {

        for (int attempt = 1;
                attempt <= MAX_ATTEMPTS;
                attempt++) {

            try {

                return operation.get();

            } catch (DuplicateKeyException exception) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Requested slot is no longer available"
                );

            } catch (RuntimeException exception) {

                if (hasMongoLabel(
                        exception,
                        "UnknownTransactionCommitResult")) {

                    // Do not blindly retry uncertain commits.

                    throw new ResponseStatusException(
                            HttpStatus.SERVICE_UNAVAILABLE,
                            "Unable to verify the update. Retrieve your appointment before retrying."
                    );
                }

                if (hasMongoLabel(
                        exception,
                        "TransientTransactionError")) {

                    if (attempt < MAX_ATTEMPTS) {

                        continue;
                    }

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Appointment changed concurrently. Refresh and try again."
                    );
                }

                throw exception;
            }
        }

        throw new IllegalStateException(
                "Transaction attempts exhausted"
        );
    }

    private boolean hasMongoLabel(

            Throwable exception,

            String label) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof MongoException mongo
                    && mongo.hasErrorLabel(label)) {

                return true;
            }

            current = current.getCause();
        }

        return false;
    }
}