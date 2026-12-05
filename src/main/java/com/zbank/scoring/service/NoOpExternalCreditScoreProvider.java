package com.zbank.scoring.service;

import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class NoOpExternalCreditScoreProvider implements ExternalCreditScoreProvider {

    @Override
    public Optional<Integer> fetchExternalScore(Long applicationId, Long customerId) {
        return Optional.empty();
    }
}
