package com.zbank.scoring.service;

import com.zbank.scoring.dto.response.CalculateCreditScoreResponse;
import com.zbank.scoring.dto.response.InternalCreditScoreResponse;
import com.zbank.scoring.entity.CreditCardApplication;
import com.zbank.scoring.entity.CreditScore;
import com.zbank.scoring.entity.Customer;
import com.zbank.scoring.exception.BusinessValidationException;
import com.zbank.scoring.exception.ResourceNotFoundException;
import com.zbank.scoring.repository.CreditCardApplicationRepository;
import com.zbank.scoring.repository.CreditScoreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class CreditScoringService {

    private static final BigDecimal LOW_SALARY_BOUNDARY = new BigDecimal("50000");
    private static final BigDecimal HIGH_SALARY_BOUNDARY = new BigDecimal("200000");

    private static final String SOURCE_EXTERNAL = "EXTERNAL";
    private static final String SOURCE_CALCULATED = "CALCULATED";
    private static final String STATUS_COMPLETED = "COMPLETED";

    private final CreditScoreRepository creditScoreRepository;
    private final CreditCardApplicationRepository creditCardApplicationRepository;
    private final ExternalCreditScoreProvider externalCreditScoreProvider;

    public CreditScoringService(
            CreditScoreRepository creditScoreRepository,
            CreditCardApplicationRepository creditCardApplicationRepository,
            ExternalCreditScoreProvider externalCreditScoreProvider
    ) {
        this.creditScoreRepository = creditScoreRepository;
        this.creditCardApplicationRepository = creditCardApplicationRepository;
        this.externalCreditScoreProvider = externalCreditScoreProvider;
    }

    @Transactional
    public CalculateCreditScoreResponse calculateCreditScore(Long applicationId) {
        Optional<CreditScore> existing = creditScoreRepository.findByApplicationId(applicationId);
        if (existing.isPresent()) {
            CreditScore score = existing.get();
            return new CalculateCreditScoreResponse(
                    score.getApplicationId(),
                    score.getScore(),
                    score.getScoreSource(),
                    STATUS_COMPLETED
            );
        }

        CreditCardApplication application = creditCardApplicationRepository.findByIdWithCustomer(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found: " + applicationId));
        Customer customer = application.getCustomer();

        Optional<Integer> externalScore = externalCreditScoreProvider.fetchExternalScore(
                application.getApplicationId(),
                customer.getCustomerId()
        );

        int resolvedScore;
        String scoreSource;
        if (externalScore.isPresent()) {
            resolvedScore = externalScore.get();
            scoreSource = SOURCE_EXTERNAL;
        } else {
            resolvedScore = calculateFallbackScore(customer.getExistingCreditCardCount(), customer.getAnnualSalary());
            scoreSource = SOURCE_CALCULATED;
        }

        CreditScore entity = new CreditScore();
        entity.setApplicationId(application.getApplicationId());
        entity.setCustomerId(customer.getCustomerId());
        entity.setScore(resolvedScore);
        entity.setScoreSource(scoreSource);

        CreditScore saved = creditScoreRepository.save(entity);
        return new CalculateCreditScoreResponse(
                saved.getApplicationId(),
                saved.getScore(),
                saved.getScoreSource(),
                STATUS_COMPLETED
        );
    }

    @Transactional(readOnly = true)
    public InternalCreditScoreResponse getCreditScore(Long applicationId) {
        CreditScore score = creditScoreRepository.findByApplicationId(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Credit score not found for application: " + applicationId));

        return new InternalCreditScoreResponse(
                score.getApplicationId(),
                score.getScore(),
                score.getScoreSource()
        );
    }

    int calculateFallbackScore(int existingCreditCardCount, BigDecimal annualSalary) {
        if (existingCreditCardCount >= 2) {
            return 300;
        }
        if (annualSalary == null) {
            throw new BusinessValidationException("INVALID_SALARY", "Annual salary is required for scoring");
        }
        if (annualSalary.compareTo(LOW_SALARY_BOUNDARY) == 0 || annualSalary.compareTo(HIGH_SALARY_BOUNDARY) == 0) {
            throw new BusinessValidationException(
                    "UNSPECIFIED_SALARY_BOUNDARY",
                    "Credit score rule is unspecified for exact salary boundary: " + annualSalary.stripTrailingZeros().toPlainString()
            );
        }
        if (annualSalary.compareTo(HIGH_SALARY_BOUNDARY) > 0) {
            return 500;
        }
        if (annualSalary.compareTo(LOW_SALARY_BOUNDARY) > 0) {
            return 150;
        }
        return 50;
    }
}
