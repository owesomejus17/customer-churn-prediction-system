package com.portfolio.churn;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.churn.client.PythonClientService;
import com.portfolio.churn.dto.CustomerProfileDto;
import com.portfolio.churn.dto.python.PythonBatchResponse;
import com.portfolio.churn.dto.python.PythonPredictionResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Full-slice test: real controller + service + repository (H2), with the
 * Python HTTP client mocked. Proves persistence and response shaping work
 * without needing the FastAPI service or Postgres running.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class PredictionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PythonClientService pythonClient;

    private CustomerProfileDto sampleProfile() {
        return new CustomerProfileDto(
                "7590-VHVEG", "Female", 0, "Yes", "No", 2, "Yes", "No",
                "Fiber optic", "No", "No", "No", "No", "Yes", "Yes",
                "Month-to-month", "Yes", "Electronic check", 89.10, 178.20);
    }

    @Test
    void singlePrediction_persistsAndReturnsAiInsight() throws Exception {
        var insight = new PythonPredictionResponse.AiInsight(
                "High risk due to month-to-month contract and low tenure.",
                "Offer a 15% loyalty discount for a one-year contract.",
                true, "llama3");
        var feature = new PythonPredictionResponse.FeatureImpact("Contract", "Month-to-month", 0.12);
        var py = new PythonPredictionResponse(
                "7590-VHVEG", 0.82, true, "High", List.of(feature), insight);

        when(pythonClient.predictSingle(any())).thenReturn(py);

        mockMvc.perform(post("/api/predictions/single")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(sampleProfile())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.churnProbability").value(0.82))
                .andExpect(jsonPath("$.riskLevel").value("HIGH"))
                .andExpect(jsonPath("$.aiRecommendation").value(
                        "Offer a 15% loyalty discount for a one-year contract."))
                .andExpect(jsonPath("$.topFeatures[0].feature").value("Contract"));
    }

    @Test
    void invalidProfile_returns400() throws Exception {
        String badJson = "{\"gender\":\"Female\"}"; // missing required fields
        mockMvc.perform(post("/api/predictions/single")
                        .contentType("application/json")
                        .content(badJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void csvUpload_parsesScoresAndSummarizes() throws Exception {
        String csv = String.join("\n",
                "customerID,gender,SeniorCitizen,Partner,Dependents,tenure,PhoneService,"
                        + "MultipleLines,InternetService,OnlineSecurity,OnlineBackup,"
                        + "DeviceProtection,TechSupport,StreamingTV,StreamingMovies,Contract,"
                        + "PaperlessBilling,PaymentMethod,MonthlyCharges,TotalCharges",
                "C1,Female,0,Yes,No,2,Yes,No,Fiber optic,No,No,No,No,Yes,Yes,"
                        + "Month-to-month,Yes,Electronic check,89.10,178.20");

        var item = new PythonBatchResponse.Item("C1", 0.82, true, "High");
        when(pythonClient.predictBatch(any()))
                .thenReturn(new PythonBatchResponse(1, 1, List.of(item)));

        var file = new MockMultipartFile(
                "file", "customers.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/predictions/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processed").value(1))
                .andExpect(jsonPath("$.highRiskCount").value(1))
                .andExpect(jsonPath("$.results[0].customerID").value("C1"));
    }

    @Test
    void history_returnsRecentPredictions() throws Exception {
        mockMvc.perform(get("/api/predictions/history?limit=10"))
                .andExpect(status().isOk());
    }
}
