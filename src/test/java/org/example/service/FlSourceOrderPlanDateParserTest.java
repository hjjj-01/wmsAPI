package org.example.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FlSourceOrderPlanDateParserTest {

    @Test
    void parsesStandardSourceNumber() {
        assertEquals("2026-09-24", FlSourceOrderPlanDateParser.parse("FX260924-0003"));
    }

    @Test
    void acceptsAdditionalBusinessSuffix() {
        assertEquals("2026-07-09", FlSourceOrderPlanDateParser.parse("FX260709-0004-2"));
    }

    @Test
    void trimsOuterWhitespace() {
        assertEquals("2026-09-24", FlSourceOrderPlanDateParser.parse("  FX260924-0003  "));
    }

    @Test
    void rejectsMissingFxDatePrefix() {
        assertThrows(IllegalArgumentException.class,
                () -> FlSourceOrderPlanDateParser.parse("CS-000001"));
    }

    @Test
    void rejectsInvalidCalendarDate() {
        assertThrows(IllegalArgumentException.class,
                () -> FlSourceOrderPlanDateParser.parse("FX260231-0003"));
    }
}
