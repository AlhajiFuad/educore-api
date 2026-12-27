
package com.educore.educore_api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SchoolRegistrationRequest {

    @NotBlank(message = "School name is required")
    @Size(max = 150, message = "School name cannot exceed 150 characters")
    @Schema(description = "Official name of the school", example = "Bright Future Academy", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    @Size(max = 150)
    @Schema(description = "Official school email address", example = "info@brightfuture.edu.gh", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @Size(max = 20)
    @Schema(description = "School contact phone number", example = "0551234567")
    private String phoneNumber;

    @Schema(description = "Physical address of the school", example = "East Legon")
    private String address;

    @Size(max = 100)
    @Schema(description = "Region where the school is located", example = "Greater Accra")
    private String region;

    @Size(max = 100)
    @Schema(description = "Town or city where the school is located", example = "Accra")
    private String town;

    public SchoolRegistrationRequest() {
        // Required for request data binding
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getTown() {
        return town;
    }

    public void setTown(String town) {
        this.town = town;
    }

}
