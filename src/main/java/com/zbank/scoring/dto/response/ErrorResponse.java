package com.zbank.scoring.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String code,
        String message,
        List<ErrorDetail> details
) {

    public record ErrorDetail(String field, String issue) {
    }
}
