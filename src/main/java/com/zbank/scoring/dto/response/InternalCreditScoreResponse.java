package com.zbank.scoring.dto.response;

public record InternalCreditScoreResponse(
        Long applicationId,
        Integer creditScore,
        String scoreSource
) {
}
