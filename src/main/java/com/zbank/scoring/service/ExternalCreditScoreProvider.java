package com.zbank.scoring.service;

import java.util.Optional;

public interface ExternalCreditScoreProvider {

    Optional<Integer> fetchExternalScore(Long applicationId, Long customerId);
}
