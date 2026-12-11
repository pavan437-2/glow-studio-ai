package com.glowstudio.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;

import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "reminder_logs")
public class ReminderLog {

    @Id
    private String id;

    @Version
    private Long version;

    private String appointmentId;

    private String customerName;

    private String serviceName;

    private String stylistName;

    private Instant appointmentStartTime;

    private String message;

    private ReminderLanguage language;

    private ReminderChannel channel;

    private ReminderStatus status;

    private boolean aiGenerated;

    private boolean manuallyEdited;

    private String createdBy;

    private String sentBy;

    private Instant createdAt;

    private Instant updatedAt;

    private Instant sentAt;


    public ReminderLog() {
    }


    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }


    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }


    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
    }


    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }


    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }


    public String getStylistName() {
        return stylistName;
    }

    public void setStylistName(String stylistName) {
        this.stylistName = stylistName;
    }


    public Instant getAppointmentStartTime() {
        return appointmentStartTime;
    }

    public void setAppointmentStartTime(
            Instant appointmentStartTime
    ) {
        this.appointmentStartTime = appointmentStartTime;
    }


    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }


    public ReminderLanguage getLanguage() {
        return language;
    }

    public void setLanguage(ReminderLanguage language) {
        this.language = language;
    }


    public ReminderChannel getChannel() {
        return channel;
    }

    public void setChannel(ReminderChannel channel) {
        this.channel = channel;
    }


    public ReminderStatus getStatus() {
        return status;
    }

    public void setStatus(ReminderStatus status) {
        this.status = status;
    }


    public boolean isAiGenerated() {
        return aiGenerated;
    }

    public void setAiGenerated(boolean aiGenerated) {
        this.aiGenerated = aiGenerated;
    }


    public boolean isManuallyEdited() {
        return manuallyEdited;
    }

    public void setManuallyEdited(boolean manuallyEdited) {
        this.manuallyEdited = manuallyEdited;
    }


    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }


    public String getSentBy() {
        return sentBy;
    }

    public void setSentBy(String sentBy) {
        this.sentBy = sentBy;
    }


    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }


    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }


    public Instant getSentAt() {
        return sentAt;
    }

    public void setSentAt(Instant sentAt) {
        this.sentAt = sentAt;
    }
}