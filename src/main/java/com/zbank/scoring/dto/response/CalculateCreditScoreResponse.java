package com.zbank.scoring.dto.response;

public record CalculateCreditScoreResponse(
        Long applicationId,
        Integer creditScore,
        String scoreSource,
        String status
) {
}
