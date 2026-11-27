package br.com.solotrainer.presentation

import br.com.solotrainer.domain.*
import org.junit.Assert.*
import org.junit.Test

class BotTurnNarrativeTest {
    private val example = """Resumo do BOT:
1. O BOT resolveu uma etapa do efeito da carta.
Carta revelada na busca: Giovanni da Equipe Rocket.
Cartas no baralho de BOT: 20 → 19.
Cartas na mão de BOT: 2 → 3; identidades ocultas.

2. Jogar Giovanni da Equipe Rocket.
Treinador Giovanni da Equipe Rocket.
Descarte de BOT: 1 Giovanni da Equipe Rocket.
Cartas na mão de BOT: 3 → 2; identidades ocultas.

3. O BOT resolveu uma etapa do efeito da carta.
Alvo da etapa rocket-giovanni: Spidops da Equipe Rocket (BOT, Banco 2).
Mewtwo ex da Equipe Rocket (BOT): Ativo → Banco 2.
Spidops da Equipe Rocket (BOT): Banco 2 → Ativo."""

    @Test fun userExampleBecomesPublicNarrativeWithoutBookkeeping() {
        val output = BotTurnNarrative.format(example)
        assertEquals("""Resumo do BOT:

O BOT buscou e revelou Giovanni da Equipe Rocket.

Em seguida, jogou Giovanni da Equipe Rocket.

Depois, colocou Spidops da Equipe Rocket no Ativo e moveu Mewtwo ex da Equipe Rocket para o Banco 2.""", output)
        for (technical in listOf("Cartas no baralho", "Cartas na mão", "identidades ocultas", "rocket-giovanni", "resolveu uma etapa", "Descarte de", "1.")) assertFalse(technical,output.contains(technical))
        assertFalse(output.contains("recuou",ignoreCase=true)) // Giovanni switches; it does not pay a retreat.
    }
    @Test fun naturalPresentationIsIdempotentForSavedSummariesAndReplay() {
        val output = BotTurnNarrative.format(example)
        assertEquals(output,BotTurnNarrative.format(output))
    }
    @Test fun attackDamageHealingKnockoutAndPrizesRemain() {
        val input = """Atacar Mergulho Fantasma.
Ataque Mergulho Fantasma: Dragapult ex (BOT, Ativo) → Mewtwo ex (Jogador, Ativo).
Mewtwo ex (Jogador, Ativo): +200 de dano; dano acumulado 0 → 200.
Dragapult ex (BOT, Ativo): 20 de dano curado; dano acumulado 30 → 10.
Nocaute de Zubat (Jogador, Banco 1); enviado ao descarte com a pilha e anexos.
Prêmios restantes de BOT: 6 → 4; identidades preservadas."""
        val output = BotTurnNarrative.format(input)
        for (fact in listOf("Mergulho Fantasma","200 pontos de dano","20 pontos de vida","Zubat","foi nocauteado","2 cartas de Prêmio","do Jogador")) assertTrue(fact,output.contains(fact))
        assertFalse(output.contains("dano acumulado"))
    }
    @Test fun discardCostsRemainButPlayedTrainerIsNotReadTwice() {
        val output = BotTurnNarrative.format("""Jogar Ultra Bola.
Treinador Ultra Bola.
Descarte de BOT: 1 Ultra Bola, 2 Energia Psíquica.""")
        assertEquals("O BOT jogou Ultra Bola. O BOT descartou 2 Energia Psíquica.",output)
    }
    @Test fun repeatedCardsInDifferentMovesAreNotDeduplicated() {
        val output=BotTurnNarrative.format("Resumo do BOT:\n1. Jogar Ultra Bola.\nTreinador Ultra Bola.\n\n2. Jogar Ultra Bola.\nTreinador Ultra Bola.")
        assertEquals(2,Regex("jogou Ultra Bola").findAll(output).count())
    }
    @Test fun pendingInteractionProtectionAndUnknownLimitationsAreNeverDiscarded() {
        val input="""Pendente: distribuir 6 marcadores no Banco adversário.
Proteção em vigor: o marcador não foi aplicado a Zubat (Jogador, Banco 1).
Efeito ainda não implementado: aguarde resolução assistida.
ATUALIZE SUA MESA FÍSICA:
Coloque 20 de dano em Dreepy.
Interação necessária: confira a mesa antes de continuar."""
        val output=BotTurnNarrative.format(input)
        for (fact in listOf("Pendente: distribuir 6", "não foi aplicado", "ainda não implementado", "Coloque 20", "Interação necessária")) assertTrue(fact,output.contains(fact))
    }
    @Test fun hiddenIdentitiesCannotAffectNarrativeOfPrivateDraws() {
        fun describe(secret:CardId):String {
            val before=GameState("privacy",PlayerBoard(),PlayerBoard(),emptyList(),TurnState(3,PlayerId.BOT))
            val after=before.copy(botPrivateHand=listOf(secret))
            return BotTurnNarrative.format(PublicActionHistory.describe(before,after,GameAction.RecordDraw(secret),before.cardLookup))
        }
        assertEquals(describe(CardId("DRI","174")),describe(CardId("MEG","77")))
        assertFalse(describe(CardId("DRI","174")).contains("Giovanni"))
    }
    @Test fun unknownEffectTargetIsNamedWithoutExposingInternalHandler() {
        val output=BotTurnNarrative.format("O BOT resolveu uma etapa do efeito da carta.\nAlvo da etapa internal-handler: Dreepy (Jogador, Banco 1).")
        assertTrue(output.contains("Dreepy no Banco 1 do Jogador"));assertFalse(output.contains("internal-handler"))
    }
    @Test fun damageCountersOnSameTargetAreCombinedAcrossConsecutiveSteps() {
        val input=(1..6).joinToString("\n\n") { "$it. O BOT resolveu uma etapa do efeito da carta.\nDreepy (Jogador, Banco 1): +10 de dano; dano acumulado 0 → 10." }
        assertEquals("Dreepy no Banco 1 do Jogador recebeu 60 pontos de dano.",BotTurnNarrative.format(input))
    }
    @Test fun swappingDoesNotSuppressUnrelatedMovesOrOtherOwners() {
        val input="""A (BOT): Ativo → Banco 2.
B (BOT): Banco 2 → Ativo.
C (Jogador): Banco 1 → Ativo."""
        val output=BotTurnNarrative.format(input)
        assertTrue(output.contains("colocou B no Ativo"));assertTrue(output.contains("C do Jogador passou para o Ativo"))
    }
    @Test fun emptyTextDoesNotSpeakAndBookkeepingOnlyGetsSingleFallback() {
        assertEquals("",BotTurnNarrative.format("  "))
        assertEquals("O BOT concluiu essa etapa do efeito.",BotTurnNarrative.format("Cartas no baralho de BOT: 2 → 1."))
    }
    @Test fun unresolvedTurnAndSafetyStopsRemainExplicit() {
        val output=BotTurnNarrative.format("Resumo do BOT:\n1. Encerrar turno.\n\nCondução pausada no limite de segurança; confira a mesa antes de retomar.")
        assertTrue(output.contains("encerrou o turno"));assertTrue(output.contains("limite de segurança"));assertFalse(output.contains("Sua vez"))
    }
    @Test fun androidTrainerPrefixDropsPhysicalCardDescriptionFromVoice() {
        assertEquals("O BOT jogou Ultra Bola.",BotTurnNarrative.format("BOT jogou Item Ultra Bola. Descarte 2 cartas da sua mão. Procure um Pokémon."))
    }

