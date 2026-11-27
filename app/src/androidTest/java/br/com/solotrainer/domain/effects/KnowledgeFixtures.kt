package br.com.solotrainer.domain.effects

import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.serialization.json.*

internal object KnowledgeFixtures {
    val trainerId = CardId("NEW", "001")
    val pokemonId = CardId("NEW", "002")
    val energyId = CardId("SVE", "004")
    fun trainer(amount: Int = 2, id: CardId = trainerId): CardIdentity {
        val text = "Take ${if (amount == 2) "two" else "three"} cards from the top of your deck and add them to your hand."
        val rules = buildJsonObject {
            put("id", "new-${id.number}"); put("localId", id.number); put("set", buildJsonObject { put("id", "new") })
            put("name", "Unfamiliar draw ${id.number}"); put("category", "Trainer"); put("rarity", "Common")
            put("regulationMark", "I"); put("trainerType", "Item"); put("effect", text)
        }
        return CardIdentity(id, "new-${id.number}", CardText("Unfamiliar draw ${id.number}", CardCategory.TRAINER, rulesJson = rules.toString()), fetchedAt = 1)
    }
    fun pokemon(extraAttackText: String? = null): CardIdentity {
        val r = buildJsonObject {
            put("id", "new-002"); put("localId", "002"); put("set", buildJsonObject { put("id", "new") })
            put("name", "Basic fixture"); put("category", "Pokemon"); put("rarity", "Common"); put("regulationMark", "I")
            put("stage", "Basic"); put("hp", 120); put("types", JsonArray(listOf(JsonPrimitive("Metal")))); put("retreat", 1)
            put("attacks", buildJsonArray {
                add(buildJsonObject { put("name", "Tackle"); put("cost", JsonArray(listOf(JsonPrimitive("Colorless")))); put("damage", "10") })
                if (extraAttackText != null) add(buildJsonObject {
                    put("name", "Second attack"); put("cost", JsonArray(listOf(JsonPrimitive("Colorless")))); put("damage", "10"); put("effect", extraAttackText)
                })
            })
        }
        return CardIdentity(pokemonId, "new-002", CardText("Basic fixture", CardCategory.POKEMON, "Basic", 120, rulesJson = r.toString()), fetchedAt = 1)
    }
    fun references(amount: Int = 2) = listOf(trainer(amount), pokemon()).associateBy { catalogKey(it.id) }
    fun pkg(amount: Int = 2, version: Int = 1, identity: CardIdentity = trainer(amount), request: String = "request-$version"): SoloEffectPackage {
        val ref = CardEffectReferences.from(identity).first()
        return EffectPackageFixtures.pkg(ExternalEffectProgram(1, if (ref.effect.kind == "ATTACK") "ATTACK" else "PLAY_TRAINER",
            listOf(ExternalEffectInstruction("DRAW", amount))), ref).let { p ->
            p.copy(requestId = request, definitions = p.definitions.map { it.copy(definitionVersion = version) })
        }
    }
    suspend fun preview(repo: KnowledgeRepository, pkg: SoloEffectPackage): KnowledgeImportPreview {
        val key = repo.rememberRequest(pkg.requestId!!, pkg.batchId, pkg.definitions.map { it.reference })
        return repo.preview(EffectPackageCodec.encode(pkg).toByteArray(), key)
    }
    fun approval(plan: KnowledgeImportPreview) = KnowledgeSemanticApproval(plan.packageId, plan.definitionDigests, "Revisão semântica isolada de teste")
    suspend fun install(repo: KnowledgeRepository, pkg: SoloEffectPackage): KnowledgeImportResult {
        val plan = preview(repo, pkg)
        return repo.commit(plan, approval(plan))
    }
    fun rawDeck(): Deck = Deck("new-deck", "Isolated knowledge deck", listOf(
        DeckEntry(CardDefinition(pokemonId, "Basic fixture"), 4), DeckEntry(CardDefinition(trainerId, "Unfamiliar draw 001"), 4),
        DeckEntry(CardCatalog.find(energyId)!!, 52)))
    fun resolved(active: List<ApprovedEffectRevision>, amount: Int = 2): Deck = KnowledgeCardResolver.resolve(rawDeck(), references(amount), active)
    fun session(deck: Deck, id: String): TrainingSession {
        val knowledge = SessionEffectKnowledge.capture(listOf(deck), references())
        val hand = listOf(trainerId) + List(5) { energyId }
        var session = SessionSetup.create(id, deck, deck, Difficulty.INTERMEDIATE, PlayerId.BOT, pokemonId, pokemonId,
            hand, SessionSetup.checklist.indices.toSet(), 1, knowledge = knowledge)
        var cards = deck.entries.flatMap { entry -> List(entry.quantity) { entry.card.id } }
        (hand + pokemonId).forEach { cards = VirtualBot.remove(cards, it) }
        session = session.copy(state = session.state.copy(virtualBot = VirtualBotZones(cards.dropLast(6), cards.takeLast(6), 42)))
        val state = SelectedRulesEngine({ 1 }, { "$id-draw" }).advanceVirtual(session.state)
        return session.copy(state = state).also { VirtualBot.validate(it.state); PlayerId.entries.forEach { p -> CardAccounting.requireComplete(it.state, p) } }
    }
    fun play(session: TrainingSession): TrainingSession {
        val s = session.state
        val index = s.botPrivateHand.indexOf(trainerId)
        val result = SelectedRulesEngine({ 2 }, { "${s.id}-effect" }).apply(s, GameAction.PlayTrainer(trainerId, handIndex = index))
        check(result is ApplyResult.Applied) { result.toString() }
        VirtualBot.validate(result.state)
        PlayerId.entries.forEach { CardAccounting.requireComplete(result.state, it) }
        return SessionSetup.commit(session, result.state, 2)
    }
}
