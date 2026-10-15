package com.clearledger.imports.service;

import com.clearledger.common.exception.ValidationException;
import com.clearledger.imports.domain.ImportRowError;
import com.clearledger.imports.domain.SourceSystem;
import com.clearledger.trades.domain.TradeRecord;
import com.clearledger.trades.domain.TradeSide;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class CsvParserService {

    public static final List<String> REQUIRED_COLUMNS = List.of(
            "trade_ref", "account_code", "instrument", "side", "quantity",
            "price", "currency", "trade_date", "settlement_date", "counterparty"
    );

    public record ParseResult(
            List<TradeRecord> validRecords,
            List<ImportRowError> rowErrors,
            int totalRows
    ) {}

    public ParseResult parse(InputStream inputStream, UUID batchId, SourceSystem sourceSystem) {
        List<TradeRecord> validRecords = new ArrayList<>();
        List<ImportRowError> rowErrors = new ArrayList<>();
        int totalRows = 0;

        try (Reader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
            CSVFormat format = CSVFormat.DEFAULT.builder()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .setIgnoreHeaderCase(true)
                    .setTrim(true)
                    .build();

            CSVParser parser;
            try {
                parser = format.parse(reader);
            } catch (Exception e) {
                throw new ValidationException("Malformed CSV file: " + e.getMessage());
            }

            Map<String, Integer> headerMap = parser.getHeaderMap();
            if (headerMap == null || headerMap.isEmpty()) {
                throw new ValidationException("CSV file is empty or missing header row.");
            }

            // Case-insensitive check of required columns
            Map<String, String> lowerToActualHeader = new HashMap<>();
            for (String col : headerMap.keySet()) {
                if (col != null) {
                    lowerToActualHeader.put(col.trim().toLowerCase(Locale.ROOT), col);
                }
            }

            for (String req : REQUIRED_COLUMNS) {
                if (!lowerToActualHeader.containsKey(req.toLowerCase(Locale.ROOT))) {
                    throw new ValidationException("Missing required CSV header: " + req);
                }
            }

            Instant now = Instant.now();

            for (CSVRecord record : parser) {
                totalRows++;
                int fileRowNumber = (int) record.getRecordNumber() + 1; // 1-indexed (header is 1, data rows start at 2)
                String rawRow = String.join(",", record);

                List<String> fieldErrors = new ArrayList<>();

                String tradeRef = getField(record, lowerToActualHeader, "trade_ref");
                if (isBlank(tradeRef)) {
                    fieldErrors.add("trade_ref is required");
                }

                String accountCode = getField(record, lowerToActualHeader, "account_code");
                if (isBlank(accountCode)) {
                    fieldErrors.add("account_code is required");
                }

                String instrument = getField(record, lowerToActualHeader, "instrument");
                if (isBlank(instrument)) {
                    fieldErrors.add("instrument is required");
                }

                String sideStr = getField(record, lowerToActualHeader, "side");
                TradeSide side = null;
                if (isBlank(sideStr)) {
                    fieldErrors.add("side is required");
                } else {
                    try {
                        side = TradeSide.valueOf(sideStr.trim().toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException e) {
                        fieldErrors.add("side must be BUY or SELL (was: " + sideStr + ")");
                    }
                }

                String quantityStr = getField(record, lowerToActualHeader, "quantity");
                BigDecimal quantity = null;
                if (isBlank(quantityStr)) {
                    fieldErrors.add("quantity is required");
                } else {
                    try {
                        quantity = new BigDecimal(quantityStr.trim());
                        if (quantity.compareTo(BigDecimal.ZERO) <= 0) {
                            fieldErrors.add("quantity must be greater than zero (was: " + quantityStr + ")");
                        } else if (quantity.scale() > 6) {
                            fieldErrors.add("quantity scale exceeds 6 decimal places");
                        }
                    } catch (NumberFormatException e) {
                        fieldErrors.add("quantity must be a valid decimal number (was: " + quantityStr + ")");
                    }
                }

                String priceStr = getField(record, lowerToActualHeader, "price");
                BigDecimal price = null;
                if (isBlank(priceStr)) {
                    fieldErrors.add("price is required");
                } else {
                    try {
                        price = new BigDecimal(priceStr.trim());
                        if (price.compareTo(BigDecimal.ZERO) < 0) {
                            fieldErrors.add("price must be non-negative (was: " + priceStr + ")");
                        } else if (price.scale() > 6) {
                            fieldErrors.add("price scale exceeds 6 decimal places");
                        }
                    } catch (NumberFormatException e) {
                        fieldErrors.add("price must be a valid decimal number (was: " + priceStr + ")");
                    }
                }

                String currency = getField(record, lowerToActualHeader, "currency");
                if (isBlank(currency)) {
                    fieldErrors.add("currency is required");
                } else {
                    currency = currency.trim().toUpperCase(Locale.ROOT);
                    if (currency.length() != 3) {
                        fieldErrors.add("currency must be a 3-character ISO code (was: " + currency + ")");
                    }
                }

                String tradeDateStr = getField(record, lowerToActualHeader, "trade_date");
                LocalDate tradeDate = null;
                if (isBlank(tradeDateStr)) {
                    fieldErrors.add("trade_date is required");
                } else {
                    try {
                        tradeDate = LocalDate.parse(tradeDateStr.trim());
                    } catch (DateTimeParseException e) {
                        fieldErrors.add("trade_date must follow ISO YYYY-MM-DD (was: " + tradeDateStr + ")");
                    }
                }

                String settlementDateStr = getField(record, lowerToActualHeader, "settlement_date");
                LocalDate settlementDate = null;
                if (isBlank(settlementDateStr)) {
                    fieldErrors.add("settlement_date is required");
                } else {
                    try {
                        settlementDate = LocalDate.parse(settlementDateStr.trim());
                    } catch (DateTimeParseException e) {
                        fieldErrors.add("settlement_date must follow ISO YYYY-MM-DD (was: " + settlementDateStr + ")");
                    }
                }

                String counterparty = getField(record, lowerToActualHeader, "counterparty");
                if (isBlank(counterparty)) {
                    fieldErrors.add("counterparty is required");
                }

                if (!fieldErrors.isEmpty()) {
                    String combinedMessage = String.join("; ", fieldErrors);
                    rowErrors.add(new ImportRowError(
                            UUID.randomUUID(),
                            batchId,
                            fileRowNumber,
                            "row",
                            combinedMessage,
                            rawRow,
                            now
                    ));
                } else {
                    TradeRecord trade = new TradeRecord(
                            UUID.randomUUID(),
                            batchId,
                            sourceSystem,
                            fileRowNumber,
                            tradeRef.trim(),
                            accountCode.trim(),
                            instrument.trim(),
                            side,
                            quantity,
                            price,
                            currency,
                            tradeDate,
                            settlementDate,
                            counterparty.trim(),
                            now
                    );
                    validRecords.add(trade);
                }
            }
        } catch (ValidationException ve) {
            throw ve;
        } catch (Exception ex) {
            throw new ValidationException("Failed to parse CSV file: " + ex.getMessage());
        }

        return new ParseResult(validRecords, rowErrors, totalRows);
    }

    private String getField(CSVRecord record, Map<String, String> lowerToActualHeader, String key) {
        String actualCol = lowerToActualHeader.get(key.toLowerCase(Locale.ROOT));
        if (actualCol == null) return null;
        try {
            return record.get(actualCol);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
