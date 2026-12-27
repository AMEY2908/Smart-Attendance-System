package com.example.smartattendance

import com.example.smartattendance.data.network.refusesLogin
import com.example.smartattendance.ui.screens.reusableFix
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseNineTest {
    @Test fun onlyADefiniteRefusalEndsTheLogin() {
        assertTrue(refusesLogin(400))
        assertTrue(refusesLogin(401))
        assertTrue(refusesLogin(403))
        for (temporary in listOf(408, 429, 500, 502, 503, 504)) assertFalse(refusesLogin(temporary))
    }

    @Test fun oldOrFutureLocationIsNotReused() {
        assertTrue(reusableFix(0L))
        assertTrue(reusableFix(20_000_000_000L))
        assertFalse(reusableFix(20_000_000_001L))
        assertFalse(reusableFix(-1L))
    }
}
