package br.com.solotrainer.presentation

/** Presentation of already-public observations. Never queries hands, rules, cards or persisted state. */
object BotTurnNarrative {
    private val number = Regex("""^\d+[.)]\s+""")
    private val move = Regex("""^(.+) \((BOT|Jogador)\): (Ativo|Banco \d+) (?:→|->|\+) (Ativo|Banco \d+)\.$""")
    private val subject = Regex("""\((BOT|Jogador)(?:, (Ativo|Banco \d+))?\)""")
    private val damage = Regex("""^(.+): \+(\d+) de dano; dano acumulado .+\.$""")
    private val heal = Regex("""^(.+): (\d+) de dano curado; dano acumulado .+\.$""")
    private val generic = setOf("O BOT resolveu uma etapa do efeito da carta.",
        "BOT resolveu uma etapa virtual de compra, busca ou outro efeito.",
        "Compras e Prêmios virtuais pendentes resolvidos sem expor identidades privadas.")

    private fun friendly(value: String):String = subject.replace(value) { match ->
        val (owner, position) = match.destructured
        val role=if (owner == "Jogador") "do Jogador" else ""
        if (position.isBlank()) role else "no $position${if (role.isBlank()) "" else " $role"}"
    }.replace(Regex(" +(?=[.,;:])"), "").replace(Regex(" {2,}"), " ").trim()

    fun format(message: String): String {
        if (message.isBlank()) return ""
        val paragraphs = mutableListOf<MutableList<String>>()
        var current = mutableListOf<String>()
        var summary = false
        fun flush() { if (current.isNotEmpty()) { paragraphs += current; current = mutableListOf() } }
        for (raw in message.lineSequence()) {
            var line = raw.trim()
            if (line.startsWith("Resumo") && line.contains("BOT") && line.endsWith(":")) { summary = true; continue }
            if (line.isBlank()) { flush(); continue }
            if (number.containsMatchIn(line)) { flush(); line = line.replaceFirst(number, "") }
            current += line
        }
        flush()
        val rendered = paragraphs.mapNotNull(::paragraph).toMutableList()
        // A silent bookkeeping step needs no spoken announcement between actual moves.
        if (rendered.isEmpty()) rendered += "O BOT concluiu essa etapa do efeito."
        val merged = mutableListOf<String>()
        val repeatedDamage = Regex("""^(.+) recebeu (\d+) pontos de dano\.$""")
        for (text in rendered) {
            val previous = merged.lastOrNull()?.let(repeatedDamage::matchEntire)
            val next = repeatedDamage.matchEntire(text)
            if (previous != null && next != null && previous.groupValues[1] == next.groupValues[1]) {
                val total = previous.groupValues[2].toLong() + next.groupValues[2].toLong()
                merged[merged.lastIndex] = "${next.groupValues[1]} recebeu $total pontos de dano."
            } else merged += text
        }
        val natural = merged.mapIndexed { index, text ->
            if (index > 0 && text.startsWith("O BOT ")) listOf("Em seguida, ", "Depois, ", "Na sequência, ")[(index - 1) % 3] + text.removePrefix("O BOT ") else text
        }.joinToString("\n\n")
        return (if (summary) "Resumo do BOT:\n\n" else "") + natural
    }

