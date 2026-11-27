package br.com.solotrainer.domain

data class ImportIssue(val line: Int, val message: String)
data class DeckImportResult(val entries: List<DeckEntry>, val issues: List<ImportIssue>) {
    val total: Int get() = entries.sumOf { it.quantity }
}

object DeckImporter {
    private val entryPattern = Regex("^(\\d+)\\s+(.+?)\\s+([A-Za-z0-9-]+)\\s+([A-Za-z0-9/-]+)$")
    private val headingPattern = Regex(
        "^(?:Pokémon|Pokemon|Treinador|Treinadores|Trainer|Trainers|Energia|Energias|Energy|Energies)\\s*:\\s*\\d*\\s*$",
        RegexOption.IGNORE_CASE,
    )
    private val totalPattern = Regex("^Total(?: Cards| de cartas)?\\s*:\\s*\\d+\\s*$", RegexOption.IGNORE_CASE)

    fun parse(text: String): DeckImportResult {
        val issues = mutableListOf<ImportIssue>()
        val entries = linkedMapOf<CardId, DeckEntry>()
        text.lineSequence().forEachIndexed { index, raw ->
            val line = raw.trim().removePrefix("\uFEFF")
            if (line.isBlank() || line.startsWith("#") || line.startsWith("//") ||
                headingPattern.matches(line) || totalPattern.matches(line)) return@forEachIndexed
            val match = entryPattern.matchEntire(line)
            if (match == null) {
                issues += ImportIssue(index + 1, "Use: quantidade nome coleção número (ex.: 4 Dreepy TWM 128).")
                return@forEachIndexed
            }
            val (quantityText, name, set, number) = match.destructured
            val quantity = quantityText.toIntOrNull()
            if (quantity == null || quantity !in 1..60) {
                issues += ImportIssue(index + 1, "A quantidade precisa estar entre 1 e 60.")
                return@forEachIndexed
            }
            val id = CardId(set.uppercase(java.util.Locale.ROOT), number)
            val previous = entries[id]
            if (previous != null && previous.card.originalName != name) {
                issues += ImportIssue(index + 1, "Identificador repetido com nomes diferentes; confira a carta.")
                return@forEachIndexed
            }
            val combined = (previous?.quantity ?: 0) + quantity
            if (combined > 60) {
                issues += ImportIssue(index + 1, "A soma deste identificador ultrapassa 60.")
            } else {
                entries[id] = DeckEntry(CardCatalog.resolve(CardDefinition(id, name)), combined)
            }
        }
        return DeckImportResult(entries.values.toList(), issues.toList())
    }
}

data class DeckValidation(val errors: List<String>, val pending: List<String>) {
    val readyForValidatedGame: Boolean get() = errors.isEmpty() && pending.isEmpty()
}

object DeckValidator {
    fun validate(deck: Deck, identities: Map<String, CardIdentity> = emptyMap(), lookup: CardLookup = LiveCardLookup): DeckValidation {
        val errors = mutableListOf<String>()
        val pending = mutableListOf<String>()
        if (deck.total != 60) errors += "O deck precisa ter exatamente 60 cartas; total: ${deck.total}."
        if (deck.entries.filter { it.card.aceSpec }.sumOf { it.quantity } > 1) errors += "O deck só pode conter uma carta ACE SPEC no total."
        if (deck.entries.any { !(it.card.validated && lookup.matchesName(it.card)) && !it.card.identityResolved(identities) }) {
            pending += "Há identidades pendentes. Consulte as cartas online ou use o catálogo já baixado; confira conflitos de nome/coleção/número."
        }
        if (deck.entries.any { !RulesCoverage.implemented(it.card) || it.card.copyLimit == null }) {
            pending += "Há efeitos ou exceções de limites ainda não implementados no motor. Identificação online não habilita execução automática."
        }
        // Group by validated name across printings, not just set/number.
        deck.entries.filter { it.card.validated }.groupBy { it.card.identityName.lowercase(java.util.Locale.ROOT) }
            .forEach { (_, entries) ->
                val limit = entries.mapNotNull { it.card.copyLimit }.minOrNull()
                if (limit != null && entries.sumOf { it.quantity } > limit) {
                    errors += "${entries.first().card.originalName}: limite validado de $limit excedido."
                }
            }
        if (deck.entries.any { it.card.validated && !lookup.matchesName(it.card) }) errors += "Nome e identificador divergem do catálogo. Confira a impressão; nomes traduzidos ainda exigem correspondência explícita."
        if (deck.entries.none { it.card.validated && it.card.basic || identities[catalogKey(it.card.id)]?.english?.stage == "Basic" }) pending += "Inclua ao menos um Pokémon Básico com identidade resolvida."
        if (deck.demonstration || deck.entries.any { !it.card.validated }) pending += "Treino automático indisponível enquanto houver efeitos pendentes; o deck pode ser salvo e consultado offline. Formato competitivo não verificado."
        return DeckValidation(errors, pending)
    }
}
