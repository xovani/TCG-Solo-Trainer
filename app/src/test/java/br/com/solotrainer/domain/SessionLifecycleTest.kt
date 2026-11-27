package br.com.solotrainer.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Test

class SessionLifecycleTest {
    private fun session(): TrainingSession {
        val d = Deck("lifecycle", "Fixture", DeckImporter.parse(CardCatalog.referenceList).entries)
        return SessionSetup.create("lifecycle", d, d, Difficulty.INTERMEDIATE, PlayerId.BOT,
            CardId("SVI", "063"), CardId("SVI", "063"), List(6) { CardId("SVE", "002") }, SessionSetup.checklist.indices.toSet(), 1)
            .copy(pendingBotChoice = PendingBotChoice("end", DecisionExplanation("end", "fixture")))
    }
    @Test fun `finish without result preserves cards audit and decks and clears pending choice`() {
        val s = session(); val next = SessionLifecycle.finish(s, null, "", 2)
        assertTrue(next.state.result!!.abandoned); assertNull(next.state.result!!.winner)
        assertEquals(s.state.bot, next.state.bot); assertEquals(s.state.botPrivateHand, next.state.botPrivateHand)
        assertEquals(s.botDeck, next.botDeck); assertEquals(s.humanDeck, next.humanDeck)
        assertNull(next.pendingBotChoice)
        assertEquals(s.state.events, next.state.events.dropLast(1))
        assertEquals(InformationOrigin.USER_REPORTED, next.state.events.last().origin)
        assertEquals(next, Json.decodeFromString<TrainingSession>(Json.encodeToString(next)))
    }
    @Test fun `declared winner is recorded explicitly and a finished game cannot finish twice`() {
        val next = SessionLifecycle.finish(session(), PlayerId.BOT, "Vitória informada", 2)
        assertFalse(next.state.result!!.abandoned); assertEquals(PlayerId.BOT, next.state.result!!.winner)
        assertThrows(IllegalArgumentException::class.java) { SessionLifecycle.finish(next, null, "", 3) }
        assertTrue(TrainingRulesEngine().legalActions(next.state, PlayerId.BOT).isEmpty())
    }
    @Test fun `old results decode as normal results rather than abandoned sessions`() {
        val result = Json.decodeFromString<GameResult>("""{"winner":null,"reason":"Empate"}""")
        assertFalse(result.abandoned)
    }
    @Test fun `experimental sessions retain opaque data after retirement and cannot undo into engine`() {
        val raw = Json.parseToJsonElement(Json.encodeToString(session())).jsonObject.toMutableMap()
        val payloads = mapOf(
            "gemma" to Json.parseToJsonElement("""{"phase":"BOT","cards":[{"ref":"private-1"}],"futureField":true}"""),
            "gemmaUndo" to Json.parseToJsonElement("""[{"phase":"HUMAN"}]"""),
            "gemmaPending" to Json.parseToJsonElement("""{"commands":[],"explanation":"pending"}"""),
            "gemmaReferences" to Json.parseToJsonElement("""{"MEG:77":{"english":{"name":"Mega Lucario ex"}}}"""),
        )
        raw.putAll(payloads)
        val retired = Json.decodeFromString<TrainingSession>(JsonObject(raw).toString())
        assertTrue(retired.isRetiredGenerative)
        val encoded = Json.parseToJsonElement(Json.encodeToString(retired)).jsonObject
        payloads.forEach { (key, value) -> assertEquals(value, encoded[key]) }
        val finished = SessionLifecycle.finish(retired, null, "", 2)
        assertEquals(retired.retiredGenerativeState, finished.retiredGenerativeState)
        assertEquals(retired.retiredGenerativeReferences, finished.retiredGenerativeReferences)
        assertNull(finished.retiredGenerativePending)
        assertThrows(IllegalArgumentException::class.java) { SessionSetup.undo(finished, 3) }
    }
    @Test fun `native sessions remain playable and legacy ruleset is always identified`() {
        val native = session()
        assertFalse(Json.decodeFromString<TrainingSession>(Json.encodeToString(native)).isRetiredGenerative)
        assertTrue(native.copy(state = native.state.copy(ruleset = "gemma-v1")).isRetiredGenerative)
    }
}
