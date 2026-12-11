package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.MorningBriefingStats;
import com.glowstudio.backend.dto.MorningBriefingResponse;

import com.glowstudio.backend.service.MorningBriefingService;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/briefing")
public class MorningBriefingController {

    private final MorningBriefingService
            morningBriefingService;


    public MorningBriefingController(

            MorningBriefingService morningBriefingService

    ) {

        this.morningBriefingService =
                morningBriefingService;
    }


    // Retrieve today's actual salon statistics.

    @GetMapping("/stats")
    public ResponseEntity<MorningBriefingStats>
            getTodayStats() {

        MorningBriefingStats response =
                morningBriefingService.getTodayStats();

        return ResponseEntity.ok()

                .cacheControl(
                        CacheControl.noStore()
                )

                .body(response);
    }


    // Generate AI morning briefing.

    @PostMapping("/generate")
    public ResponseEntity<MorningBriefingResponse>
            generateBriefing() {

        MorningBriefingResponse response =
                morningBriefingService.generateBriefing();

        return ResponseEntity.ok()

                .cacheControl(
                        CacheControl.noStore()
                )

                .body(response);
    }
}