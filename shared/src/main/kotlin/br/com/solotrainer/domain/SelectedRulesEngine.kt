package br.com.solotrainer.domain

/** Deterministic subset, backed only by the curated publisher references in CardCatalog. */
class SelectedRulesEngine private constructor(private val clock: () -> Long, private val nextId: () -> String, private val catalog: CardLookup) : RulesEngine {
    constructor(clock: () -> Long, nextId: () -> String) : this(clock, nextId, LiveCardLookup)
    private val effects = DeckEffects(this, nextId, catalog)
    private fun scoped(state: GameState) = catalog === LiveCardLookup && state.effectKnowledge != null
    private fun bound(state: GameState) = SelectedRulesEngine(clock, nextId, state.cardLookup)
    fun searchCandidates(state: GameState): List<CardId> = if (scoped(state)) bound(state).searchCandidates(state) else effects.searchCandidates(state)
    override fun legalActions(state: GameState, actor: PlayerId): List<LegalAction> {
        if (scoped(state)) return bound(state).legalActions(state, actor)
        if (blocked(state) || actor != state.actingPlayer || state.prizesDue > 0) return emptyList()
        if (!state.humanHandCountKnown) return emptyList()
        if (state.effects.isNotEmpty()) return effects.choices(state)
        val board = state.board(actor)
        if (board.active == null) return board.bench.map { p ->
            LegalAction("promote:${p.instanceId}", GameAction.Promote(p.instanceId), "Promova ${catalog.label(p.cardId)} a Ativo.")
        }
        if (state.betweenTurns || state.turn.drawPending || state.pendingEffectDraws > 0) return emptyList()
        if(state.repeatAttackPokemon!=null)return effects.attackActions(state,actor)+LegalAction("end",GameAction.EndTurn,"Encerrar sem o segundo ataque.")
        val actions = mutableListOf<LegalAction>()
        actions += effects.abilities(state, actor)
        actions += effects.four.handAbilityActions(state, actor)
        RulesSupport.inPlay(board).filter { catalog.find(it.cardId)?.effect == "skull-fossil" }.forEach {
            actions += LegalAction("discard-fossil:${it.instanceId}", GameAction.ResolveEffect(it.cardId,it.instanceId,"discard-fossil"),"Descarte o Fóssil e seus anexos, sem nocaute nem Prêmio.")
        }
        if(effects.league.stadiumAllowed(state))actions+=LegalAction("stadium:league",GameAction.UseStadium,"Use a Árvore Grandiosa para evoluir pelo deck.")
        if (effects.four.stadiumAllowed(state)) actions += LegalAction("stadium:four",GameAction.UseStadium,
            "Use a Academia à Noite; escolha a carta da mão que irá para o topo do deck.")
        if (effects.november.stadiumAllowed(state)) actions += LegalAction("stadium:november",GameAction.UseStadium,"Use ${catalog.label(state.stadium!!.cardId)}; respeite custos e limite de uso.")
        if (state.stadium?.let { catalog.find(it.cardId)?.effect } == "rocket-factory" && state.turn.rocketSupporterPlayed &&
            "rocket-factory" !in state.usedAbilities && (board.knownDeckCount ?: 0) > 0)
            actions += LegalAction("stadium:rocket-factory", GameAction.UseStadium, "Use a Fábrica da Equipe Rocket: compre 2 cartas após jogar um Apoiador da Equipe Rocket neste turno. Uma vez por turno.")
        if (actor == PlayerId.BOT) state.botPrivateHand.forEachIndexed { index, id ->
            val card = catalog.find(id) ?: return@forEachIndexed
            if (card.basic && board.bench.size < RulesSupport.benchLimit(state,actor)) actions += LegalAction("basic:$index", GameAction.PlayBasic("$index"), "Baixe ${card.originalName} no Banco.")
            if (card.energyType != null && !state.turn.energyAttached && RulesSupport.canPlayFromHand(state, actor, card)) RulesSupport.inPlay(board).filter { RulesSupport.canAttach(id, it, catalog) }.forEach { p ->
                actions += LegalAction("energy:$index:${p.instanceId}", GameAction.AttachEnergy("$index", p.instanceId), "Ligue ${card.originalName} a ${catalog.label(p.cardId)} (${position(board, p)}).")
            }
            actions += evolutionActions(state, card, id, index)
            actions += trainerActions(state, card, id, index)
        }
        val active = board.active
        val card = catalog.find(active.cardId) ?: return emptyList()
        if (SpecialCondition.ASLEEP !in active.conditions && SpecialCondition.PARALYZED !in active.conditions) {
            if (catalog.find(active.cardId)?.effect != "skull-fossil" && !state.turn.retreated && active.retreatBlockedTurn != state.turn.number && RulesSupport.effectiveEnergyUnits(state,actor,active) >= effects.retreat(state, active)) {
                payments(state,actor,active,effects.retreat(state,active)).forEach { payment -> board.bench.forEach { target ->
                    actions += LegalAction("retreat:${target.instanceId}:${payment.joinToString { it.instanceId }}",
                        GameAction.Retreat(target.instanceId, payment.map { it.instanceId }),
                        "Recue para ${catalog.label(target.cardId)}; descarte ${payment.joinToString { catalog.label(it.cardId) }.ifBlank { "nenhuma Energia" }}.")
                } }
            }
            actions += effects.attackActions(state, actor)
        }
        actions += LegalAction("end", GameAction.EndTurn, "Encerre o turno sem atacar e resolva o Checape Pokémon.")
        return actions
    }

