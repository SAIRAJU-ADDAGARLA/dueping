package com.dueping;

import com.dueping.util.CsvUtils;
import com.dueping.util.PhoneUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PhoneAndCsvUtilsTest {

    @Test
    void normalizesIndianPhoneNumbersForWhatsApp() {
        assertEquals("919876543210", PhoneUtils.normalizeForWhatsApp("9876543210"));
        assertEquals("919876543210", PhoneUtils.normalizeForWhatsApp("098765 43210"));
        assertEquals("919876543210", PhoneUtils.normalizeForWhatsApp("+91 98765-43210"));
    }

    @Test
    void escapesCsvValuesAndBlocksFormulaInjection() {
        assertEquals("'=SUM(A1:A2)", CsvUtils.escape("=SUM(A1:A2)"));
        assertEquals("'=1+1", CsvUtils.escape("=1+1"));
        assertEquals("\"Hello, World\"", CsvUtils.escape("Hello, World"));
        assertEquals("\"Line \"\"one\"\"\"", CsvUtils.escape("Line \"one\""));
    }
}
