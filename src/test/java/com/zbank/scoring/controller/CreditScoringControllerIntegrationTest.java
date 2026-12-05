package com.zbank.scoring.controller;

import com.zbank.scoring.client.ApplicationServiceClient;
import com.zbank.scoring.dto.response.ScoringInputResponse;
import com.zbank.scoring.exception.ResourceNotFoundException;
import com.zbank.scoring.repository.CreditScoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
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

    @MockitoBean
    private ApplicationServiceClient applicationServiceClient;

    @BeforeEach
    void cleanDb() {
        creditScoreRepository.deleteAll();
    }

    @Test
    void calculateAndFetchCreditScore_persistsOnceOnDuplicateCalls() throws Exception {
        when(applicationServiceClient.getScoringInput(1001L))
                .thenReturn(new ScoringInputResponse(1001L, 501L, new BigDecimal("220000"), 1));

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
        when(applicationServiceClient.getScoringInput(9999L))
                .thenThrow(new ResourceNotFoundException("Application not found: 9999"));

        mockMvc.perform(post("/api/v1/applications/9999/credit-score"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