    /** Conditional declarations for the human UI, never inputs to the BOT policy. */
    fun reportedHumanActions(state: GameState): List<LegalAction> {
        if (scoped(state)) return bound(state).reportedHumanActions(state)
        if(state.repeatAttackPokemon!=null)return emptyList()
        if (blocked(state) || !state.humanHandCountKnown || state.effects.isNotEmpty() || state.human.handCount == 0 || state.actingPlayer != PlayerId.HUMAN || state.betweenTurns || state.prizesDue > 0 || state.turn.drawPending || state.pendingEffectDraws > 0 || state.human.active == null) return emptyList()
        val result = mutableListOf<LegalAction>()
        result += effects.four.handAbilityActions(state, PlayerId.HUMAN)
        CardCatalog.cardsFor(state, PlayerId.HUMAN).filter { RulesSupport.remaining(state, PlayerId.HUMAN, it.id) > 0 }.forEach { card ->
            if (card.basic && state.human.bench.size < RulesSupport.benchLimit(state,PlayerId.HUMAN)) result += LegalAction("report-basic:${card.id}", GameAction.ReportPlayBasic(card.id), "Declaro possuir ${card.originalName} na mão e baixá-lo no Banco.")
            if (card.energyType != null && !state.turn.energyAttached && RulesSupport.canPlayFromHand(state, PlayerId.HUMAN, card)) RulesSupport.inPlay(state.human).filter { RulesSupport.canAttach(card.id, it, catalog) }.forEach { p ->
                result += LegalAction("report-energy:${card.id}:${p.instanceId}", GameAction.ReportEnergy(p.instanceId, card.id), "Declaro possuir e ligar ${card.originalName} a ${catalog.label(p.cardId)} (${position(state.human, p)}).")
            }
            result += evolutionActions(state, card, card.id, null)
            result += trainerActions(state, card, card.id, null)
        }
        return result
    }

    override fun apply(state: GameState, action: GameAction): ApplyResult =
        if (scoped(state)) bound(state).applyBound(state, action) else applyBound(state, action)

    private fun applyBound(state: GameState, action: GameAction): ApplyResult = try {
        require(!AutomaticRules.mismatch(state)) { "Os dados automáticos desta partida mudaram ou ainda estão carregando. Reabra após carregar; se a fonte mudou, inicie outra partida com as regras atuais." }
        VirtualBot.validate(state)
        val result = applyInternal(state, action)
        if (result is ApplyResult.Applied && state.virtualBot != null) {
            val next = advanceVirtual(result.state)
            VirtualBot.validate(next)
            ApplyResult.Applied(next, next.events.drop(state.events.size))
        } else result
    } catch (error: IllegalArgumentException) {
        ApplyResult.Rejected(error.message ?: "Transição virtual inválida.")
    }

    /** Only mechanical hidden-zone operations run automatically. Strategic/public moves wait for confirmation. */
    fun advanceVirtual(state: GameState): GameState {
        if (scoped(state)) return bound(state).advanceVirtual(state)
        require(!AutomaticRules.mismatch(state)) { "Conhecimento fixado incompatível; a partida não foi alterada." }
        var s = state
        repeat(256) {
            val z = s.virtualBot ?: return s
            if (s.result != null || s.pendingManualEffect != null) return s
            val step = s.effects.firstOrNull()
            val action = when {
                s.actingPlayer == PlayerId.BOT && s.prizesDue > 0 -> GameAction.TakePrize(z.prizes.firstOrNull())
                step?.player == PlayerId.BOT && step.kind == "draw" -> GameAction.RecordDraw(z.deck.firstOrNull())
                step == null && s.actingPlayer == PlayerId.BOT && (s.turn.drawPending || s.pendingEffectDraws > 0) && !s.betweenTurns && s.bot.active != null -> GameAction.RecordDraw(z.deck.firstOrNull())
                else -> return s
            }
            val result = applyInternal(s, action)
            require(result is ApplyResult.Applied) { "Resolução virtual bloqueada: $result" }
            require(result.state != s)
            s = result.state
        }
        error("Limite de etapas virtuais atingido.")
    }

