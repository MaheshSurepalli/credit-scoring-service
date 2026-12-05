package com.zbank.scoring.client;

import com.zbank.scoring.dto.response.ScoringInputResponse;
import com.zbank.scoring.exception.DownstreamServiceException;
import com.zbank.scoring.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@Component
public class ApplicationServiceClient {

    private final RestClient restClient;

    public ApplicationServiceClient(RestClient applicationServiceRestClient) {
        this.restClient = applicationServiceRestClient;
    }

    public ScoringInputResponse getScoringInput(Long applicationId) {
        try {
            ScoringInputResponse response = restClient.get()
                    .uri("/internal/v1/applications/{applicationId}/scoring-input", applicationId)
                    .retrieve()
                    .body(ScoringInputResponse.class);
            if (response == null) {
                throw new DownstreamServiceException("Empty response from Application Service");
            }
            return response;
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ResourceNotFoundException("Application not found: " + applicationId);
            }
            throw new DownstreamServiceException("Application Service rejected request with status " + ex.getStatusCode().value());
        } catch (HttpServerErrorException | ResourceAccessException ex) {
            throw new DownstreamServiceException("Failed to communicate with Application Service");
        }
    }
}
