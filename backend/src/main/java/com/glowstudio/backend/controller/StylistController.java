package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.StylistRequest;
import com.glowstudio.backend.model.Stylist;
import com.glowstudio.backend.service.StylistManager;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stylists")
public class StylistController {

    private final StylistManager stylistManager;

    public StylistController(
            StylistManager stylistManager) {

        this.stylistManager = stylistManager;
    }

    @PostMapping
    public ResponseEntity<Stylist> createStylist(
            @Valid @RequestBody StylistRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(stylistManager.createStylist(request));
    }

    @GetMapping
    public List<Stylist> getAllStylists() {

        return stylistManager.getAllStylists();
    }

    @GetMapping("/active")
    public List<Stylist> getActiveStylists() {

        return stylistManager.getActiveStylists();
    }

    @GetMapping("/{id}")
    public Stylist getStylistById(
            @PathVariable String id) {

        return stylistManager.getStylistById(id);
    }

    @PutMapping("/{id}")
    public Stylist updateStylist(
            @PathVariable String id,
            @Valid @RequestBody StylistRequest request) {

        return stylistManager.updateStylist(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStylist(
            @PathVariable String id) {

        stylistManager.deleteStylist(id);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/eligible")
    public List<Stylist> getEligibleStylists(
            @RequestParam String serviceId) {

        return stylistManager.getEligibleStylists(
                serviceId
        );
    }
}