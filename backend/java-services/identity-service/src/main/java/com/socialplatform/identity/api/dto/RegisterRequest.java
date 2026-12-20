package com.socialplatform.identity.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank(message = "Email khong duoc de trong")
    @Email(message = "Email khong hop le")
    @Size(max = 255)
    String email,

    @NotBlank(message = "Username khong duoc de trong")
    @Size(min = 3, max = 30, message = "Username tu 3 den 30 ky tu")
    @Pattern(regexp = "^[a-zA-Z0-9._]+$", message = "Username chi gom chu, so, dau cham va gach duoi")
    String username,

    @NotBlank(message = "Mat khau khong duoc de trong")
    @Size(min = 8, max = 72, message = "Mat khau toi thieu 8 ky tu")
    String password
) {}
