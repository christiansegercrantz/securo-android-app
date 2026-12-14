package com.usesecuro.feature.settings.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HostedSecuroTest {
    @Test
    fun theDefaultServersHostIsHosted() {
        assertTrue(HostedSecuro.isHosted("homolog.usesecuro.com", "https://homolog.usesecuro.com"))
        assertTrue(HostedSecuro.isHosted("App.UseSecuro.com", "https://app.usesecuro.com/"))
    }

    @Test
    fun anotherServerIsSelfHosted() {
        assertFalse(HostedSecuro.isHosted("securo.lan", "https://homolog.usesecuro.com"))
        assertFalse(HostedSecuro.isHosted("usesecuro.com.evil.example", "https://usesecuro.com"))
    }

    @Test
    fun noDefaultServerOrNoSignInIsNeverHosted() {
        assertFalse(HostedSecuro.isHosted("homolog.usesecuro.com", ""))
        assertFalse(HostedSecuro.isHosted(null, "https://homolog.usesecuro.com"))
        assertFalse(HostedSecuro.isHosted("homolog.usesecuro.com", "not a url"))
    }

    @Test
    fun theRequestIsWrittenIntoTheMailtoLink() {
        assertEquals(
            "mailto:info@usesecuro.com?subject=Excluir%20conta&body=Conta%3A%20ana%40example.com",
            HostedSecuro.deletionMailto("Excluir conta", "Conta: ana@example.com"),
        )
    }
}
