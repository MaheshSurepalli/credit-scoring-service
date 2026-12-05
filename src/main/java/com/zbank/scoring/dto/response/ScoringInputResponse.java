package com.zbank.scoring.dto.response;

import java.math.BigDecimal;

public record ScoringInputResponse(
        Long applicationId,
        Long customerId,
        BigDecimal annualSalary,
        Integer existingCreditCardCount
) {
}
