package com.glowstudio.backend.controller;

import com.glowstudio.backend.dto.ServiceRequest;
import com.glowstudio.backend.model.SalonService;
import com.glowstudio.backend.service.SalonServiceManager;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/services")
public class ServiceController {

    private final SalonServiceManager serviceManager;

    public ServiceController(
            SalonServiceManager serviceManager) {

        this.serviceManager = serviceManager;
    }

    @PostMapping
    public ResponseEntity<SalonService> createService(
            @Valid @RequestBody ServiceRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(serviceManager.createService(request));
    }

    @GetMapping
    public List<SalonService> getAllServices() {

        return serviceManager.getAllServices();
    }

    @GetMapping("/active")
    public List<SalonService> getActiveServices() {

        return serviceManager.getActiveServices();
    }

    @GetMapping("/{id}")
    public SalonService getServiceById(
            @PathVariable String id) {

        return serviceManager.getServiceById(id);
    }

    @PutMapping("/{id}")
    public SalonService updateService(
            @PathVariable String id,
            @Valid @RequestBody ServiceRequest request) {

        return serviceManager.updateService(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteService(
            @PathVariable String id) {

        serviceManager.deleteService(id);

        return ResponseEntity.noContent().build();
    }
}