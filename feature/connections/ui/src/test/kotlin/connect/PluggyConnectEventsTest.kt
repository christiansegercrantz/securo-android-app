package com.usesecuro.feature.connections.ui.connect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Connect's messages as its React Native SDK receives them. */
class PluggyConnectEventsTest {

    private val reader = PluggyEventReader()

    private fun location(query: String) = """{"type":"LOCATION","message":"https://connect.pluggy.ai/?$query"}"""

    @Test
    fun theLastEventDecides() {
        assertEquals(PluggyEvent.Other, reader.read(location("events=OPEN&timestamp=1")))
        assertEquals(
            PluggyEvent.Success("item-1"),
            reader.read(location("events=OPEN,SELECTED_INSTITUTION,SUCCESS&timestamp=2&item_id=item-1&item_status=UPDATED")),
        )
    }

    @Test
    fun theSameTimestampIsReadOnce() {
        assertEquals(PluggyEvent.Close, reader.read(location("events=CLOSE&timestamp=5")))
        assertEquals(PluggyEvent.Other, reader.read(location("events=CLOSE&timestamp=5")))
    }

    @Test
    fun aWindowSentToTheBackgroundCloses() {
        assertEquals(PluggyEvent.Close, reader.read(location("events=IN_BACKGROUND&timestamp=1")))
    }

    @Test
    fun anErrorKeepsOnlyConnectsCode() {
        assertEquals(
            PluggyEvent.Error("CONNECT_EMBED_ORIGIN_NOT_ALLOWED"),
            reader.read(location("events=ERROR&timestamp=1&error=CONNECT_EMBED_ORIGIN_NOT_ALLOWED%3A%20origin%20refused")),
        )
        assertEquals(PluggyEvent.Error(null), reader.read(location("events=ERROR&timestamp=2&error=Invalid%20credentials")))
    }

    @Test
    fun aSuccessWithoutItsItemIsAnError() {
        assertEquals(PluggyEvent.Error(null), reader.read(location("events=SUCCESS&timestamp=1")))
    }

    @Test
    fun aQueryAloneReadsToo() {
        val message = """{"type":"LOCATION","message":"?events=SUCCESS&timestamp=9&item_id=abc"}"""
        assertEquals(PluggyEvent.Success("abc"), reader.read(message))
    }

    @Test
    fun aBankPageOpensOutsideOnlyOverHttps() {
        assertEquals(
            PluggyEvent.OpenOutside("https://auth.bank.example/oauth?x=1"),
            reader.read("""{"type":"OAUTH_OPEN","message":"https://auth.bank.example/oauth?x=1"}"""),
        )
        assertEquals(PluggyEvent.Other, reader.read("""{"type":"LINK_OPEN","message":"javascript:alert(1)"}"""))
    }

    @Test
    fun anythingElseIsIgnored() {
        assertEquals(PluggyEvent.Other, reader.read("not json"))
        assertEquals(PluggyEvent.Other, reader.read("""{"type":"LOCATION","message":42}"""))
        assertEquals(PluggyEvent.Other, reader.read("""{"type":"UNKNOWN","message":"x"}"""))
        assertEquals(PluggyEvent.Other, reader.read(location("events=SUCCESS&timestamp=1&item_id=" + "a".repeat(20_000))))
    }

    @Test
    fun theWindowOpensWithTheTokenThemeAndLanguage() {
        assertEquals(
            "https://connect.pluggy.ai/?connect_token=a%2Bb&update_item=item-7&with_sandbox=true&lang=pt&theme=dark",
            pluggyConnectUrl("a+b", "item-7", "pt", dark = true, withSandbox = true),
        )
        assertEquals(
            "https://connect.pluggy.ai/?connect_token=t&lang=en&theme=light",
            pluggyConnectUrl("t", null, "de", dark = false, withSandbox = false),
        )
    }

    @Test
    fun onlyPluggysOwnPagesStayInTheWindow() {
        assertTrue(isPluggyPage("https://connect.pluggy.ai/step"))
        assertTrue(isPluggyPage("https://pluggy.ai/"))
        assertFalse(isPluggyPage("https://meu.pluggy.ai/"))
        assertFalse(isPluggyPage("http://connect.pluggy.ai/"))
        assertFalse(isPluggyPage("https://evilpluggy.ai/"))
        assertFalse(isPluggyPage("https://bank.example/"))
    }
}