    private fun applyInternal(state: GameState, action: GameAction): ApplyResult {
        val applied = applyTransition(state, action)
        if (applied !is ApplyResult.Applied) return applied
        val observed = effects.league.afterAction(state,effects.four.afterAction(state,effects.november.afterAction(state, applied.state, action),action),action)
        val normalized = effects.normalize(observed)
        val finalState = if (normalized.effects.isEmpty()) {
            val knocked=knockouts(normalized)
            val adjusted=effects.four.afterAction(normalized,knocked,action)
            if(adjusted.effects.isNotEmpty())effects.normalize(adjusted) else settle(adjusted)
        } else normalized
        val presented = if(action is GameAction.PlayTrainer)
            PublicTrainerHistory.record(PublicItemHistory.record(finalState,state.actingPlayer,requireNotNull(catalog.find(action.cardId)),state.turn.number),state.actingPlayer,requireNotNull(catalog.find(action.cardId)),state.turn.number)
            else finalState
        val priorIds=state.events.map{it.id}.toSet()
        val owner=if(action is GameAction.ReportHumanHandCount || action is GameAction.SetCondition)PlayerId.HUMAN else state.actingPlayer
        val attributed=presented.events.map{if(it.id !in priorIds && it.actor==null)it.copy(actor=owner) else it}
        val byId=attributed.associateBy{it.id}
        val result = applied.copy(state = presented.copy(events=attributed),events=applied.events.map{byId[it.id] ?: it.copy(actor=owner)})
        val details = PublicActionHistory.describe(state, result.state, action, catalog)
        if (details.isBlank()) return result
        val updated = result.events.map { it.copy(description = it.description + "\n" + details) }
        val replacements = updated.associateBy { it.id }
        return result.copy(state = result.state.copy(events = result.state.events.map { replacements[it.id] ?: it }), events = updated)
    }

