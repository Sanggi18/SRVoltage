// Copyright (C) 2026 Sanggi18
// SPDX-License-Identifier: GPL-3.0-or-later

package com.srvoltage

import com.srvoltage.settings.AppLocaleManager
import com.srvoltage.ui.formatSignedMa
import com.srvoltage.ui.formatVolt
import com.srvoltage.ui.formatWatt
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun localeNormalization_handlesIndonesianAndEnglish() {
        assertEquals(AppLocaleManager.LANGUAGE_INDONESIAN, AppLocaleManager.normalizeLanguageCode("id"))
        assertEquals(AppLocaleManager.LANGUAGE_INDONESIAN, AppLocaleManager.normalizeLanguageCode("in"))
        assertEquals(AppLocaleManager.LANGUAGE_ENGLISH, AppLocaleManager.normalizeLanguageCode("en"))
        assertEquals(AppLocaleManager.LANGUAGE_ENGLISH, AppLocaleManager.normalizeLanguageCode("ja"))
    }

    @Test
    fun formatters_outputExpectedUnits() {
        assertEquals("5.00 V", formatVolt(5000).replace(',', '.'))
        assertEquals("15.0 W", formatWatt(15000).replace(',', '.'))
        assertEquals("+450 mA", formatSignedMa(450))
        assertEquals("-320 mA", formatSignedMa(-320))
    }
}
