package com.portfolio.churn.dto;

import java.util.List;

/**
 * Response for the bulk CSV upload endpoint: a summary plus per-row results.
 */
public record BulkUploadResultDto(
        int totalRows,
        int processed,
        int highRiskCount,
        List<Row> results,
        List<String> errors
) {

    public record Row(
            String customerID,
            Double churnProbability,
            Boolean churnPrediction,
            String riskLevel
    ) {
    }
}
