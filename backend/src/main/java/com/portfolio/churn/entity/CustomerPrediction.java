package com.portfolio.churn.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Persistent log of every churn prediction made through the system.
 *
 * <p>This is the dashboard's source of truth for history. Beyond the raw score
 * it deliberately stores the GenAI output ({@code aiExplanation},
 * {@code aiRecommendation}) so insights are auditable and don't need to be
 * regenerated (LLM calls are expensive / non-deterministic).
 */
@Entity
@Table(
        name = "customer_predictions",
        indexes = {
                @Index(name = "idx_pred_created_at", columnList = "created_at"),
                @Index(name = "idx_pred_customer_id", columnList = "customer_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerPrediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Client-supplied customer identifier (nullable for ad-hoc scoring). */
    @Column(name = "customer_id")
    private String customerId;

    // --- Snapshot of key input features (for dashboard context) ----------
    @Column(name = "tenure")
    private Integer tenure;

    @Column(name = "contract")
    private String contract;

    @Column(name = "monthly_charges")
    private Double monthlyCharges;

    @Column(name = "total_charges")
    private Double totalCharges;

    // --- Model output ----------------------------------------------------
    @Column(name = "churn_probability", nullable = false)
    private Double churnProbability;

    @Column(name = "churn_prediction", nullable = false)
    private Boolean churnPrediction;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", nullable = false, length = 16)
    private RiskLevel riskLevel;

    // --- GenAI / explainability (the "twist") ----------------------------
    @Column(name = "ai_explanation", columnDefinition = "TEXT")
    private String aiExplanation;

    @Column(name = "ai_recommendation", columnDefinition = "TEXT")
    private String aiRecommendation;

    /** False when the rule-based fallback was used (Ollama unavailable). */
    @Column(name = "ai_generated")
    private Boolean aiGenerated;

    // --- Provenance ------------------------------------------------------
    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 16)
    private PredictionSource source;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    /** Risk band derived from probability by the Python service. */
    public enum RiskLevel {
        LOW, MEDIUM, HIGH;

        public static RiskLevel from(String value) {
            return value == null ? LOW : RiskLevel.valueOf(value.trim().toUpperCase());
        }
    }

    /** Whether this prediction came from the single form or a bulk upload. */
    public enum PredictionSource {
        SINGLE, BATCH
    }
}
