package com.voiceshield.mobile.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RiskPolicyTest {
    @Test
    fun legacyLabelsMapToAdvisoryRisk() {
        assertEquals(RiskLevel.LOW, RiskPolicy.fromLegacyLabel("SAFE"))
        assertEquals(RiskLevel.MEDIUM, RiskPolicy.fromLegacyLabel("suspicious"))
        assertEquals(RiskLevel.HIGH, RiskPolicy.fromLegacyLabel(" SCAM "))
    }

    @Test
    fun unknownLegacyLabelDoesNotInventRisk() {
        assertEquals(RiskLevel.NOT_ANALYZED, RiskPolicy.fromLegacyLabel(null))
        assertEquals(RiskLevel.NOT_ANALYZED, RiskPolicy.fromLegacyLabel("ERROR"))
    }
}
