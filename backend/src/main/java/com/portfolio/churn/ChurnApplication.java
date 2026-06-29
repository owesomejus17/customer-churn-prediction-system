package com.portfolio.churn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Churn Prediction backend.
 *
 * <p>Responsibilities of this service:
 * <ul>
 *   <li>Expose REST endpoints to the React dashboard.</li>
 *   <li>Delegate scoring + explainability to the Python/FastAPI service.</li>
 *   <li>Persist every prediction (incl. AI insights) to PostgreSQL.</li>
 * </ul>
 */
@SpringBootApplication
public class ChurnApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChurnApplication.class, args);
    }
}
