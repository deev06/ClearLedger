package com.clearledger;

import com.clearledger.exceptions.domain.ExceptionStatus;
import com.clearledger.exceptions.dto.UpdateExceptionStatusRequest;
import com.clearledger.reconciliation.dto.CreateReconciliationRunRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ReconciliationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("End-to-end integration test: Health, Import, Reconcile, Exception lifecycle, and Dashboard")
    void testFullWorkflow() throws Exception {
        // 1. Health check
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("UP")))
                .andExpect(jsonPath("$.application", is("clearledger")));

        // 2. Upload Counterparty CSV
        Path cpPath = Files.exists(Path.of("sample-data/counterparty-trades.csv"))
                ? Path.of("sample-data/counterparty-trades.csv")
                : Path.of("../sample-data/counterparty-trades.csv");
        byte[] cpBytes = Files.readAllBytes(cpPath);
        MockMultipartFile cpFile = new MockMultipartFile(
                "file", "counterparty-trades.csv", "text/csv", cpBytes
        );

        MvcResult cpResult = mockMvc.perform(multipart("/api/v1/imports")
                        .file(cpFile)
                        .param("sourceSystem", "COUNTERPARTY"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceSystem", is("COUNTERPARTY")))
                .andExpect(jsonPath("$.acceptedRows", is(8)))
                .andExpect(jsonPath("$.rejectedRows", is(0)))
                .andExpect(jsonPath("$.status", is("COMPLETED")))
                .andReturn();

        JsonNode cpJson = objectMapper.readTree(cpResult.getResponse().getContentAsString());
        UUID cpBatchId = UUID.fromString(cpJson.get("id").asText());

        // Test repeat-safe duplicate import
        mockMvc.perform(multipart("/api/v1/imports")
                        .file(cpFile)
                        .param("sourceSystem", "COUNTERPARTY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicate", is(true)))
                .andExpect(jsonPath("$.id", is(cpBatchId.toString())));

        // 3. Upload Internal Ledger CSV
        Path intPath = Files.exists(Path.of("sample-data/internal-ledger-trades.csv"))
                ? Path.of("sample-data/internal-ledger-trades.csv")
                : Path.of("../sample-data/internal-ledger-trades.csv");
        byte[] intBytes = Files.readAllBytes(intPath);
        MockMultipartFile intFile = new MockMultipartFile(
                "file", "internal-ledger-trades.csv", "text/csv", intBytes
        );

        MvcResult intResult = mockMvc.perform(multipart("/api/v1/imports")
                        .file(intFile)
                        .param("sourceSystem", "INTERNAL_LEDGER"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceSystem", is("INTERNAL_LEDGER")))
                .andExpect(jsonPath("$.acceptedRows", is(6)))
                .andExpect(jsonPath("$.status", is("COMPLETED")))
                .andReturn();

        JsonNode intJson = objectMapper.readTree(intResult.getResponse().getContentAsString());
        UUID intBatchId = UUID.fromString(intJson.get("id").asText());

        // 4. Trigger Reconciliation Run
        CreateReconciliationRunRequest runReq = new CreateReconciliationRunRequest(cpBatchId, intBatchId);
        MvcResult runResult = mockMvc.perform(post("/api/v1/reconciliation-runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(runReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("COMPLETED")))
                .andExpect(jsonPath("$.totalRecords", is(8)))
                .andExpect(jsonPath("$.matchedCount", is(3)))
                .andExpect(jsonPath("$.mismatchCount", is(2)))
                .andExpect(jsonPath("$.missingInternalCount", is(1)))
                .andExpect(jsonPath("$.missingCounterpartyCount", is(1)))
                .andExpect(jsonPath("$.duplicateCount", is(1)))
                .andExpect(jsonPath("$.exceptionCount", is(5)))
                .andReturn();

        JsonNode runJson = objectMapper.readTree(runResult.getResponse().getContentAsString());
        UUID runId = UUID.fromString(runJson.get("id").asText());

        // 5. Query results with filters
        mockMvc.perform(get("/api/v1/reconciliation-runs/" + runId + "/results")
                        .param("status", "MATCHED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(3)));

        mockMvc.perform(get("/api/v1/reconciliation-runs/" + runId + "/results")
                        .param("status", "MISMATCH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(2)))
                .andExpect(jsonPath("$.content[0].mismatchFields", notNullValue()));

        // 6. Query Exceptions and update lifecycle
        MvcResult excListResult = mockMvc.perform(get("/api/v1/exceptions")
                        .param("runId", runId.toString())
                        .param("status", "OPEN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", is(5)))
                .andReturn();

        JsonNode excListJson = objectMapper.readTree(excListResult.getResponse().getContentAsString());
        String exceptionId = excListJson.get("content").get(0).get("id").asText();

        // Transition: OPEN -> IN_REVIEW
        mockMvc.perform(patch("/api/v1/exceptions/" + exceptionId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateExceptionStatusRequest(
                                ExceptionStatus.IN_REVIEW, "Analyst assigned to review discrepancy", "analyst_a"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("IN_REVIEW")));

        // Transition: IN_REVIEW -> RESOLVED (with meaningful note)
        mockMvc.perform(patch("/api/v1/exceptions/" + exceptionId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateExceptionStatusRequest(
                                ExceptionStatus.RESOLVED, "Confirmed trade fee adjustment with broker", "analyst_a"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("RESOLVED")))
                .andExpect(jsonPath("$.auditEvents", hasSize(greaterThanOrEqualTo(2))));

        // 7. Dashboard summary reflects real persisted state
        mockMvc.perform(get("/api/v1/dashboard/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBatches", is(2)))
                .andExpect(jsonPath("$.totalRuns", is(1)))
                .andExpect(jsonPath("$.totalRecordsReconciled", is(8)))
                .andExpect(jsonPath("$.totalMatchedRecords", is(3)))
                .andExpect(jsonPath("$.openExceptionsCount", is(4)))
                .andExpect(jsonPath("$.resolvedExceptionsCount", is(1)))
                .andExpect(jsonPath("$.latestMatchRate", is(37.50)));
    }
}
