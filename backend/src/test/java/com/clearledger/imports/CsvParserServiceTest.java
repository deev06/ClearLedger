package com.clearledger.imports;

import com.clearledger.common.exception.ValidationException;
import com.clearledger.imports.domain.SourceSystem;
import com.clearledger.imports.service.CsvParserService;
import com.clearledger.trades.domain.TradeRecord;
import com.clearledger.trades.domain.TradeSide;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CsvParserServiceTest {

    private CsvParserService csvParserService;
    private UUID batchId;

    @BeforeEach
    void setUp() {
        csvParserService = new CsvParserService();
        batchId = UUID.randomUUID();
    }

    @Test
    @DisplayName("Should successfully parse valid CSV rows with trimmed case-insensitive headers")
    void testParseValidCsv() {
        String csv = """
                TRADE_REF, account_code, INSTRUMENT, side, quantity, price, currency, trade_date, settlement_date, counterparty
                TRD-001, ACCT-01, ACME, BUY, 100.50, 42.125, USD, 2026-09-01, 2026-09-03, Northstar Capital
                TRD-002, ACCT-02, NOVA, SELL, 200, 15.000, EUR, 2026-09-02, 2026-09-04, Harbor Markets
                """;

        ByteArrayInputStream in = new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8));
        CsvParserService.ParseResult result = csvParserService.parse(in, batchId, SourceSystem.COUNTERPARTY);

        assertEquals(2, result.totalRows());
        assertEquals(2, result.validRecords().size());
        assertEquals(0, result.rowErrors().size());

        TradeRecord r1 = result.validRecords().get(0);
        assertEquals("TRD-001", r1.getTradeRef());
        assertEquals("ACCT-01", r1.getAccountCode());
        assertEquals("ACME", r1.getInstrument());
        assertEquals(TradeSide.BUY, r1.getSide());
        assertEquals(0, new BigDecimal("100.50").compareTo(r1.getQuantity()));
        assertEquals(0, new BigDecimal("42.125").compareTo(r1.getPrice()));
        assertEquals("USD", r1.getCurrency());
        assertEquals(LocalDate.of(2026, 9, 1), r1.getTradeDate());
        assertEquals(LocalDate.of(2026, 9, 3), r1.getSettlementDate());
        assertEquals("Northstar Capital", r1.getCounterparty());
    }

    @Test
    @DisplayName("Should throw ValidationException on missing required header")
    void testMissingRequiredHeader() {
        String csv = """
                trade_ref,account_code,instrument,side,quantity,price,currency,trade_date,settlement_date
                TRD-001,ACCT-01,ACME,BUY,100,42.0,USD,2026-09-01,2026-09-03
                """;

        ByteArrayInputStream in = new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8));
        ValidationException ex = assertThrows(ValidationException.class, () ->
                csvParserService.parse(in, batchId, SourceSystem.INTERNAL_LEDGER));

        assertTrue(ex.getMessage().contains("Missing required CSV header: counterparty"));
    }

    @Test
    @DisplayName("Should throw ValidationException on empty file")
    void testEmptyCsv() {
        String csv = "";
        ByteArrayInputStream in = new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8));
        assertThrows(ValidationException.class, () ->
                csvParserService.parse(in, batchId, SourceSystem.COUNTERPARTY));
    }

    @Test
    @DisplayName("Should capture row errors for invalid decimals, invalid dates, and invalid trade side while accepting valid rows")
    void testRowLevelErrors() {
        String csv = """
                trade_ref,account_code,instrument,side,quantity,price,currency,trade_date,settlement_date,counterparty
                TRD-001,ACCT-01,ACME,BUY,100,42.00,USD,2026-09-01,2026-09-03,Northstar
                TRD-002,ACCT-01,ACME,HOLD,100,42.00,USD,2026-09-01,2026-09-03,Northstar
                TRD-003,ACCT-01,ACME,SELL,-50,42.00,USD,2026-09-01,2026-09-03,Northstar
                TRD-004,ACCT-01,ACME,BUY,50,-10.00,USD,2026-09-01,2026-09-03,Northstar
                TRD-005,ACCT-01,ACME,BUY,50,42.00,USDOLLARS,2026-09-01,2026-09-03,Northstar
                TRD-006,ACCT-01,ACME,BUY,50,42.00,USD,not-a-date,2026-09-03,Northstar
                """;

        ByteArrayInputStream in = new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8));
        CsvParserService.ParseResult result = csvParserService.parse(in, batchId, SourceSystem.COUNTERPARTY);

        assertEquals(6, result.totalRows());
        assertEquals(1, result.validRecords().size());
        assertEquals(5, result.rowErrors().size());

        assertEquals("TRD-001", result.validRecords().get(0).getTradeRef());

        // Row 3 (TRD-002): invalid side
        assertEquals(3, result.rowErrors().get(0).getRowNumber());
        assertTrue(result.rowErrors().get(0).getErrorMessage().contains("side must be BUY or SELL"));

        // Row 4 (TRD-003): negative quantity
        assertEquals(4, result.rowErrors().get(1).getRowNumber());
        assertTrue(result.rowErrors().get(1).getErrorMessage().contains("quantity must be greater than zero"));

        // Row 5 (TRD-004): negative price
        assertEquals(5, result.rowErrors().get(2).getRowNumber());
        assertTrue(result.rowErrors().get(2).getErrorMessage().contains("price must be non-negative"));

        // Row 6 (TRD-005): invalid currency length
        assertEquals(6, result.rowErrors().get(3).getRowNumber());
        assertTrue(result.rowErrors().get(3).getErrorMessage().contains("currency must be a 3-character ISO code"));

        // Row 7 (TRD-006): invalid date format
        assertEquals(7, result.rowErrors().get(4).getRowNumber());
        assertTrue(result.rowErrors().get(4).getErrorMessage().contains("trade_date must follow ISO YYYY-MM-DD"));
    }
}
