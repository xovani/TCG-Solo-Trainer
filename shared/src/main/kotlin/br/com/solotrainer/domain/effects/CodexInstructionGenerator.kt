package br.com.solotrainer.domain.effects

/** Consumes public deck coverage only; cannot access a match or hidden information. */
object CodexInstructionGenerator {
    fun generate(report: DeckEffectReport): String = buildString {
        appendLine("# Implementação de efeitos — Solo Trainer")
        appendLine()
        appendLine("Deck: ${report.deckName.replace('\n', ' ')}")
        appendLine("${report.totalCards} cartas; ${report.distinctReferences} referências distintas.")
        appendLine("Análise ${report.coverageVersion}; compilador ${report.compilerVersion}.")
        appendLine()
        appendLine("## Trabalho solicitado")
        appendLine("Consulte AGENTS.md, CONTEXTO_PROJETO.md e o código antes de implementar. Reaproveite handlers Kotlin de DeckEffects, SelectedRulesEngine, CardTextCompiler e os catálogos existentes. Implemente somente os componentes ausentes abaixo; preserve os componentes já suportados. Não invente efeitos sem referência suficiente, nem marque uma carta parcialmente suportada como integralmente compatível.")
        appendLine("A lista exportada é uma conveniência: listas Pokémon TCG Live fornecidas diretamente também devem ser analisadas contra a biblioteca existente.")
        val pending = report.cards.filterNot { it.status.supported }
        if (pending.isEmpty()) appendLine("Nenhuma carta pendente nesta análise. Não há efeitos a implementar.")
        pending.forEach { card ->
            appendLine()
            appendLine("## ${card.copies} × ${card.names.joinToString().replace('\n', ' ')} — ${card.identity.setCode} ${card.identity.number}")
            appendLine("Variante: ${card.identity.variant ?: "não informada"}; provedor: ${card.identity.providerId ?: "não informado"}.")
            card.diagnostics.forEach { appendLine("- ${it.code}: ${it.message}") }
            card.components.filter { it.status == ComponentCoverage.PENDING || it.status == ComponentCoverage.MISSING_REFERENCE }.forEach { component ->
                appendLine("### Componente pendente: ${component.component.name}")
                component.diagnostics.forEach { appendLine("- ${it.code}: ${it.message}${it.missingCapability?.let { c -> " (capacidade ausente: $c)" }.orEmpty()}") }
                component.reference?.let { ref ->
                    appendLine("Referência: ${ref.language}; origem: ${ref.source}; digest: ${component.referenceDigest ?: "indisponível"}.")
                    ref.text.lineSequence().forEach { appendLine("> $it") }
                } ?: appendLine("Texto de referência indisponível. Obtenha uma referência verificável antes de implementar.")
            }
        }
        appendLine()
        appendLine("## Verificação e entrega obrigatórias")
        appendLine("Crie testes de custos, condições, alvos, ordem, limites por turno e escolhas dos componentes implementados. Preserve a autoridade do motor na enumeração e validação de ações legais, conservação das 60 cartas, desfazer e informações ocultas do BOT.")
        appendLine("Execute testes do BOT, persistência, retomada de sessões e regressão dos quatro decks embarcados. Não teste destrutivamente nos dados do usuário. Preserve revisões e snapshots existentes.")
        appendLine("Compile um APK utilizável com todos os decks e efeitos aprovados, preserve assinatura e dados em atualização e guarde o artefato em artifacts/releases. Não limpe dependências, builds ou backups. Atualize PROGRESSO.md e CONTEXTO_PROJETO.md e documente limitações reais.")
    }.also { require(it.toByteArray(Charsets.UTF_8).size <= EffectPackageLimits.MAX_BYTES) { "Instrução excede 2 MiB; nenhum conteúdo foi truncado." } }
}
