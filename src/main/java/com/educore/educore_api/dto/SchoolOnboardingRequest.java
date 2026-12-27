package com.educore.educore_api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SchoolOnboardingRequest(

    @NotBlank(message = "School name is required")
    @Size(max = 150)
    String name,

    @NotBlank(message = "School email is required")
    @Email(message = "Please provide a valid school email")
    @Size(max = 150)
    String email,

    @Size(max = 20)
    String phoneNumber,

    String address,

    @Size(max = 100)
    String region,

    @Size(max = 100)
    String town,

    @NotBlank(message = "Administrator's full name is required")
    @Size(max = 150)
    String adminFullName,

    @NotBlank(message = "Administrator's email is required")
    @Email(message = "Please provide a valid administrator email")
    @Size(max = 150)
    String adminEmail

) {}