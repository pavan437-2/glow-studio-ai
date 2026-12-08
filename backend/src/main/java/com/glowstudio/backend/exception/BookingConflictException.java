package com.glowstudio.backend.exception;

import com.glowstudio.backend.dto.BookingRequest;

public class BookingConflictException
        extends RuntimeException {

    private final BookingRequest request;

    public BookingConflictException(
            BookingRequest request) {

        super(
            "The selected slot is no longer available."
        );

        this.request = request;
    }

    public BookingRequest getRequest() {

        return request;
    }
}