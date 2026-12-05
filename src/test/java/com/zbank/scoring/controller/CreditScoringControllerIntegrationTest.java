package com.zbank.scoring.controller;

import com.zbank.scoring.entity.CreditCardApplication;
import com.zbank.scoring.entity.Customer;
import com.zbank.scoring.repository.CreditCardApplicationRepository;
import com.zbank.scoring.repository.CreditScoreRepository;
import com.zbank.scoring.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:scoringdb_test;DB_CLOSE_DELAY=-1"
})
class CreditScoringControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CreditScoreRepository creditScoreRepository;

    @Autowired
    private CreditCardApplicationRepository creditCardApplicationRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @BeforeEach
    void cleanDb() {
        creditScoreRepository.deleteAll();
        creditCardApplicationRepository.deleteAll();
        customerRepository.deleteAll();
    }

    @Test
    void calculateAndFetchCreditScore_persistsOnceOnDuplicateCalls() throws Exception {
        Customer customer = new Customer();
        customer.setCustomerId(501L);
        customer.setAnnualSalary(new BigDecimal("220000"));
        customer.setExistingCreditCardCount(1);
        customerRepository.save(customer);

        CreditCardApplication application = new CreditCardApplication();
        application.setApplicationId(1001L);
        application.setCustomer(customer);
        application.setStatus("SUBMITTED");
        creditCardApplicationRepository.save(application);

        mockMvc.perform(post("/api/v1/applications/1001/credit-score"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationId").value(1001))
                .andExpect(jsonPath("$.creditScore").value(500))
                .andExpect(jsonPath("$.scoreSource").value("CALCULATED"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // Duplicate request
        mockMvc.perform(post("/api/v1/applications/1001/credit-score"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creditScore").value(500));

        assertThat(creditScoreRepository.count()).isEqualTo(1);

        // Internal lookup
        mockMvc.perform(get("/internal/v1/applications/1001/credit-score"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.creditScore").value(500));
    }

    @Test
    void calculateCreditScore_missingApplication_returns404() throws Exception {
        mockMvc.perform(post("/api/v1/applications/9999/credit-score"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
