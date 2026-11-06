package com.hackidim.mobilajanda.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyFormatterTest {
    @Test fun formatsThousandSeparatorsAndCents() {
        assertEquals("1.000,00", MoneyFormatter.formatKurus(100000))
        assertEquals("1.500.000,00", MoneyFormatter.formatKurus(150000000))
        assertEquals("1.250,50", MoneyFormatter.formatKurus(125050))
    }

    @Test fun parsesTurkishMoneyInput() {
        assertEquals(100000L, MoneyFormatter.parseKurus("1.000"))
        assertEquals(150000000L, MoneyFormatter.parseKurus("1.500.000"))
        assertEquals(125050L, MoneyFormatter.parseKurus("1.250,50"))
        assertEquals(123400L, MoneyFormatter.parseKurus("1234"))
    }

    @Test fun rejectsInvalidAmounts() {
        assertNull(MoneyFormatter.parseKurus("12,345"))
        assertNull(MoneyFormatter.parseKurus("abc"))
        assertNull(MoneyFormatter.parseKurus(""))
    }

    @Test fun sanitizesComposeInputWithoutEditText() {
        assertEquals("1250,50", MoneyFormatter.sanitizeInput("1.250,50"))
        assertEquals("1250,5", MoneyFormatter.sanitizeInput("1.250,5"))
        assertEquals("1250", MoneyFormatter.sanitizeInput("1.250"))
    }
}