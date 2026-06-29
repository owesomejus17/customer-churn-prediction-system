package com.portfolio.churn.controller;

import com.portfolio.churn.dto.BulkUploadResultDto;
import com.portfolio.churn.dto.CustomerProfileDto;
import com.portfolio.churn.dto.PredictionResultDto;
import com.portfolio.churn.service.PredictionService;
import jakarta.validation.Valid;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST API consumed by the React dashboard.
 *
 * <pre>
 *   POST /api/predictions/single  – score one customer + persist AI breakdown
 *   POST /api/predictions/upload  – multipart CSV → batch score + persist
 *   GET  /api/predictions/history – recent prediction logs
 * </pre>
 */
@RestController
@RequestMapping("/api/predictions")
public class PredictionController {

    private static final Logger log = LoggerFactory.getLogger(PredictionController.class);

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping("/single")
    public PredictionResultDto predictSingle(@Valid @RequestBody CustomerProfileDto profile) {
        log.info("Single prediction request for customerID={}", profile.customerID());
        return predictionService.predictSingle(profile);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BulkUploadResultDto uploadCsv(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty.");
        }
        log.info("Bulk upload: {} ({} bytes)", file.getOriginalFilename(), file.getSize());
        return predictionService.predictBulk(file);
    }

    @GetMapping("/history")
    public List<PredictionResultDto> getHistory(
            @RequestParam(value = "limit", required = false) Integer limit) {
        return predictionService.getHistory(limit);
    }

    /** Simple liveness probe for the backend itself. */
    @GetMapping("/health")
    @ResponseStatus(HttpStatus.OK)
    public String health() {
        return "ok";
    }
}
