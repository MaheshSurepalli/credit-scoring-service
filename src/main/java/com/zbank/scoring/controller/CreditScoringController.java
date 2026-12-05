package com.zbank.scoring.controller;

import com.zbank.scoring.dto.response.CalculateCreditScoreResponse;
import com.zbank.scoring.service.CreditScoringService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/applications")
public class CreditScoringController {

    private final CreditScoringService creditScoringService;

    public CreditScoringController(CreditScoringService creditScoringService) {
        this.creditScoringService = creditScoringService;
    }

    @PostMapping("/{applicationId}/credit-score")
    public ResponseEntity<CalculateCreditScoreResponse> calculateCreditScore(@PathVariable Long applicationId) {
        return ResponseEntity.ok(creditScoringService.calculateCreditScore(applicationId));
    }
}
