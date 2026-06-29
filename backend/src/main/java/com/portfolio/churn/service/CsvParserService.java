package com.portfolio.churn.service;

import com.portfolio.churn.dto.CustomerProfileDto;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Parses an uploaded Telco-format CSV into {@link CustomerProfileDto} rows.
 *
 * <p>Per the chosen architecture, the Java backend owns CSV parsing and sends
 * clean JSON to the Python service. Malformed rows are collected as errors
 * rather than aborting the whole upload.
 */
@Service
public class CsvParserService {

    private static final Logger log = LoggerFactory.getLogger(CsvParserService.class);

    /** Result bundle: successfully parsed rows + human-readable row errors. */
    public record ParseResult(List<CustomerProfileDto> customers, List<String> errors) {
    }

    public ParseResult parse(MultipartFile file) {
        List<CustomerProfileDto> customers = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreSurroundingSpaces(true)
                .setTrim(true)
                .build();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
             CSVParser parser = format.parse(reader)) {

            for (CSVRecord record : parser) {
                try {
                    customers.add(toDto(record));
                } catch (IllegalArgumentException ex) {
                    errors.add("Row " + record.getRecordNumber() + ": " + ex.getMessage());
                }
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("Could not read CSV file: " + ex.getMessage(), ex);
        }

        log.info("Parsed CSV: {} valid rows, {} errors", customers.size(), errors.size());
        return new ParseResult(customers, errors);
    }

    private CustomerProfileDto toDto(CSVRecord r) {
        return new CustomerProfileDto(
                opt(r, "customerID"),
                req(r, "gender"),
                parseInt(r, "SeniorCitizen"),
                req(r, "Partner"),
                req(r, "Dependents"),
                parseInt(r, "tenure"),
                req(r, "PhoneService"),
                req(r, "MultipleLines"),
                req(r, "InternetService"),
                req(r, "OnlineSecurity"),
                req(r, "OnlineBackup"),
                req(r, "DeviceProtection"),
                req(r, "TechSupport"),
                req(r, "StreamingTV"),
                req(r, "StreamingMovies"),
                req(r, "Contract"),
                req(r, "PaperlessBilling"),
                req(r, "PaymentMethod"),
                parseDouble(r, "MonthlyCharges"),
                parseTotalCharges(r)
        );
    }

    // --- Field helpers ---------------------------------------------------

    private static boolean has(CSVRecord r, String col) {
        return r.isMapped(col) && r.get(col) != null && !r.get(col).isBlank();
    }

    private static String opt(CSVRecord r, String col) {
        return has(r, col) ? r.get(col).trim() : null;
    }

    private static String req(CSVRecord r, String col) {
        if (!has(r, col)) {
            throw new IllegalArgumentException("missing required column '" + col + "'");
        }
        return r.get(col).trim();
    }

    private static Integer parseInt(CSVRecord r, String col) {
        try {
            return Integer.parseInt(req(r, col));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + col + "' is not an integer");
        }
    }

    private static Double parseDouble(CSVRecord r, String col) {
        try {
            return Double.parseDouble(req(r, col));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + col + "' is not a number");
        }
    }

    /**
     * TotalCharges in the Telco dataset can be a blank string for brand-new
     * customers. Mirror the Python pipeline: treat blank as 0.0 (the model's
     * imputer handles the rest server-side).
     */
    private static Double parseTotalCharges(CSVRecord r) {
        if (!has(r, "TotalCharges")) {
            return 0.0;
        }
        try {
            return Double.parseDouble(r.get("TotalCharges").trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}
