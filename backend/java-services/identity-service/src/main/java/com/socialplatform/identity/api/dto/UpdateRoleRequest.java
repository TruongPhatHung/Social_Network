package com.socialplatform.identity.api.dto;

import com.socialplatform.identity.domain.AccountRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateRoleRequest(
        @NotNull(message = "Vai tro moi la bat buoc")
        AccountRole role,

        @NotBlank(message = "Ly do doi vai tro la bat buoc")
        @Size(min = 5, max = 500, message = "Ly do phai tu 5 den 500 ky tu")
        String reason
) {
}