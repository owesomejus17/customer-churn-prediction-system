package com.portfolio.churn.dto.python;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Maps the JSON returned by the Python service's {@code POST /predict}.
 *
 * <p>{@code @JsonIgnoreProperties(ignoreUnknown = true)} keeps this resilient
 * if the Python contract grows new fields.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PythonPredictionResponse(

        @JsonProperty("customerID") String customerID,
        @JsonProperty("churn_probability") Double churnProbability,
        @JsonProperty("churn_prediction") Boolean churnPrediction,
        @JsonProperty("risk_level") String riskLevel,
        @JsonProperty("top_features") List<FeatureImpact> topFeatures,
        @JsonProperty("ai_insight") AiInsight aiInsight
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FeatureImpact(
            @JsonProperty("feature") String feature,
            @JsonProperty("value") Object value,
            @JsonProperty("importance") Double importance
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AiInsight(
            @JsonProperty("reason") String reason,
            @JsonProperty("recommendation") String recommendation,
            @JsonProperty("generated") Boolean generated,
            @JsonProperty("model") String model
    ) {
    }
}
