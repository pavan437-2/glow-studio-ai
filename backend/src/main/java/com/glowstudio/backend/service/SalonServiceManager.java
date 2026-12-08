package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.ServiceRequest;
import com.glowstudio.backend.model.SalonService;
import com.glowstudio.backend.repository.SalonServiceRepository;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SalonServiceManager {

    private final SalonServiceRepository repository;

    public SalonServiceManager(
            SalonServiceRepository repository) {
        this.repository = repository;
    }

    // CREATE
    public SalonService createService(ServiceRequest request) {

        validateDuration(request.durationMinutes());

        if (repository.existsByNameIgnoreCase(
                request.name().trim())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Service already exists");
        }

        SalonService service = new SalonService();

        mapRequest(service, request);

        return repository.save(service);
    }

    // READ ALL
    public List<SalonService> getAllServices() {
        return repository.findAll();
    }

    // READ ACTIVE SERVICES
    public List<SalonService> getActiveServices() {
        return repository.findByActiveTrue();
    }

    // READ BY ID
    public SalonService getServiceById(String id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Service not found"));
    }

    // UPDATE
    public SalonService updateService(
            String id, ServiceRequest request) {

        SalonService service = getServiceById(id);

        validateDuration(request.durationMinutes());

        if (!service.getName().equalsIgnoreCase(
                request.name().trim())
                && repository.existsByNameIgnoreCase(
                        request.name().trim())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Service already exists");
        }

        mapRequest(service, request);

        return repository.save(service);
    }

    // SOFT DELETE
    public void deleteService(String id) {

        SalonService service = getServiceById(id);

        service.setActive(false);

        repository.save(service);
    }

    private void validateDuration(int duration) {

        if (duration % 15 != 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duration must be a multiple of 15 minutes");
        }
    }

    private void mapRequest(
            SalonService service,
            ServiceRequest request) {

        service.setName(request.name().trim());
        service.setDescription(request.description());
        service.setDurationMinutes(request.durationMinutes());
        service.setPrice(request.price());
        service.setActive(request.active());
    }
}