package br.com.solotrainer.data

import androidx.room.withTransaction
import br.com.solotrainer.domain.effects.*

data class EffectLibraryEntry(val record: EffectRevisionRecord, val definition: ExternalEffectDefinition,
    val origin: String, val active: Boolean, val generation: Long, val changes: List<EffectChangeRecord>)

/** Read-only presentation of immutable history. Activation still revalidates through KnowledgeRepository. */
internal suspend fun KnowledgeRepository.libraryEntries(): List<EffectLibraryEntry> = database.withTransaction {
    val dao = database.knowledgeDao()
    val heads = dao.heads().associateBy { it.effectKey }
    val origins = dao.imports().associate { it.id to it.origin }
    val changes = dao.changes().groupBy { it.effectKey }
    dao.revisions().map { record ->
        val definition = EffectPackageCodec.json.decodeFromString<ExternalEffectDefinition>(record.definition)
        require(KnowledgeRepository.definitionDigest(definition) == record.contentDigest &&
            KnowledgeRepository.revisionId(definition) == record.id) { "Histórico local inconsistente; nenhuma revisão foi ativada." }
        val head = heads[record.effectKey]
        EffectLibraryEntry(record, definition, origins[record.packageId].orEmpty(), head?.revisionId == record.id,
            head?.generation ?: 0, changes[record.effectKey].orEmpty())
    }
}

data class EffectRequestProgress(val requestId: String, val deckName: String, val total: Int, val completed: Int) {
    val label: String get() = when (completed) { 0 -> "Pendente"; total -> "Concluída"; else -> "Parcialmente resolvida" }
}

internal fun requestProgress(batches: List<EffectPromptBatch>, resolved: Set<String>): List<EffectRequestProgress> =
    batches.groupBy { it.requestId }.map { (id, lots) ->
        EffectRequestProgress(id, lots.first().deckName, lots.size, lots.count { it.requestKey in resolved })
    }
