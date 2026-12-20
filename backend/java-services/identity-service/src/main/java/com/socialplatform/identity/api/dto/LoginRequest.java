package com.socialplatform.identity.api.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @NotBlank(message = "Email hoac username khong duoc de trong")
    String identifier,

    @NotBlank(message = "Mat khau khong duoc de trong")
    String password
) {}
