package com.socialplatform.user.api.dto;

import java.util.List;

public record UserSearchPageResponse(
        List<UserSearchItemResponse> items,
        int page,
        int size,
        boolean hasNext
) {}
