package com.zbank.scoring.service;

import com.zbank.scoring.dto.response.CalculateCreditScoreResponse;
import com.zbank.scoring.entity.CreditCardApplication;
import com.zbank.scoring.entity.CreditScore;
import com.zbank.scoring.entity.Customer;
import com.zbank.scoring.exception.BusinessValidationException;
import com.zbank.scoring.exception.ResourceNotFoundException;
import com.zbank.scoring.repository.CreditCardApplicationRepository;
import com.zbank.scoring.repository.CreditScoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreditScoringServiceTest {

    @Mock
    private CreditScoreRepository creditScoreRepository;

    @Mock
    private CreditCardApplicationRepository creditCardApplicationRepository;

    @Mock
    private ExternalCreditScoreProvider externalCreditScoreProvider;

    private CreditScoringService service;

    @BeforeEach
    void setUp() {
        service = new CreditScoringService(creditScoreRepository, creditCardApplicationRepository, externalCreditScoreProvider);
    }

    private CreditCardApplication createApplication(Long applicationId, Long customerId, BigDecimal annualSalary, int existingCardCount) {
        Customer customer = new Customer();
        customer.setCustomerId(customerId);
        customer.setAnnualSalary(annualSalary);
        customer.setExistingCreditCardCount(existingCardCount);

        CreditCardApplication application = new CreditCardApplication();
        application.setApplicationId(applicationId);
        application.setCustomer(customer);
        application.setStatus("SUBMITTED");
        return application;
    }

    @Test
    void calculateCreditScore_usesExternalScoreWhenAvailable() {
        when(creditScoreRepository.findByApplicationId(1001L)).thenReturn(Optional.empty());
        when(creditCardApplicationRepository.findByIdWithCustomer(1001L))
                .thenReturn(Optional.of(createApplication(1001L, 501L, new BigDecimal("40000"), 0)));
        when(externalCreditScoreProvider.fetchExternalScore(1001L, 501L)).thenReturn(Optional.of(500));
        when(creditScoreRepository.save(any(CreditScore.class))).thenAnswer(inv -> inv.getArgument(0));

        CalculateCreditScoreResponse response = service.calculateCreditScore(1001L);

        assertThat(response.creditScore()).isEqualTo(500);
        assertThat(response.scoreSource()).isEqualTo("EXTERNAL");
        assertThat(response.status()).isEqualTo("COMPLETED");
    }

    @Test
    void calculateCreditScore_twoOrMoreExistingCardsReturns300() {
        when(creditScoreRepository.findByApplicationId(1002L)).thenReturn(Optional.empty());
        when(creditCardApplicationRepository.findByIdWithCustomer(1002L))
                .thenReturn(Optional.of(createApplication(1002L, 502L, new BigDecimal("300000"), 2)));
        when(externalCreditScoreProvider.fetchExternalScore(1002L, 502L)).thenReturn(Optional.empty());
        when(creditScoreRepository.save(any(CreditScore.class))).thenAnswer(inv -> inv.getArgument(0));

        CalculateCreditScoreResponse response = service.calculateCreditScore(1002L);

        assertThat(response.creditScore()).isEqualTo(300);
        assertThat(response.scoreSource()).isEqualTo("CALCULATED");
    }

    @Test
    void calculateCreditScore_salaryAbove200kReturns500() {
        when(creditScoreRepository.findByApplicationId(1003L)).thenReturn(Optional.empty());
        when(creditCardApplicationRepository.findByIdWithCustomer(1003L))
                .thenReturn(Optional.of(createApplication(1003L, 503L, new BigDecimal("220000"), 1)));
        when(externalCreditScoreProvider.fetchExternalScore(1003L, 503L)).thenReturn(Optional.empty());
        when(creditScoreRepository.save(any(CreditScore.class))).thenAnswer(inv -> inv.getArgument(0));

        CalculateCreditScoreResponse response = service.calculateCreditScore(1003L);

        assertThat(response.creditScore()).isEqualTo(500);
    }

    @Test
    void calculateCreditScore_salaryBetween50kAnd200kReturns150() {
        when(creditScoreRepository.findByApplicationId(1004L)).thenReturn(Optional.empty());
        when(creditCardApplicationRepository.findByIdWithCustomer(1004L))
                .thenReturn(Optional.of(createApplication(1004L, 504L, new BigDecimal("120000"), 1)));
        when(externalCreditScoreProvider.fetchExternalScore(1004L, 504L)).thenReturn(Optional.empty());
        when(creditScoreRepository.save(any(CreditScore.class))).thenAnswer(inv -> inv.getArgument(0));

        CalculateCreditScoreResponse response = service.calculateCreditScore(1004L);

        assertThat(response.creditScore()).isEqualTo(150);
    }

    @Test
    void calculateCreditScore_salaryBelow50kReturns50() {
        when(creditScoreRepository.findByApplicationId(1005L)).thenReturn(Optional.empty());
        when(creditCardApplicationRepository.findByIdWithCustomer(1005L))
                .thenReturn(Optional.of(createApplication(1005L, 505L, new BigDecimal("40000"), 0)));
        when(externalCreditScoreProvider.fetchExternalScore(1005L, 505L)).thenReturn(Optional.empty());
        when(creditScoreRepository.save(any(CreditScore.class))).thenAnswer(inv -> inv.getArgument(0));

        CalculateCreditScoreResponse response = service.calculateCreditScore(1005L);

        assertThat(response.creditScore()).isEqualTo(50);
    }

    @Test
    void calculateCreditScore_undefinedSalaryBoundariesThrowValidationError() {
        when(creditScoreRepository.findByApplicationId(1006L)).thenReturn(Optional.empty());
        when(creditCardApplicationRepository.findByIdWithCustomer(1006L))
                .thenReturn(Optional.of(createApplication(1006L, 506L, new BigDecimal("50000"), 1)));
        when(externalCreditScoreProvider.fetchExternalScore(1006L, 506L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.calculateCreditScore(1006L))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("50000");

        when(creditScoreRepository.findByApplicationId(1007L)).thenReturn(Optional.empty());
        when(creditCardApplicationRepository.findByIdWithCustomer(1007L))
                .thenReturn(Optional.of(createApplication(1007L, 507L, new BigDecimal("200000"), 1)));
        when(externalCreditScoreProvider.fetchExternalScore(1007L, 507L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.calculateCreditScore(1007L))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("200000");
    }

    @Test
    void calculateCreditScore_applicationNotFoundThrows404() {
        when(creditScoreRepository.findByApplicationId(9999L)).thenReturn(Optional.empty());
        when(creditCardApplicationRepository.findByIdWithCustomer(9999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.calculateCreditScore(9999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void calculateCreditScore_duplicateRequestReturnsExistingScore() {
        CreditScore existing = new CreditScore();
        existing.setApplicationId(1001L);
        existing.setCustomerId(501L);
        existing.setScore(500);
        existing.setScoreSource("CALCULATED");

        when(creditScoreRepository.findByApplicationId(1001L)).thenReturn(Optional.of(existing));

        CalculateCreditScoreResponse response = service.calculateCreditScore(1001L);

        assertThat(response.creditScore()).isEqualTo(500);
        verify(creditCardApplicationRepository, never()).findByIdWithCustomer(any());
        verify(creditScoreRepository, never()).save(any());
    }
}
