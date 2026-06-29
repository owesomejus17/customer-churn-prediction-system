package com.portfolio.churn.service;

import com.portfolio.churn.client.PythonClientService;
import com.portfolio.churn.dto.BulkUploadResultDto;
import com.portfolio.churn.dto.CustomerProfileDto;
import com.portfolio.churn.dto.PredictionResultDto;
import com.portfolio.churn.dto.python.PythonBatchResponse;
import com.portfolio.churn.dto.python.PythonPredictionResponse;
import com.portfolio.churn.entity.CustomerPrediction;
import com.portfolio.churn.entity.CustomerPrediction.PredictionSource;
import com.portfolio.churn.entity.CustomerPrediction.RiskLevel;
import com.portfolio.churn.repository.CustomerPredictionRepository;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Core orchestration: call the Python service, persist results, and shape the
 * response for the dashboard. The controller stays thin; all business logic and
 * persistence live here.
 */
@Service
public class PredictionService {

    private static final Logger log = LoggerFactory.getLogger(PredictionService.class);

    private final PythonClientService pythonClient;
    private final CsvParserService csvParser;
    private final CustomerPredictionRepository repository;
    private final int defaultHistoryLimit;

    public PredictionService(
            PythonClientService pythonClient,
            CsvParserService csvParser,
            CustomerPredictionRepository repository,
            org.springframework.core.env.Environment env) {
        this.pythonClient = pythonClient;
        this.csvParser = csvParser;
        this.repository = repository;
        this.defaultHistoryLimit =
                Integer.parseInt(env.getProperty("app.history.default-limit", "50"));
    }

    /** Score one customer, persist the full AI breakdown, return enriched result. */
    @Transactional
    public PredictionResultDto predictSingle(CustomerProfileDto profile) {
        PythonPredictionResponse py = pythonClient.predictSingle(profile);

        CustomerPrediction entity = toEntity(profile, py);
        entity = repository.save(entity);
        log.info("Saved single prediction id={} prob={} risk={}",
                entity.getId(), entity.getChurnProbability(), entity.getRiskLevel());

        return PredictionResultDto.from(entity, mapFeatures(py));
    }

    /** Parse the CSV, batch-score via Python, persist all rows, return summary. */
    @Transactional
    public BulkUploadResultDto predictBulk(org.springframework.web.multipart.MultipartFile file) {
        CsvParserService.ParseResult parsed = csvParser.parse(file);
        int totalRows = parsed.customers().size() + parsed.errors().size();

        if (parsed.customers().isEmpty()) {
            return new BulkUploadResultDto(totalRows, 0, 0, List.of(), parsed.errors());
        }

        PythonBatchResponse batch = pythonClient.predictBatch(parsed.customers());

        // Pair each input row with its scored result (order preserved by Python).
        List<CustomerPrediction> toSave = new ArrayList<>();
        List<BulkUploadResultDto.Row> rows = new ArrayList<>();
        int highRisk = 0;

        for (int i = 0; i < batch.results().size(); i++) {
            CustomerProfileDto profile = parsed.customers().get(i);
            PythonBatchResponse.Item item = batch.results().get(i);

            RiskLevel risk = RiskLevel.from(item.riskLevel());
            if (risk == RiskLevel.HIGH) {
                highRisk++;
            }

            toSave.add(CustomerPrediction.builder()
                    .customerId(item.customerID() != null ? item.customerID() : profile.customerID())
                    .tenure(profile.tenure())
                    .contract(profile.contract())
                    .monthlyCharges(profile.monthlyCharges())
                    .totalCharges(profile.totalCharges())
                    .churnProbability(item.churnProbability())
                    .churnPrediction(item.churnPrediction())
                    .riskLevel(risk)
                    .source(PredictionSource.BATCH)
                    .build());

            rows.add(new BulkUploadResultDto.Row(
                    item.customerID() != null ? item.customerID() : profile.customerID(),
                    item.churnProbability(),
                    item.churnPrediction(),
                    risk.name()));
        }

        repository.saveAll(toSave);
        log.info("Bulk upload: saved {} predictions ({} high-risk)", toSave.size(), highRisk);

        return new BulkUploadResultDto(
                totalRows, toSave.size(), highRisk, rows, parsed.errors());
    }

    /** Most recent predictions for the dashboard history view. */
    @Transactional(readOnly = true)
    public List<PredictionResultDto> getHistory(Integer limit) {
        int size = (limit != null && limit > 0) ? limit : defaultHistoryLimit;
        return repository
                .findAllByOrderByCreatedAtDesc(PageRequest.of(0, size))
                .stream()
                .map(PredictionResultDto::from)
                .toList();
    }

    // --- mapping helpers -------------------------------------------------

    private CustomerPrediction toEntity(CustomerProfileDto profile, PythonPredictionResponse py) {
        var insight = py.aiInsight();
        return CustomerPrediction.builder()
                .customerId(py.customerID() != null ? py.customerID() : profile.customerID())
                .tenure(profile.tenure())
                .contract(profile.contract())
                .monthlyCharges(profile.monthlyCharges())
                .totalCharges(profile.totalCharges())
                .churnProbability(py.churnProbability())
                .churnPrediction(py.churnPrediction())
                .riskLevel(RiskLevel.from(py.riskLevel()))
                .aiExplanation(insight != null ? insight.reason() : null)
                .aiRecommendation(insight != null ? insight.recommendation() : null)
                .aiGenerated(insight != null ? insight.generated() : null)
                .source(PredictionSource.SINGLE)
                .build();
    }

    private List<PredictionResultDto.FeatureImpactDto> mapFeatures(PythonPredictionResponse py) {
        if (py.topFeatures() == null) {
            return List.of();
        }
        return py.topFeatures().stream()
                .map(f -> new PredictionResultDto.FeatureImpactDto(
                        f.feature(), f.value(), f.importance()))
                .toList();
    }
}