    private fun applyTransition(state: GameState, action: GameAction): ApplyResult {
        if (blocked(state)) return ApplyResult.PendingValidation("Partida encerrada, efeito pendente ou conjunto de regras não suportado.")
        val actor = state.actingPlayer
        val board = state.board(actor)
        if (action is GameAction.ReportHumanHandCount) {
            if (state.humanHandCountKnown || action.count !in 0..60) return ApplyResult.Rejected("Contagem não solicitada ou inválida.")
            return accepted(state.copy(human = state.human.copy(handCount = action.count), humanHandCountKnown = true), "Contagem pública da mão do jogador reconciliada ao retomar partida antiga: ${action.count}. Identidades não solicitadas.", state.turn.number, InformationOrigin.USER_REPORTED)
        }
        if (!state.humanHandCountKnown) return ApplyResult.PendingValidation("Informe somente a quantidade de cartas na mão do jogador para retomar esta partida antiga.")
        if (state.effects.isNotEmpty()) {
            return try {
                val resolved = when (action) {
                    is GameAction.ResolveEffect -> effects.resolve(state, action)
                    is GameAction.RecordPeek -> effects.peek(state, action)
                    is GameAction.RecordDraw -> effects.draw(state, action)
                    is GameAction.ReportSearch -> effects.reportSearch(state, action)
                    else -> return ApplyResult.Rejected("Conclua a resolução da carta antes de outra ação.")
                }
                val source = state.effects.first()
                val damageContinuation = source.kind in setOf("four-trifrost","four-metal-bonus","four-snipe-bench","nov-copy", "nov-copy-nested") || source.kind == "rocket-erasure" || source.kind == "coin" || source.kind == "dialga-discard" && source.sourceId == "steel-cutter"
                val triggered = if (damageContinuation) effects.attackToolTriggers(state, resolved) else resolved
                val next = if (triggered.effects.isEmpty()) settle(knockouts(triggered)) else triggered
                val virtualDraw = state.virtualBot != null && actor == PlayerId.BOT && action is GameAction.RecordDraw
                accepted(next, if (virtualDraw) "Compra virtual por efeito concluída; identidade permanece na mão privada do BOT." else "Etapa ${state.effects.first().kind} concluída${if ((action as? GameAction.ResolveEffect)?.option == "finish") "; escolhas finalizadas, embaralhe quando indicado" else ""}.", state.turn.number, if (virtualDraw) InformationOrigin.ENGINE_VERIFIED else InformationOrigin.USER_REPORTED)
            } catch (error: IllegalArgumentException) { ApplyResult.Rejected(error.message ?: "Escolha inválida.") }
        }
        if (action is GameAction.SetCondition) {
            if (state.betweenTurns || state.prizesDue > 0 || action.reason.isBlank()) return ApplyResult.Rejected("Informe motivo e conclua as resoluções pendentes antes de corrigir a condição.")
            val target = state.board(action.player).active ?: return ApplyResult.Rejected("O lado selecionado não possui Ativo.")
            if (catalog.find(target.cardId)?.effect == "skull-fossil" && action.condition != null) return ApplyResult.Rejected("O Fóssil não pode receber Condições Especiais.")
            val rotations = setOf(SpecialCondition.ASLEEP, SpecialCondition.CONFUSED, SpecialCondition.PARALYZED)
            val conditions = if (action.condition == null) emptySet() else (if (action.condition in rotations) target.conditions - rotations else target.conditions) + action.condition
            val updated = target.copy(conditions = conditions, paralyzedOnTurn = if (action.condition == SpecialCondition.PARALYZED) state.turn.number else if (SpecialCondition.PARALYZED !in conditions) null else target.paralyzedOnTurn)
            return accepted(state.withBoard(action.player, state.board(action.player).copy(active = updated)),
                "Condição ${action.condition?.let(RulesSupport::conditionName) ?: "nenhuma"} informada em ${side(action.player)}. Motivo: ${action.reason}", state.turn.number, InformationOrigin.USER_REPORTED)
        }
        if (action is GameAction.ResolveCheckup) {
            if (!state.betweenTurns || !state.checkupPending || state.prizesDue > 0 || PlayerId.entries.any { state.board(it).active == null && state.board(it).bench.isNotEmpty() }) return ApplyResult.Rejected("Checape não está disponível agora.")
            if (action.heads.keys != RulesSupport.checkupCoins(state).toSet()) return ApplyResult.Rejected("Informe o resultado de cada moeda exigida pelo Checape.")
            val coins = action.heads.entries.joinToString { (key, heads) ->
                val (player, condition) = key.split(':')
                "${side(PlayerId.valueOf(player))}, ${RulesSupport.conditionName(SpecialCondition.valueOf(condition))}: ${if (heads) "cara" else "coroa"}"
            }
            return accepted(settle(checkup(state, action.heads)), "Checape resolvido com moedas informadas: $coins. Dano de condições aplicado sem Fraqueza ou Resistência.", state.turn.number, InformationOrigin.USER_REPORTED)
        }
        if (action is GameAction.RecordDraw) {
            if (state.betweenTurns || state.prizesDue > 0 || board.active == null || (!state.turn.drawPending && state.pendingEffectDraws <= 0)) return ApplyResult.Rejected("Não há compra pendente agora.")
            if (board.knownDeckCount == 0 && state.turn.drawPending) return accepted(state.copy(result = GameResult(actor.opponent(), "Incapacidade de comprar no início do turno.")), "Falha na compra obrigatória de início do turno.", state.turn.number, InformationOrigin.USER_REPORTED)
            if (!validDisclosure(state, actor, action.cardId)) return ApplyResult.Rejected("Informe somente a carta física do BOT, respeitando as quantidades; a carta do jogador permanece desconhecida.")
            val drawn = if (actor == PlayerId.BOT) VirtualBot.draw(state, action.cardId) else state
            val next = drawn.withBoard(actor, board.copy(knownDeckCount = board.knownDeckCount?.minus(1), handCount = board.handCount + if (actor == PlayerId.HUMAN) 1 else 0)).copy(
                botPrivateHand = if (actor == PlayerId.BOT) state.botPrivateHand + action.cardId!! else state.botPrivateHand,
                turn = state.turn.copy(drawPending = false), pendingEffectDraws = (state.pendingEffectDraws - 1).coerceAtLeast(0))
            return accepted(next, "Compra ${if (state.pendingEffectDraws > 0) "por efeito" else "de início do turno"} ${if (state.virtualBot != null && actor == PlayerId.BOT) "virtual" else "física"} registrada; identidade privada do jogador não solicitada.", state.turn.number, if (state.virtualBot != null && actor == PlayerId.BOT) InformationOrigin.ENGINE_VERIFIED else InformationOrigin.USER_REPORTED)
        }
        if (action is GameAction.TakePrize) {
            if (state.prizesDue <= 0 || !validDisclosure(state, actor, action.revealedCard)) return ApplyResult.Rejected("Prêmio indisponível ou identidade do BOT incompatível; não revele o Prêmio do jogador.")
            val claimed = if (actor == PlayerId.BOT) VirtualBot.prize(state, action.revealedCard) else state
            val next = claimed.withBoard(actor, board.copy(prizesRemaining = board.prizesRemaining - 1, handCount = board.handCount + if (actor == PlayerId.HUMAN) 1 else 0)).copy(
                pendingPrizeClaims = state.pendingPrizeClaims + (actor to (state.prizesDue - 1)),
                prizeClaimsDuringTurn = state.prizeClaimsDuringTurn + (actor to ((state.prizeClaimsDuringTurn[actor] ?: 0) - 1).coerceAtLeast(0)),
                botPrivateHand = if (actor == PlayerId.BOT) state.botPrivateHand + action.revealedCard!! else state.botPrivateHand)
            return accepted(settle(next), "Prêmio ${if (state.virtualBot != null && actor == PlayerId.BOT) "virtual" else "físico"} registrado por ${actor.name}; identidade privada preservada.", state.turn.number, if (state.virtualBot != null && actor == PlayerId.BOT) InformationOrigin.ENGINE_VERIFIED else InformationOrigin.USER_REPORTED)
        }
        val base = if (action is GameAction.Attack) action.copy(confusionHeads = null) else action
        val reported = actor == PlayerId.HUMAN && reportedHumanActions(state).any { it.action == base }
        if (!reported && legalActions(state, actor).none { it.action == base }) return ApplyResult.Rejected("Ação não permitida no estado atual ou efeito não implementado.")
        val origin = if (reported) InformationOrigin.USER_REPORTED else InformationOrigin.ENGINE_VERIFIED
        var next = state
        val description: String
        when (action) {
            GameAction.EndTurn -> {
                next = settle(state.copy(betweenTurns = true, checkupPending = true))
                description = "Turno encerrado; condições e Checape processados ou aguardando moedas informadas."
            }
            is GameAction.Promote -> {
                val target = board.bench.first { it.instanceId == action.pokemonId }
                next = settle(state.withBoard(actor, board.copy(active = target, bench = board.bench - target)))
                description = "${catalog.label(target.cardId)} promovido a Ativo."
            }
            is GameAction.PlayBasic, is GameAction.ReportPlayBasic -> {
                val index = (action as? GameAction.PlayBasic)?.handInstanceId?.toInt()
                val id = (action as? GameAction.ReportPlayBasic)?.revealedCard ?: state.botPrivateHand[index!!]
                val paid = consume(state, id, index)
                next = paid.withBoard(actor, paid.board(actor).copy(bench = board.bench + PokemonInPlay(nextId(), id, state.turn.number)))
                next = effects.playedBasic(next, id)
                description = "${catalog.label(id)} baixado no Banco${if (reported) "; posse na mão declarada pelo jogador" else ""}."
            }
            is GameAction.AttachEnergy, is GameAction.ReportEnergy -> {
                val index = (action as? GameAction.AttachEnergy)?.handInstanceId?.toInt()
                val id = (action as? GameAction.ReportEnergy)?.cardId ?: state.botPrivateHand[index!!]
                val target = (action as? GameAction.ReportEnergy)?.pokemonId ?: (action as GameAction.AttachEnergy).pokemonId
                val energy = AttachedEnergy(nextId(), id)
                val paid = consume(state, id, index)
                next = paid.withBoard(actor, mapPokemon(paid.board(actor)) { if (it.instanceId == target) it.copy(energies = it.energies + energy) else it }).copy(turn = state.turn.copy(energyAttached = true))
                next = effects.attachedFromHand(next, id, target)
                description = "${catalog.label(id)} ligado manualmente; limite do turno utilizado."
            }
            is GameAction.Evolve -> {
                val target = RulesSupport.inPlay(board).first { it.instanceId == action.pokemonId }
                next = effects.evolvedFromHand(effects.evolve(consume(state, action.cardId, action.handIndex), actor, target.instanceId, action.cardId), action.cardId)
                description = "${catalog.label(target.cardId)} evoluiu para ${catalog.label(action.cardId)}; dano e Energias preservados, condições removidas."
            }
            is GameAction.PlayTrainer -> {
                val card = catalog.find(action.cardId)!!
                if (card.effect != null) {
                    next = effects.useTrainer(state, action)
                    description = "${card.originalName} usado; resolva os custos, alvos, compras e embaralhamentos indicados."
                } else {
                next = consume(state, action.cardId, action.handIndex)
                next = next.withBoard(actor, next.board(actor).copy(discard = next.board(actor).discard + action.cardId))
                when (card.trainerEffect) {
                    TrainerEffect.HEAL_30 -> next = next.withBoard(actor, mapPokemon(next.board(actor)) { if (it.instanceId == action.targetId) it.copy(damage = (it.damage - 30).coerceAtLeast(0)) else it })
                    TrainerEffect.SWITCH -> next = switch(next, actor, action.targetId!!)
                    TrainerEffect.DRAW_3 -> next = next.copy(turn = next.turn.copy(supporterPlayed = true), pendingEffectDraws = minOf(3, board.knownDeckCount!!))
                    null -> return ApplyResult.PendingValidation("Treinador sem efeito implementado.")
                }
                description = "${card.originalName} usado e descartado${if (card.trainerEffect == TrainerEffect.DRAW_3) if (state.virtualBot != null && actor == PlayerId.BOT) "; ${next.pendingEffectDraws} compras virtuais" else "; registre ${next.pendingEffectDraws} compras físicas, uma por vez" else ""}."
                }
            }
            is GameAction.Retreat -> {
                val old = board.active!!
                val payment = old.energies.filter { it.instanceId in action.energyIds }
                next = state.withBoard(actor, board.copy(active = old.copy(energies = old.energies - payment.toSet()), discard = board.discard + payment.map { it.cardId }))
                next = effects.switch(next, actor, action.pokemonId).copy(turn = state.turn.copy(retreated = true))
                description = "Recuo pago com ${payment.joinToString { catalog.label(it.cardId) }}; condições do antigo Ativo removidas."
            }
            is GameAction.Attack -> {
                val attacker = board.active!!
                val attack = effects.attacks(state, attacker).first { it.id == action.attackId }
                if (SpecialCondition.CONFUSED in attacker.conditions && action.confusionHeads == null) return ApplyResult.PendingValidation("Informe a moeda de Confusão antes de confirmar o ataque.")
                next = effects.attack(state, action)
                if (attack.effect != "powerful-hand") next = effects.attackToolTriggers(state, next)
                description = if (SpecialCondition.CONFUSED in attacker.conditions && action.confusionHeads == false) "Confusão: coroa informada; ataque não ocorreu e atacante recebeu 3 contadores de dano." else "${attack.name} executado; dano e efeitos específicos aplicados ou aguardando escolhas físicas."
            }
            is GameAction.UseAbility -> {
                next = if (action.pokemonId.startsWith("four-excited:"))
                    effects.four.useExcitedDive(state, action)
                else effects.useAbility(state, action)
                description = if (action.pokemonId.startsWith("four-excited:"))
                    "Talonflame ex: Mergulho Animado ativado diretamente da mão e colocado no Banco."
                else "Habilidade ativada; conclua custos e escolhas físicas antes de prosseguir."
            }
            is GameAction.ResolveEffect -> {
                require(action.option == "discard-fossil")
                next = effects.november.discardFossil(state,action.targetId!!)
                description = "Fóssil descartado por escolha, sem nocaute ou Prêmio."
            }
            GameAction.UseStadium -> {
                if(effects.league.stadiumAllowed(state)){next=effects.normalize(effects.league.stadiumSteps(state));description="Árvore Grandiosa: resolva a evolução pelo deck."}
                else if (effects.four.stadiumAllowed(state)) {
                    next = effects.normalize(effects.four.stadiumSteps(state))
                    description = "Academia à Noite ativada: escolha uma carta da mão para o topo do deck."
                } else if (effects.november.stadiumAllowed(state)) {
                    next = effects.november.stadiumSteps(state)
                    description = "${catalog.label(state.stadium!!.cardId)} ativado; resolva os custos e escolhas."
                } else {
                next = effects.normalize(state.copy(usedAbilities = state.usedAbilities + "rocket-factory", effects = listOf(EffectStep("draw", actor, 2))))
                description = "Fábrica da Equipe Rocket ativada: compre até 2 cartas; uso deste turno registrado."
                }
            }
            else -> return ApplyResult.PendingValidation("Efeito não implementado.")
        }
        if (next.effects.isEmpty()) next = settle(knockouts(next))
        val ko = PlayerId.entries.filter { state.board(it).active != null && next.board(it).active == null }
        return accepted(next, description + if (ko.isEmpty()) "" else " Nocaute(s): ${ko.joinToString { side(it) }}. Prêmios exigem registro físico antes de prosseguir.", state.turn.number, origin)
    }

