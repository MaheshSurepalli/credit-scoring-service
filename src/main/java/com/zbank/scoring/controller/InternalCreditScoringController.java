package com.zbank.scoring.controller;

import com.zbank.scoring.dto.response.InternalCreditScoreResponse;
import com.zbank.scoring.service.CreditScoringService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/applications")
public class InternalCreditScoringController {

    private final CreditScoringService creditScoringService;

    public InternalCreditScoringController(CreditScoringService creditScoringService) {
        this.creditScoringService = creditScoringService;
    }

    @GetMapping("/{applicationId}/credit-score")
    public ResponseEntity<InternalCreditScoreResponse> getCreditScore(@PathVariable Long applicationId) {
        return ResponseEntity.ok(creditScoringService.getCreditScore(applicationId));
    }
}
