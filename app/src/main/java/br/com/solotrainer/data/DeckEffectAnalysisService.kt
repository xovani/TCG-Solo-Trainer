package br.com.solotrainer.data

import br.com.solotrainer.domain.Deck
import br.com.solotrainer.domain.effects.DeckEffectAnalyzer
import br.com.solotrainer.domain.effects.DeckEffectReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Offline entry point for saved/imported decks. No sync, mutations, game data or network access. */
class DeckEffectAnalysisService(
    private val decks: LocalTrainerRepository,
    private val catalog: CardCatalogRepository,
    private val knowledge: KnowledgeRepository,
    private val analyzer: DeckEffectAnalyzer = DeckEffectAnalyzer(),
) {
    suspend fun analyze(deckId: String): DeckEffectReport = withContext(Dispatchers.Default) { analyze(
        requireNotNull(decks.decks.first().firstOrNull { it.id == deckId }) { "Deck salvo não encontrado." }) }
    suspend fun analyze(deck: Deck): DeckEffectReport = withContext(Dispatchers.Default) {
        val identities = catalog.identities.first()
        val active = knowledge.current() // Reread approved heads; do not reuse a stale Flow value.
        analyzer.analyze(deck, identities, active)
    }
}
