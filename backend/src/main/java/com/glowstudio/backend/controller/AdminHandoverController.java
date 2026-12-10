package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.HandoverResponse;
import com.glowstudio.backend.dto.HandoverStatsResponse;
import com.glowstudio.backend.dto.UpdateHandoverStatusRequest;

import com.glowstudio.backend.model.HandoverStatus;

import com.glowstudio.backend.service.HandoverService;

import jakarta.validation.Valid;

import org.springframework.context.annotation.Profile;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@Profile("dev")
@RestController
@RequestMapping("/api/admin/handovers")
public class AdminHandoverController {

    private final HandoverService handoverService;

    public AdminHandoverController(
            HandoverService handoverService
    ) {

        this.handoverService = handoverService;
    }

    // List support requests.

    @GetMapping
    public List<HandoverResponse> getAllHandovers(

            @RequestParam(required = false)
            HandoverStatus status

    ) {

        return handoverService.getAllHandovers(status);
    }

    // Retrieve dashboard statistics.

    @GetMapping("/stats")
    public HandoverStatsResponse getStats() {

        return handoverService.getStats();
    }

    // Retrieve individual request details.

    @GetMapping("/{requestId}")
    public HandoverResponse getHandover(

            @PathVariable
            String requestId

    ) {

        return handoverService.getHandover(requestId);
    }

    // Update request status.

    @PatchMapping("/{requestId}/status")
    public HandoverResponse updateStatus(

            @PathVariable
            String requestId,

            @Valid
            @RequestBody
            UpdateHandoverStatusRequest request

    ) {

        return handoverService.updateStatus(

                requestId,

                request
        );
    }
}