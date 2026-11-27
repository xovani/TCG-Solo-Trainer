package br.com.solotrainer.domain

/** Public physical-board changes caused by the last accepted BOT action.
 *  These are reminders, not extra rule transitions or a replacement for required choices. */
object PhysicalTurnChanges {
    fun summarize(before: PlayerBoard, after: PlayerBoard, name: (CardId) -> String): List<String> {
        val old = (listOfNotNull(before.active) + before.bench).associateBy { it.instanceId }
        val updated = (listOfNotNull(after.active) + after.bench).associateBy { it.instanceId }
        val changes = mutableListOf<String>()
        for ((instance, pokemon) in updated) {
            val prior = old[instance] ?: continue
            val label = name(pokemon.cardId)
            val damage = pokemon.damage - prior.damage
            if (damage > 0) changes += "Coloque " + damage + " de dano em " + label + "."
            if (damage < 0) changes += "Retire " + (-damage) + " de dano de " + label + "."
            val added = pokemon.conditions - prior.conditions
            val removed = prior.conditions - pokemon.conditions
            for (condition in added) changes += "Aplique " + RulesSupport.conditionName(condition) + " em " + label + "."
            for (condition in removed) changes += "Remova " + RulesSupport.conditionName(condition) + " de " + label + "."
            if (pokemon.energies.size != prior.energies.size)
                changes += "Confira as Energias de " + label + " (" + prior.energies.size + " para " + pokemon.energies.size + ")."
            if (pokemon.tool != prior.tool) changes += "Confira a Ferramenta de " + label + "."
        }
        if (before.active?.instanceId != after.active?.instanceId)
            changes += "Confira a troca ou promoção do seu Pokémon Ativo."
        val removed = old.keys - updated.keys
        if (removed.isNotEmpty())
            changes += "Confira a saída de " + removed.size + " Pokémon da sua mesa e seus anexos."
        if (before.prizesRemaining != after.prizesRemaining)
            changes += "Atualize seus Prêmios (" + before.prizesRemaining + " para " + after.prizesRemaining + ")."
        if (before.discard.size != after.discard.size)
            changes += "Confira as cartas movidas para o seu descarte."
        if (before.handCount != after.handCount)
            changes += "Confira a quantidade de cartas na sua mão (" + before.handCount + " para " + after.handCount + ")."
        if (before.knownDeckCount != after.knownDeckCount)
            changes += "Confira a quantidade de cartas no seu baralho."
        return changes.distinct()
    }
}