    @Test fun botOwnershipIsImplicitButPlayerInteractionAlwaysNamesThePlayer() {
        val input="""Ataque Mergulho Fantasma: Dragapult ex (BOT, Ativo) → Mewtwo ex (Jogador, Ativo).
Mewtwo ex (Jogador, Ativo): +200 de dano; dano acumulado 0 → 200.
Spidops (BOT, Banco 2): 20 de dano curado; dano acumulado 30 → 10.
Habilidade de Crobat ex (BOT, Banco 1)."""
        val output=BotTurnNarrative.format(input)
        assertFalse(output,output.contains("do BOT"))
        assertTrue(output,output.contains("Mewtwo ex no Ativo do Jogador"))
        assertTrue(output,output.contains("Spidops no Banco 2 recuperou"))
        assertTrue(output,output.contains("Crobat ex no Banco 1"))
    }
    @Test fun switchesAndUnpositionedSubjectsKeepOwnershipClear() {
        val input="""A (Jogador): Ativo → Banco 2.
B (Jogador): Banco 2 → Ativo.
C (BOT): Banco 1 → Ativo.
D (BOT) entrou em jogo.
E (Jogador) entrou em jogo."""
        val output=BotTurnNarrative.format(input)
        assertTrue(output.contains("Na mesa do Jogador, colocou B"))
        assertTrue(output.contains("C passou para o Ativo"))
        assertTrue(output.contains("D entrou em jogo."))
        assertTrue(output.contains("E do Jogador entrou em jogo."))
        assertFalse(output.contains("do BOT"))
    }
    @Test(timeout=5000) fun longUnknownTextIsPreservedWithoutQuadraticRoleMatching() {
        val text="x".repeat(120000)
        assertEquals(text,BotTurnNarrative.format(text))
    }
}
