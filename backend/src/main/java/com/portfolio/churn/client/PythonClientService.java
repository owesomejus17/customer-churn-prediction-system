package com.portfolio.churn.client;

import com.portfolio.churn.dto.CustomerProfileDto;
import com.portfolio.churn.dto.python.PythonBatchResponse;
import com.portfolio.churn.dto.python.PythonPredictionResponse;
import com.portfolio.churn.exception.PythonServiceException;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

/**
 * Thin client wrapping all HTTP calls to the Python/FastAPI ML service.
 *
 * <p>This is the single integration point: the service layer never touches
 * {@link WebClient} directly. All transport/remote failures are normalized into
 * {@link PythonServiceException}.
 */
@Service
public class PythonClientService {

    private static final Logger log = LoggerFactory.getLogger(PythonClientService.class);

    private final WebClient webClient;
    private final Duration timeout;

    public PythonClientService(
            WebClient pythonWebClient,
            @Value("${app.python-service.timeout-seconds}") int timeoutSeconds) {
        this.webClient = pythonWebClient;
        this.timeout = Duration.ofSeconds(timeoutSeconds);
    }

    /** Score one customer; the response includes the AI insight if at-risk. */
    public PythonPredictionResponse predictSingle(CustomerProfileDto profile) {
        try {
            return webClient.post()
                    .uri("/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(profile)
                    .retrieve()
                    .onStatus(
                            status -> status.isError(),
                            resp -> resp.bodyToMono(String.class)
                                    .defaultIfEmpty("")
                                    .map(body -> new PythonServiceException(
                                            "Python /predict returned "
                                                    + resp.statusCode() + ": " + body)))
                    .bodyToMono(PythonPredictionResponse.class)
                    .timeout(timeout)
                    .block();
        } catch (WebClientResponseException e) {
            throw new PythonServiceException(
                    "Python service error on /predict: " + e.getStatusCode(), e);
        } catch (WebClientRequestException e) {
            throw new PythonServiceException(
                    "Cannot reach Python service at /predict (is it running?)", e);
        }
    }

    /** Score many customers in one vectorized call (no per-row AI insight). */
    public PythonBatchResponse predictBatch(List<CustomerProfileDto> profiles) {
        try {
            return webClient.post()
                    .uri("/predict-batch")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(profiles)
                    .retrieve()
                    .onStatus(
                            status -> status.isError(),
                            resp -> resp.bodyToMono(String.class)
                                    .defaultIfEmpty("")
                                    .map(body -> new PythonServiceException(
                                            "Python /predict-batch returned "
                                                    + resp.statusCode() + ": " + body)))
                    .bodyToMono(PythonBatchResponse.class)
                    .timeout(timeout)
                    .block();
        } catch (WebClientResponseException e) {
            throw new PythonServiceException(
                    "Python service error on /predict-batch: " + e.getStatusCode(), e);
        } catch (WebClientRequestException e) {
            throw new PythonServiceException(
                    "Cannot reach Python service at /predict-batch (is it running?)", e);
        }
    }
}
