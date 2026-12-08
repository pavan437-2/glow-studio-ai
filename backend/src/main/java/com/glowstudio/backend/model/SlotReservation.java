package com.glowstudio.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "slot_reservations")
public class SlotReservation {

    @Id
    private String id;

    private String appointmentId;

    private String stylistId;

    private Instant slotStart;

    public SlotReservation() {
    }

    public SlotReservation(
            String appointmentId,
            String stylistId,
            Instant slotStart) {

        this.appointmentId = appointmentId;
        this.stylistId = stylistId;
        this.slotStart = slotStart;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
    }

    public String getStylistId() {
        return stylistId;
    }

    public void setStylistId(String stylistId) {
        this.stylistId = stylistId;
    }

    public Instant getSlotStart() {
        return slotStart;
    }

    public void setSlotStart(Instant slotStart) {
        this.slotStart = slotStart;
    }
}