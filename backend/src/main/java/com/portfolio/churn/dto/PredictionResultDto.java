package com.portfolio.churn.dto;

import com.portfolio.churn.entity.CustomerPrediction;
import java.time.Instant;
import java.util.List;

/**
 * The unified prediction result returned to the React dashboard for a single
 * prediction and for each history row.
 *
 * <p>Built from a persisted {@link CustomerPrediction} via {@link #from} so the
 * API surface stays decoupled from the JPA entity.
 */
public record PredictionResultDto(
        Long id,
        String customerID,
        Integer tenure,
        String contract,
        Double monthlyCharges,
        Double churnProbability,
        Boolean churnPrediction,
        String riskLevel,
        String aiExplanation,
        String aiRecommendation,
        Boolean aiGenerated,
        List<FeatureImpactDto> topFeatures,
        String source,
        Instant createdAt
) {

    public record FeatureImpactDto(String feature, Object value, Double importance) {
    }

    /** Map a persisted entity to the API DTO. {@code topFeatures} is transient
     *  (not stored), so callers pass it through when available (single predict). */
    public static PredictionResultDto from(
            CustomerPrediction e, List<FeatureImpactDto> topFeatures) {
        return new PredictionResultDto(
                e.getId(),
                e.getCustomerId(),
                e.getTenure(),
                e.getContract(),
                e.getMonthlyCharges(),
                e.getChurnProbability(),
                e.getChurnPrediction(),
                e.getRiskLevel() == null ? null : e.getRiskLevel().name(),
                e.getAiExplanation(),
                e.getAiRecommendation(),
                e.getAiGenerated(),
                topFeatures,
                e.getSource() == null ? null : e.getSource().name(),
                e.getCreatedAt()
        );
    }

    public static PredictionResultDto from(CustomerPrediction e) {
        return from(e, null);
    }
}