    private fun paragraph(source: List<String>): String? {
        val lines = source.distinct()
        val moves = lines.mapNotNull { line -> move.matchEntire(line) }
        val swap = moves.firstNotNullOfOrNull { outgoing ->
            if (outgoing.groupValues[3] != "Ativo") null else moves.firstOrNull { incoming ->
                incoming.groupValues[2] == outgoing.groupValues[2] && incoming.groupValues[3] == outgoing.groupValues[4] && incoming.groupValues[4] == "Ativo"
            }?.let { outgoing to it }
        }
        val trainerLine = lines.firstOrNull { it.startsWith("Treinador ") }
        val played = trainerLine?.removePrefix("Treinador ")?.substringBefore("; alvo:")?.removeSuffix(".")
            ?: lines.firstNotNullOfOrNull { Regex("""^(?:Jogar|Jogue) (.+)\.$""").matchEntire(it)?.groupValues?.get(1) }
        val hasAttack = lines.any { it.startsWith("Ataque ") }
        val hasAbility = lines.any { it.startsWith("Habilidade de ") }
        val hasEvolution = lines.any { it.startsWith("Evolução de ") }
        val output = mutableListOf<String>()
        var trainerSaid = false
        var swapSaid = false
        for (line in lines) {
            if (line in generic || line.startsWith("Cartas no baralho de ") || line.startsWith("Cartas na mão de ") ||
                Regex("""^(Aprendiz|Intermediário|Competitivo):""").containsMatchIn(line)) continue
            if (line in setOf("Encerrar turno.", "Encerre o turno.", "Terminar turno.")) { output += "O BOT encerrou o turno."; continue }
            if (line.startsWith("Carta revelada na busca: ")) {
                output += "O BOT buscou e revelou ${line.removePrefix("Carta revelada na busca: ")}"; continue
            }
            if (line.startsWith("Alvo da etapa ")) {
                if (moves.isEmpty() && lines.none { damage.matches(it) || heal.matches(it) })
                    output += "O efeito teve como alvo ${friendly(line.substringAfter(": "))}"
                continue
            }
            if (played != null && (line.startsWith("Treinador ") || line == "Jogar $played." || line == "Jogue $played." || line.startsWith("BOT jogou "))) {
                if (!trainerSaid) { output += "O BOT jogou $played."; trainerSaid = true }
                continue
            }
            val androidPlay = Regex("""^BOT jogou (?:Item|Apoiador|Estádio) (.+?)\. .*$""").matchEntire(line)
            if (androidPlay != null) { output += "O BOT jogou ${androidPlay.groupValues[1]}."; continue }
            val movement = move.matchEntire(line)
            if (movement != null) {
                if (swap != null && (movement.value == swap.first.value || movement.value == swap.second.value)) {
                    if (!swapSaid) {
                        val (old, new) = swap
                        val where = if (old.groupValues[2] == "Jogador") "Na mesa do Jogador, " else "O BOT "
                        output += where + "colocou ${new.groupValues[1]} no Ativo e moveu ${old.groupValues[1]} para o ${old.groupValues[4]}."
                        swapSaid = true
                    }
                } else output += "${movement.groupValues[1]}${if (movement.groupValues[2] == "Jogador") " do Jogador" else ""} passou para o ${movement.groupValues[4]}."
                continue
            }
            val damageMatch = damage.matchEntire(line)
            if (damageMatch != null) { output += "${friendly(damageMatch.groupValues[1])} recebeu ${damageMatch.groupValues[2]} pontos de dano."; continue }
            val healMatch = heal.matchEntire(line)
            if (healMatch != null) { output += "${friendly(healMatch.groupValues[1])} recuperou ${healMatch.groupValues[2]} pontos de vida."; continue }
            if (line.startsWith("Descarte de ")) {
                val cards = line.substringAfter(": ").removeSuffix(".").split(Regex(""", (?=\d+ )"""))
                    .filterNot { it == "1 $played" }
                if (cards.isNotEmpty()) output += "${if (line.startsWith("Descarte de BOT:")) "O BOT descartou" else "Foram para o descarte do Jogador"} ${cards.joinToString()} .".replace(" .", ".")
                continue
            }
            if (line.startsWith("Prêmios restantes de ")) {
                val prize = Regex("""^Prêmios restantes de (BOT|Jogador): (\d+) (?:→|->) (\d+);.*$""").matchEntire(line)
                if (prize != null) {
                    val change = prize.groupValues[2].toInt() - prize.groupValues[3].toInt()
                    if (change > 0) output += "${if (prize.groupValues[1] == "BOT") "O BOT pegou" else "O Jogador pegou"} $change ${if (change == 1) "carta" else "cartas"} de Prêmio."
                    else output += "${if (prize.groupValues[1] == "BOT") "O BOT ficou" else "O Jogador ficou"} com ${prize.groupValues[3]} Prêmios restantes."
                    continue
                }
            }
            if (hasAttack && (line.startsWith("Atacar ") || line.startsWith("Use o ataque "))) continue
            if (hasAbility && (line.startsWith("Usar habilidade ") || line.startsWith("Use a habilidade "))) continue
            if (hasEvolution && line.startsWith("Evoluir ")) continue
            if (line.startsWith("Habilidade de ")) { output += "O BOT usou a habilidade de ${friendly(line.removePrefix("Habilidade de "))}"; continue }
            if (line.startsWith("Ataque ") && line.contains(": ") && line.contains(" → ")) {
                val attack = line.removePrefix("Ataque ").substringBefore(": ")
                val (attacker, target) = line.substringAfter(": ").removeSuffix(".").split(" → ", limit = 2)
                output += "${friendly(attacker)} usou $attack contra ${friendly(target)}."; continue
            }
            if (line.startsWith("Nocaute de ")) { output += "${friendly(line.removePrefix("Nocaute de ").substringBefore("; ").removeSuffix("."))} foi nocauteado."; continue }
            if (line.startsWith("ATUALIZE SUA MESA FÍSICA:")) { output += "Na mesa física do Jogador:"; continue }
            if (line.startsWith("BOT examinou uma carta privada.") || line.startsWith("O BOT examinou cartas privadas conforme o efeito")) {
                output += "O BOT examinou as cartas permitidas pelo efeito."; continue
            }
            // Unknown warnings and instructions remain intact: presentation must not erase limitations.
            output += friendly(line)
        }
        return output.distinct().joinToString(" ").takeIf { it.isNotBlank() }
    }
}
