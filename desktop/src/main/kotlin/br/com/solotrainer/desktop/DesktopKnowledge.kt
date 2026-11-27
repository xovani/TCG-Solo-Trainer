package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import br.com.solotrainer.domain.effects.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.UUID

internal data class DesktopKnowledgeReview(val value:SoloKnowledgePackage,val diagnostics:List<String>,val conflicts:List<String>,val duplicates:Int) {
    val canApprove get()=diagnostics.isEmpty() && conflicts.isEmpty() && duplicates<value.definitions.size
}
internal data class KnowledgeChange(val id:String,val effectKey:String,val beforeId:String?,val afterId:String?,val createdAt:Long)

/** Uses the same strict portable contract/validator as Android. Native effects always retain priority. */
internal class DesktopKnowledge(private val store:DesktopStore,private val identities:Map<String,CardIdentity>) {
    private val json=Json
    private fun evidence()=identities.values.flatMap { runCatching{CardEffectReferences.from(it)}.getOrDefault(emptyList()) }
    fun preview(bytes:ByteArray):DesktopKnowledgeReview {
        val value=KnowledgePackageCodec.decode(bytes)
        val pkg=KnowledgePackageCodec.asEffectPackage(value,"desktop-transfer")
        val result=EffectPackageValidator.validate(EffectPackageCodec.encode(pkg).toByteArray(),EffectValidationEvidence(evidence(),"desktop-transfer"))
        val diagnostics=result.diagnostics.filter{it.blocking}.map{it.message}
        val existing=rows().associateBy{it.revisionId};val heads=heads()
        val conflicts=value.definitions.mapNotNull{row->
            val saved=existing[row.revisionId]
            when {
                saved!=null && saved.definitionDigest!=row.definitionDigest->"Conteúdo divergente na revisão ${row.revisionId}."
                heads.containsKey(row.effectKey) && heads[row.effectKey]==null->"Efeito desativado localmente; a importação não pode reativá-lo."
                heads[row.effectKey]!=null && heads[row.effectKey]!=row.revisionId->"Outra revisão ativa para ${row.effectKey}. Desative/reverta explicitamente antes de atualizar."
                else->null
            }
        }
        return DesktopKnowledgeReview(value,diagnostics,conflicts,value.definitions.count{existing[it.revisionId]?.definitionDigest==it.definitionDigest})
    }
    fun approve(review:DesktopKnowledgeReview) {
        val fresh=preview(KnowledgePackageCodec.encode(review.value))
        require(fresh.canApprove && fresh.value==review.value){"A biblioteca mudou ou o pacote não é compatível; confira novamente."}
        store.transaction {store.read { db->
            val heads=heads()
            review.value.definitions.forEach{row->
                val exists=db.prepareStatement("SELECT 1 FROM knowledge_revisions WHERE id=?").use{it.setString(1,row.revisionId);it.executeQuery().use{r->r.next()}}
                if(!exists){db.prepareStatement("INSERT INTO knowledge_revisions VALUES(?,?,?,?)").use{it.setString(1,row.revisionId);it.setString(2,row.effectKey);it.setString(3,json.encodeToString(row));it.setString(4,row.definitionDigest);it.executeUpdate()};setHead(row.effectKey,heads[row.effectKey],row.revisionId)}
            }
        }}
    }
    private fun setHead(key:String,before:String?,after:String?)=store.read{db->
        db.prepareStatement("INSERT INTO knowledge_heads VALUES(?,?) ON CONFLICT(effectKey) DO UPDATE SET revisionId=excluded.revisionId").use{it.setString(1,key);it.setString(2,after);it.executeUpdate()}
        db.prepareStatement("INSERT INTO knowledge_history VALUES(?,?,?,?,?)").use{it.setString(1,UUID.randomUUID().toString());it.setString(2,key);it.setString(3,before);it.setString(4,after);it.setLong(5,System.currentTimeMillis());it.executeUpdate()};Unit
    }
    fun disable(key:String)=store.transaction{val old=heads()[key];require(old!=null);setHead(key,old,null)}
    fun revert(change:KnowledgeChange)=store.transaction{require(history().firstOrNull{it.effectKey==change.effectKey}==change){"Reverta primeiro a alteração mais recente deste efeito."};require(heads()[change.effectKey]==change.afterId);setHead(change.effectKey,change.afterId,change.beforeId)}
    fun history():List<KnowledgeChange> = store.read{db->db.createStatement().use{it.executeQuery("SELECT * FROM knowledge_history ORDER BY createdAt DESC,rowid DESC").use{r->buildList{while(r.next())add(KnowledgeChange(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getLong(5)))}}}}
    fun heads():Map<String,String?> = store.read{db->db.createStatement().use{it.executeQuery("SELECT effectKey,revisionId FROM knowledge_heads").use{r->buildMap{while(r.next())put(r.getString(1),r.getString(2))}}}}
    fun rows():List<PortableEffect> = store.read{db->db.createStatement().use{it.executeQuery("SELECT payload,digest FROM knowledge_revisions ORDER BY id").use{r->buildList{while(r.next()){val row=json.decodeFromString<PortableEffect>(r.getString(1));require(KnowledgePackageCodec.definitionDigest(row.definition)==r.getString(2));add(row)}}}}}
    fun current():List<ApprovedEffectRevision> {
        val active=heads().values.filterNotNull().toSet()
        return rows().filter{it.revisionId in active}.map{row->
            val value=KnowledgePackageCodec.create(listOf(row),Instant.now().toString())
            val validation=EffectPackageValidator.validate(EffectPackageCodec.encode(KnowledgePackageCodec.asEffectPackage(value,"desktop-load")).toByteArray(),EffectValidationEvidence(evidence(),"desktop-load"))
            require(validation.technicallyCompatible){"Referência local do conhecimento mudou; revisão bloqueada."}
            val candidate=validation.candidates.single()
            ApprovedEffectRevision(row.definition,candidate.program,EffectRevisionPin(row.effectKey,row.revisionId,row.definitionDigest))
        }
    }
    fun export():ByteArray {
        val active=heads().values.filterNotNull().toSet()
        return KnowledgePackageCodec.encode(KnowledgePackageCodec.create(rows().filter{it.revisionId in active},Instant.now().toString()))
    }
}
