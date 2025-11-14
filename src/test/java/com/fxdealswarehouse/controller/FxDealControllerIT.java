package com.fxdealswarehouse.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fxdealswarehouse.dto.FxDealRequest;
import com.fxdealswarehouse.dto.ImportSummaryResponse;
import com.fxdealswarehouse.model.FxDeal;
import com.fxdealswarehouse.repository.FxDealRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.File;
import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FxDealControllerIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "update");
    }

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private FxDealRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    @AfterEach
    void cleanup() {
        repository.deleteAll();
    }

    private String getBaseUrl() {
        return "http://localhost:" + port + "/api/v1/deals";
    }

    @Test
    void testImport_SuccessAndDuplicateHandling() throws IOException {
        // to load sample deals from a file
        List<FxDealRequest> deals = objectMapper.readValue(
                new File("src/test/resources/sample_deals.json"),
                new TypeReference<List<FxDealRequest>>() {}
        );


        ResponseEntity<ImportSummaryResponse> response1 = restTemplate.postForEntity(
                getBaseUrl() + "/import",
                deals,
                ImportSummaryResponse.class
        );

        assertThat(response1.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response1.getBody()).isNotNull();
        assertThat(response1.getBody().imported()).isEqualTo(3);
        assertThat(response1.getBody().skipped()).isEqualTo(0);
        assertThat(repository.count()).isEqualTo(3);

    //  should be duplicates
        ResponseEntity<ImportSummaryResponse> response2 = restTemplate.postForEntity(
                getBaseUrl() + "/import",
                deals,
                ImportSummaryResponse.class
        );

        assertThat(response2.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response2.getBody()).isNotNull();
        assertThat(response2.getBody().imported()).isEqualTo(0);
        assertThat(response2.getBody().skipped()).isEqualTo(3);
        assertThat(response2.getBody().errors()).allMatch(e -> e.reason().contains("Duplicate"));
        assertThat(repository.count()).isEqualTo(3); // Count remains 3
    }

    @Test
    void testImport_PartialImport_WithValidationAndDuplicates() {
        // Load a file with mixed quality data
        List<FxDealRequest> mixedDeals = getDealsFromFile("src/test/resources/mixed_deals.json");

        ResponseEntity<ImportSummaryResponse> response = restTemplate.postForEntity(
                getBaseUrl() + "/import",
                mixedDeals,
                ImportSummaryResponse.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();

        // Assuming mixed_deals.json has:
        // 1. Valid new deal
        // 2. Invalid deal (bad ISO code)
        // 3. Invalid deal (missing amount)
        // 4. A duplicate of an existing deal (after importing sample_deals.json first)

        // Let's refine this test to be self-contained.
        // First, import one deal to create a duplicate scenario.
        restTemplate.postForEntity(
                getBaseUrl() + "/import",
                List.of(getDealsFromFile("src/test/resources/sample_deals.json").get(0)),
                ImportSummaryResponse.class
        );
        assertThat(repository.count()).isEqualTo(1); // One deal now in DB

        // Now, post the mixed file
        List<FxDealRequest> mixedBatch = getDealsFromFile("src/test/resources/mixed_deals.json");
        ResponseEntity<ImportSummaryResponse> mixedResponse = restTemplate.postForEntity(
                getBaseUrl() + "/import",
                mixedBatch,
                ImportSummaryResponse.class
        );

        // Based on `mixed_deals.json` (you must create this file):
        // 1. "FX_VALID_NEW" -> Imported (1)
        // 2. "FX100" (Duplicate from sample_deals) -> Skipped (1)
        // 3. "FX_BAD_ISO" (invalid DTO) -> Skipped (2)
        // 4. "FX_NO_AMOUNT" (invalid DTO) -> Skipped (3)

        ImportSummaryResponse summary = mixedResponse.getBody();
        assertThat(summary.imported()).isEqualTo(1);
        assertThat(summary.skipped()).isEqualTo(3);
        assertThat(summary.errors()).hasSize(3);

        // Check final DB state
        // (1 from pre-load) + (1 new valid deal) = 2
        assertThat(repository.count()).isEqualTo(2);
        assertThat(repository.findAll().stream().map(FxDeal::getDealUniqueId))
                .containsExactlyInAnyOrder("FX100", "FX_VALID_NEW");
    }

    // Helper to read test files
    private List<FxDealRequest> getDealsFromFile(String path) {
        try {
            return objectMapper.readValue(
                    new File(path),
                    new TypeReference<List<FxDealRequest>>() {}
            );
        } catch (IOException e) {
            throw new RuntimeException("Failed to read test file: " + path, e);
        }
    }
}