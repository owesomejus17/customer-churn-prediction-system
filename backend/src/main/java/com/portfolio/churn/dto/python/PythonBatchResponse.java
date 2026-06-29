package com.portfolio.churn.dto.python;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Maps the JSON returned by the Python service's {@code POST /predict-batch}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PythonBatchResponse(

        @JsonProperty("count") Integer count,
        @JsonProperty("high_risk_count") Integer highRiskCount,
        @JsonProperty("results") List<Item> results
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(
            @JsonProperty("customerID") String customerID,
            @JsonProperty("churn_probability") Double churnProbability,
            @JsonProperty("churn_prediction") Boolean churnPrediction,
            @JsonProperty("risk_level") String riskLevel
    ) {
    }
}
