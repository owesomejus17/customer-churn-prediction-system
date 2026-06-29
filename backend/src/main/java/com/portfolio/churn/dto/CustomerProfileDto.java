package com.portfolio.churn.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Customer feature set — the request body for single prediction and the row
 * model for bulk CSV upload.
 *
 * <p>Field names are mapped via {@link JsonProperty} to exactly match the
 * FastAPI/Pydantic contract (e.g. {@code SeniorCitizen}, {@code MonthlyCharges}),
 * so this same object serializes correctly when forwarded to the Python service.
 */
public record CustomerProfileDto(

        @JsonProperty("customerID")
        String customerID,

        @NotBlank @JsonProperty("gender")
        String gender,

        @NotNull @JsonProperty("SeniorCitizen")
        Integer seniorCitizen,

        @NotBlank @JsonProperty("Partner")
        String partner,

        @NotBlank @JsonProperty("Dependents")
        String dependents,

        @NotNull @PositiveOrZero @JsonProperty("tenure")
        Integer tenure,

        @NotBlank @JsonProperty("PhoneService")
        String phoneService,

        @NotBlank @JsonProperty("MultipleLines")
        String multipleLines,

        @NotBlank @JsonProperty("InternetService")
        String internetService,

        @NotBlank @JsonProperty("OnlineSecurity")
        String onlineSecurity,

        @NotBlank @JsonProperty("OnlineBackup")
        String onlineBackup,

        @NotBlank @JsonProperty("DeviceProtection")
        String deviceProtection,

        @NotBlank @JsonProperty("TechSupport")
        String techSupport,

        @NotBlank @JsonProperty("StreamingTV")
        String streamingTV,

        @NotBlank @JsonProperty("StreamingMovies")
        String streamingMovies,

        @NotBlank @JsonProperty("Contract")
        String contract,

        @NotBlank @JsonProperty("PaperlessBilling")
        String paperlessBilling,

        @NotBlank @JsonProperty("PaymentMethod")
        String paymentMethod,

        @NotNull @PositiveOrZero @JsonProperty("MonthlyCharges")
        Double monthlyCharges,

        @NotNull @PositiveOrZero @JsonProperty("TotalCharges")
        Double totalCharges
) {
}