    private fun evolutionActions(state: GameState, card: CardDefinition, id: CardId, index: Int?): List<LegalAction> =
        RulesSupport.inPlay(state.board(state.turn.actor)).filter { RulesSupport.canEvolve(state, it, card) }.map { p ->
            LegalAction("evolve:$index:$id:${p.instanceId}", GameAction.Evolve(p.instanceId, id, index), "${if (index == null) "Declaro possuir e evoluir" else "Evolua"} ${catalog.label(p.cardId)} para ${card.originalName} (${position(state.board(state.turn.actor), p)}).")
        }
    private fun trainerActions(state: GameState, card: CardDefinition, id: CardId, index: Int?): List<LegalAction> {
        if (!RulesSupport.canPlayFromHand(state, state.turn.actor, card)) return emptyList()
        if (card.effect != null) return effects.trainers(state, card, id, index)
        if (card.trainerEffect == null || (card.supporter && (state.turn.number == 1 || state.turn.supporterPlayed))) return emptyList()
        val board = state.board(state.turn.actor)
        val targets: List<String?> = when (card.trainerEffect) {
            TrainerEffect.HEAL_30 -> RulesSupport.inPlay(board).filter { it.damage > 0 }.map { it.instanceId }
            TrainerEffect.SWITCH -> board.bench.map { it.instanceId }
            TrainerEffect.DRAW_3 -> if ((board.knownDeckCount ?: 0) > 0) listOf(null) else emptyList()
        }
        return targets.map { target -> LegalAction("trainer:$index:$id:$target", GameAction.PlayTrainer(id, target, index),
            "${if (index == null) "Declaro possuir e jogar" else "Jogue"} ${card.originalName}${target?.let { " em ${catalog.label(RulesSupport.inPlay(board).first { p -> p.instanceId == it }.cardId)} (${position(board, RulesSupport.inPlay(board).first { p -> p.instanceId == it })})" }.orEmpty()}.") }
    }
    private fun blocked(state: GameState) = !state.realRules || state.result != null || state.pendingManualEffect != null || AutomaticRules.mismatch(state)
    private fun side(player: PlayerId) = if (player == PlayerId.HUMAN) "Jogador" else "BOT"
    private fun position(board: PlayerBoard, pokemon: PokemonInPlay) = if (board.active?.instanceId == pokemon.instanceId) "Ativo" else "Banco ${board.bench.indexOfFirst { it.instanceId == pokemon.instanceId } + 1}"
    private fun validDisclosure(state: GameState, actor: PlayerId, card: CardId?): Boolean = if (actor == PlayerId.HUMAN) card == null else
        card != null && catalog.find(card) != null && RulesSupport.remaining(state, actor, card) > 0
    private fun consume(state: GameState, id: CardId, index: Int?): GameState = if (state.turn.actor == PlayerId.BOT) {
        require(index != null && state.botPrivateHand.getOrNull(index) == id)
        state.copy(botPrivateHand = state.botPrivateHand.filterIndexed { i, _ -> i != index })
    } else { require(state.human.handCount > 0); state.copy(human = state.human.copy(handCount = state.human.handCount - 1)) }
    private fun mapPokemon(board: PlayerBoard, transform: (PokemonInPlay) -> PokemonInPlay): PlayerBoard = board.copy(active = board.active?.let(transform), bench = board.bench.map(transform))
    private fun switch(state: GameState, actor: PlayerId, target: String): GameState {
        val board = state.board(actor)
        val replacement = board.bench.first { it.instanceId == target }
        val old = board.active!!.copy(conditions = emptySet(), paralyzedOnTurn = null, blockedAttack = null, blockedAttackTurn = null,
            retreatBlockedTurn = null, basicProtectionTurn = null)
        return state.withBoard(actor, board.swapActiveWithBench(replacement.instanceId, old))
    }
    private fun payments(state:GameState,owner:PlayerId,pokemon:PokemonInPlay,cost:Int):List<List<AttachedEnergy>> {
        val energies=pokemon.energies
        if (cost == 0) return listOf(emptyList())
        val groups = energies.groupBy { it.cardId }
        var combinations = listOf(emptyList<AttachedEnergy>())
        groups.values.forEach { group -> combinations = combinations.flatMap { chosen -> (0..minOf(group.size, cost - chosen.size)).map { chosen + group.take(it) } } }
        return combinations.filter { payment -> RulesSupport.effectiveEnergyUnits(state,owner,pokemon,payment) >= cost &&
            payment.all { removed -> RulesSupport.effectiveEnergyUnits(state,owner,pokemon,payment-removed) < cost } }
    }
    fun knockouts(state: GameState, duringTurn: Boolean = true): GameState {
        var next = state
        PlayerId.entries.forEach { player ->
            val board = next.board(player)
            val defeated = RulesSupport.inPlay(board).filter { it.damage >= effects.hp(next, it) }
            if (defeated.isNotEmpty()) {
                val hasLegacy = duringTurn && state.turn.actor == player.opponent() && player !in next.legacyPrizeUsed &&
                    defeated.any { fallen -> fallen.energies.any { catalog.find(it.cardId)?.effect == "legacy-energy" } }
                val value = (defeated.sumOf { catalog.find(it.cardId)!!.prizeValue!! } - if(hasLegacy)1 else 0).coerceAtLeast(0)
                val claim = minOf(next.board(player.opponent()).prizesRemaining, (next.pendingPrizeClaims[player.opponent()] ?: 0) + value)
                next = next.withBoard(player, board.copy(active = board.active?.takeUnless { it in defeated }, bench = board.bench - defeated.toSet(),
                    discard = board.discard + defeated.flatMap { it.evolutionStack + it.cardId + it.energies.map { e -> e.cardId } + listOfNotNull(it.tool) }))
                    .copy(pendingPrizeClaims = next.pendingPrizeClaims + (player.opponent() to claim),
                        legacyPrizeUsed = if(hasLegacy)next.legacyPrizeUsed+player else next.legacyPrizeUsed,
                        prizeClaimsDuringTurn = if (duringTurn) next.prizeClaimsDuringTurn + (player.opponent() to ((next.prizeClaimsDuringTurn[player.opponent()] ?: 0) + claim - (next.pendingPrizeClaims[player.opponent()] ?: 0))) else next.prizeClaimsDuringTurn,
                        lastRocketKnockoutTurn = if (duringTurn && defeated.any { RulesSupport.rocket(it.cardId, catalog) }) next.lastRocketKnockoutTurn + (player to state.turn.number) else next.lastRocketKnockoutTurn,
                        lastKnockoutTurn = if (duringTurn) next.lastKnockoutTurn + (player to state.turn.number) else next.lastKnockoutTurn)
            }
        }
        return next
    }
    fun settle(state: GameState): GameState {
        if (state.effects.isNotEmpty()) return state
        if (state.pendingPrizeClaims.values.any { it > 0 }) return state
        fun wins(player: PlayerId): Int = (if (state.board(player).prizesRemaining == 0) 1 else 0) +
            (if (RulesSupport.inPlay(state.board(player.opponent())).isEmpty()) 1 else 0)
        val human = wins(PlayerId.HUMAN); val bot = wins(PlayerId.BOT)
        if (human > 0 || bot > 0) return state.copy(result = GameResult(
            if (human == bot) null else if (human > bot) PlayerId.HUMAN else PlayerId.BOT,
            if (human == bot) "Vitórias simultâneas: jogo de desempate necessário, preparação assistida fora desta partida." else "Vitória por Prêmios ou ausência de Pokémon, após resolver os nocautes."))
        if (PlayerId.entries.any { state.board(it).active == null }) return state
        if (state.betweenTurns) {
            val cleaned = effects.endTools(state)
            if (cleaned != state) return settle(cleaned)
            if (state.checkupPending) {
                if (RulesSupport.checkupCoins(state).isNotEmpty()) return state
                return settle(checkup(state, emptyMap()))
            }
            return state.copy(turn = TurnState(state.turn.number + 1, state.turn.actor.opponent(), state.turn.startingPlayer), betweenTurns = false, usedAbilities = emptySet(), powerBonus = 0)
        }
        return state
    }
    private fun checkup(state: GameState, heads: Map<String, Boolean>): GameState {
        var next = state
        PlayerId.entries.forEach { player ->
            val board = next.board(player)
            val active = board.active ?: return@forEach
            var conditions = active.conditions
            val damage = (if (SpecialCondition.POISONED in conditions) 10 else 0) + (if (SpecialCondition.BURNED in conditions) 20 else 0)
            if (heads["${player.name}:BURNED"] == true) conditions = conditions - SpecialCondition.BURNED
            if (heads["${player.name}:ASLEEP"] == true) conditions = conditions - SpecialCondition.ASLEEP
            if (player == state.turn.actor && SpecialCondition.PARALYZED in conditions && (active.paralyzedOnTurn ?: 0) < state.turn.number) conditions = conditions - SpecialCondition.PARALYZED
            next = next.withBoard(player, board.copy(active = active.copy(damage = active.damage + damage, conditions = conditions)))
        }
        return knockouts(next.copy(checkupPending = false), duringTurn = false)
    }
    private fun accepted(state: GameState, description: String, turn: Int, origin: InformationOrigin = InformationOrigin.ENGINE_VERIFIED): ApplyResult.Applied {
        val event = GameEvent(nextId(), turn, clock(), origin, description)
        return ApplyResult.Applied(state.copy(events = state.events + event), listOf(event))
    }
}
