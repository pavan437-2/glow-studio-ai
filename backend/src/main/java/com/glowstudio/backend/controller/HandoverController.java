package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.CreateHandoverRequest;
import com.glowstudio.backend.dto.CustomerHandoverResponse;

import com.glowstudio.backend.service.HandoverService;

import jakarta.validation.Valid;

import org.springframework.context.annotation.Profile;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

@Profile("dev")
@RestController
@RequestMapping("/api/handover")
public class HandoverController {

    private final HandoverService handoverService;

    public HandoverController(
            HandoverService handoverService
    ) {

        this.handoverService = handoverService;
    }

    @PostMapping
    public ResponseEntity<CustomerHandoverResponse>
    createHandover(

            @Valid
            @RequestBody
            CreateHandoverRequest request

    ) {

        CustomerHandoverResponse response =

                handoverService.createHandover(request);

        HttpStatus status = response.alreadyExists()

                ? HttpStatus.OK

                : HttpStatus.CREATED;

        return ResponseEntity

                .status(status)

                .body(response);
    }
}