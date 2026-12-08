package com.glowstudio.backend.service;

import com.glowstudio.backend.dto.StylistRequest;
import com.glowstudio.backend.model.Stylist;
import com.glowstudio.backend.model.SalonService;

import com.glowstudio.backend.repository.StylistRepository;
import com.glowstudio.backend.repository.SalonServiceRepository;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@Service
public class StylistManager {

    private final StylistRepository stylistRepository;

    private final SalonServiceRepository serviceRepository;

    public StylistManager(
            StylistRepository stylistRepository,
            SalonServiceRepository serviceRepository) {

        this.stylistRepository = stylistRepository;
        this.serviceRepository = serviceRepository;
    }

    // CREATE
    public Stylist createStylist(StylistRequest request) {

        String email = normalizeEmail(request.email());

        if (stylistRepository.existsByEmailIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Stylist email already exists"
            );
        }

        validateServiceIds(request.serviceIds());

        Stylist stylist = new Stylist();

        mapRequest(stylist, request);

        return stylistRepository.save(stylist);
    }

    // GET ALL
    public List<Stylist> getAllStylists() {

        return stylistRepository.findAll();
    }

    // GET ACTIVE
    public List<Stylist> getActiveStylists() {

        return stylistRepository.findByActiveTrue();
    }

    // GET BY ID
    public Stylist getStylistById(String id) {

        return stylistRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Stylist not found"
                        ));
    }

    // UPDATE
    public Stylist updateStylist(
            String id,
            StylistRequest request) {

        Stylist stylist = getStylistById(id);

        String email = normalizeEmail(request.email());

        if (!stylist.getEmail().equalsIgnoreCase(email)
                && stylistRepository
                    .existsByEmailIgnoreCase(email)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Stylist email already exists"
            );
        }

        validateServiceIds(request.serviceIds());

        mapRequest(stylist, request);

        return stylistRepository.save(stylist);
    }

    // SOFT DELETE
    public void deleteStylist(String id) {

        Stylist stylist = getStylistById(id);

        stylist.setActive(false);

        stylistRepository.save(stylist);
    }

    // FIND ELIGIBLE STYLISTS
    public List<Stylist> getEligibleStylists(
            String serviceId) {

        SalonService service = serviceRepository
                .findById(serviceId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Service not found"
                        ));

        if (!service.isActive()) {
            return List.of();
        }

        return stylistRepository
                .findByActiveTrueAndServiceIdsContaining(
                        serviceId
                );
    }

    // VALIDATE SERVICE REFERENCES
    private void validateServiceIds(
            List<String> serviceIds) {

        for (String serviceId : serviceIds) {

            if (!serviceRepository.existsById(serviceId)) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid service ID: " + serviceId
                );
            }
        }
    }

    // NORMALIZE EMAIL
    private String normalizeEmail(String email) {

        return email.trim().toLowerCase(Locale.ROOT);
    }

    // MAP DTO TO MODEL
    private void mapRequest(
            Stylist stylist,
            StylistRequest request) {

        stylist.setName(request.name().trim());

        stylist.setEmail(normalizeEmail(request.email()));

        stylist.setPhone(request.phone());

        stylist.setServiceIds(
                request.serviceIds()
                        .stream()
                        .distinct()
                        .toList()
        );

        stylist.setActive(request.active());
    }
}