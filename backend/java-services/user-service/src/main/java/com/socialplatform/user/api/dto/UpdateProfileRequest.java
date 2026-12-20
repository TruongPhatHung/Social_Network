package com.socialplatform.user.api.dto;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

public record UpdateProfileRequest(
        @Size(min = 2, max = 100, message = "Ten hien thi tu 2 den 100 ky tu")
        String displayName,

        @Size(max = 500, message = "Tieu su toi da 500 ky tu")
        String bio,

        @Past(message = "Ngay sinh phai o qua khu")
        LocalDate dateOfBirth,

        UUID avatarMediaId,
        UUID coverMediaId,

        @Size(max = 120, message = "Dia diem toi da 120 ky tu")
        String location,

        @Size(max = 255, message = "Website toi da 255 ky tu")
        String website,

        Boolean onboardingCompleted
) {}
