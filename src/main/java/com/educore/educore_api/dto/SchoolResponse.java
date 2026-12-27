package com.educore.educore_api.dto;

import java.time.LocalDateTime;

import com.educore.educore_api.entity.School;

import io.swagger.v3.oas.annotations.media.Schema;

public class SchoolResponse {

    @Schema(description = "Unique school identifier", example = "1")
    private Long id;

    @Schema(description = "Registered school name", example = "Bright Future Academy")
    private String name;

    @Schema(description = "School email address", example = "info@brightfuture.edu.gh")
    private String email;

    @Schema(description = "School contact number", example = "0551234567")
    private String phoneNumber;

    @Schema(description = "Physical address", example = "East Legon")
    private String address;

    @Schema(description = "School region", example = "Greater Accra")
    private String region;

    @Schema(description = "School town", example = "Accra")
    private String town;

    @Schema(description = "Date and time the school was registered", example = "2026-12-26T10:30:00")
    private LocalDateTime createdAt;

    public SchoolResponse(School school) {
        this.id = school.getId();
        this.name = school.getName();
        this.email = school.getEmail();
        this.phoneNumber = school.getPhoneNumber();
        this.address = school.getAddress();
        this.region = school.getRegion();
        this.town = school.getTown();
        this.createdAt = school.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getAddress() {
        return address;
    }

    public String getRegion() {
        return region;
    }

    public String getTown() {
        return town;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}