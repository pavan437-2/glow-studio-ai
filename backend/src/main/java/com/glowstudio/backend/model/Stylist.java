package com.glowstudio.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Document(collection = "stylists")
public class Stylist {

    @Id
    private String id;

    private String name;

    private String email;

    private String phone;

    private List<String> serviceIds = new ArrayList<>();

    // Weekly working schedule
    private List<WorkingDay> weeklySchedule = new ArrayList<>();

    private boolean active = true;

    // Default constructor
    public Stylist() {
    }

    // ID
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    // Name
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    // Email
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    // Phone
    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    // Assigned services
    public List<String> getServiceIds() {
        return serviceIds;
    }

    public void setServiceIds(List<String> serviceIds) {
        this.serviceIds = serviceIds;
    }

    // Weekly schedule
    public List<WorkingDay> getWeeklySchedule() {
        return weeklySchedule;
    }

    public void setWeeklySchedule(
            List<WorkingDay> weeklySchedule) {

        this.weeklySchedule = weeklySchedule;
    }

    // Active status
    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}