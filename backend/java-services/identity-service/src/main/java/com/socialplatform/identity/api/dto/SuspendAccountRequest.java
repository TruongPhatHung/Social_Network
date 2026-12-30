package com.socialplatform.identity.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SuspendAccountRequest(
        @Min(value = 1, message = "Thoi han dinh chi toi thieu la 1 gio")
        Integer durationHours,

        @NotBlank(message = "Ly do dinh chi la bat buoc")
        @Size(min = 5, max = 500, message = "Ly do phai tu 5 den 500 ky tu")
        String reason
) {
}