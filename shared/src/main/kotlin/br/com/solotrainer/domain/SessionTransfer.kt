package br.com.solotrainer.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest

@Serializable
private data class SessionPackage(val format: String = "solo-trainer-session", val version: Int = 1,
    val payload: String, val sha256: String)

/** Explicit full-session transfer: contains BOT hidden zones; never included in a BOT prompt. */
object SessionTransfer {
    const val MAX_BYTES = 16 * 1024 * 1024
    private val json = Json { ignoreUnknownKeys=false; encodeDefaults=true }
    fun encode(session:TrainingSession):String {
        validate(session)
        val payload=json.encodeToString(session)
        return json.encodeToString(SessionPackage(payload=payload,sha256=hash(payload))).also { bounded(it) }
    }
    fun decode(text:String):TrainingSession {
        bounded(text)
        val pack=json.decodeFromString<SessionPackage>(text)
        require(pack.format=="solo-trainer-session" && pack.version==1) { "Formato de partida incompatível." }
        bounded(pack.payload)
        require(hash(pack.payload)==pack.sha256) { "Arquivo de partida corrompido: SHA-256 divergente." }
        return json.decodeFromString<TrainingSession>(pack.payload).also(::validate)
    }
    fun validate(s:TrainingSession) {
        require(!s.isRetiredGenerative && s.state.id.isNotBlank() && s.state.id.length<=160)
        require(s.botPolicyVersion in 1..2) { "Versão de estratégia incompatível." }
        MatchSeriesRules.validate(s)
        require(s.matchClock?.valid()!=false) { "Cronômetro de partida inválido." }
        require(s.undo.size<=30 && s.humanDeck.total==60 && s.botDeck.total==60)
        require(s.humanDeck.entries.size<=60 && s.botDeck.entries.size<=60)
        require(s.state.effectKnowledge?.usable != false) { "Conhecimento fixado incompatível." }
        val lookup=s.state.cardLookup
        require(s.state.realRules || s.state.ruleset==SoloGuidedTraining.RULESET) { "Modalidade de partida não suportada." }
        if(s.state.realRules) require(lookup.supports(s.humanDeck) && lookup.supports(s.botDeck)) { "A partida exige efeitos não suportados nesta versão." }
        (s.undo+s.state).forEach { state ->
            require(state.id==s.state.id && state.events.size<=20000 && state.effects.size<=100)
            require(state.turn.number in 1..100000 && state.botPrivateHand.size<=60)
            require(DeckLibrary.fingerprint(Deck("h","h",state.humanDeckEntries))==DeckLibrary.fingerprint(s.humanDeck))
            require(DeckLibrary.fingerprint(Deck("b","b",state.botDeckEntries))==DeckLibrary.fingerprint(s.botDeck))
            PlayerId.entries.forEach { p ->
                val b=state.board(p)
                require(b.prizesRemaining in 0..6 && b.handCount in 0..60 && b.knownDeckCount in 0..60)
                require(b.bench.size<=8 && b.discard.size<=60 && b.lostZone.size<=60)
                require(RulesSupport.inPlay(b).all { it.damage in 0..10000 && it.energies.size<=60 && it.evolutionStack.size<=10 })
                CardAccounting.requireComplete(state,p)
            }
            VirtualBot.validate(state)
        }
    }
    private fun hash(s:String)=MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    private fun bounded(text:String) {
        require(text.length<=MAX_BYTES && text.toByteArray(Charsets.UTF_8).size<=MAX_BYTES) { "Arquivo excede 16 MB." }
        var quoted=false;var escaped=false;var depth=0
        for(c in text) {
            if(quoted) { if(escaped)escaped=false else if(c=='\\')escaped=true else if(c=='"')quoted=false }
            else when(c) { '"'->quoted=true; '{','['->{depth++;require(depth<=96){"Estrutura excessivamente profunda."}}; '}',']'->{depth--;require(depth>=0)} }
        }
        require(!quoted && depth==0) { "JSON truncado." }
    }
}
