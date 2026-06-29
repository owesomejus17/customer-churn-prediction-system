package com.portfolio.churn.repository;

import com.portfolio.churn.entity.CustomerPrediction;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for prediction history.
 *
 * <p>Query methods are derived from their names — no implementation needed.
 */
@Repository
public interface CustomerPredictionRepository extends JpaRepository<CustomerPrediction, Long> {

    /** Most recent predictions first; {@link Pageable} caps the result size. */
    List<CustomerPrediction> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /** Count of currently high-risk predictions (for dashboard KPIs). */
    long countByRiskLevel(CustomerPrediction.RiskLevel riskLevel);
}
