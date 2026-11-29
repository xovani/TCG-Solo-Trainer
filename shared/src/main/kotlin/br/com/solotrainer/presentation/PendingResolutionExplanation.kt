package br.com.solotrainer.presentation

import br.com.solotrainer.domain.*

/** Public presentation only: the rule engine still owns every count, cost and action. */
object PendingResolutionExplanation {
 private data class Cause(val owner:PlayerId,val card:CardId,val kind:String)
 fun text(session:TrainingSession,name:(CardId)->String):String? {
  val s=session.state
  if(s.result!=null || session.botAcknowledgement!=null)return null
  val step=s.effects.firstOrNull() ?: return null
  val amount=step.count.coerceAtLeast(0)
  val cards="$amount ${if(amount==1)"carta" else "cartas"}"
  val verbs=when(step.kind) {
   "draw"->"Compre $cards" to "comprar $cards"
   "discard"->"Descarte ${if(step.optional)"até " else ""}$cards da mão" to "descartar ${if(step.optional)"até " else ""}$cards da mão"
   "dialga-discard"->"Escolha se descarta cartas da mão" to "escolher se descarta cartas da mão"
   "search","recover","human-top"->"Escolha as cartas permitidas pelo efeito" to "escolher as cartas permitidas pelo efeito"
   "switch","gust","rocket-scramble","rocket-giovanni"->"Escolha o Pokémon que entrará como Ativo" to "escolher o Pokémon que entrará como Ativo"
   "counters","training-adrena-target","rocket-bite"->"Distribua os marcadores de dano indicados" to "distribuir os marcadores de dano indicados"
   "training-adrena-source"->"Escolha o Pokémon de onde sairão os marcadores de dano" to "escolher o Pokémon de onde sairão os marcadores de dano"
   "attach-hand","attach-discard","training-janine","rocket-energy-switch","rocket-transfer"->"Escolha a Energia e o Pokémon de destino" to "escolher a Energia e o Pokémon de destino"
   "heal"->"Escolha o Pokémon que receberá a cura" to "escolher o Pokémon que receberá a cura"
   "return"->"Escolha o Pokémon que voltará para a mão" to "escolher o Pokémon que voltará para a mão"
   "rocket-return"->"Escolha se devolve o Pokémon conforme o efeito" to "escolher se devolve o Pokémon conforme o efeito"
   "candy","evolve-deck"->"Escolha a evolução e o Pokémon de destino" to "escolher a evolução e o Pokémon de destino"
   "coin"->"Jogue a moeda para resolver o efeito" to "jogar a moeda para resolver o efeito"
   "training-reveal-hand"->"Informe as cartas que precisam ser reveladas" to "informar as cartas que precisam ser reveladas"
   "peek","pick-top","dialga-top","four-slowking-top","four-explorers-look"->"Conclua a escolha das cartas vistas pelo efeito" to "concluir a escolha das cartas vistas pelo efeito"
   else->"Conclua esta etapa do efeito" to "concluir esta etapa do efeito"
  }
  val task=if(step.player==PlayerId.HUMAN)verbs.first else "O BOT deve ${verbs.second}"
  val origin=cause(session,step) ?: return "$task para concluir o efeito pendente."
  val title=name(origin.card)
  val actor=if(origin.owner==PlayerId.BOT)"o BOT" else "você"
  val why=when(origin.kind) {
   "ability"->"porque $actor ativou a habilidade de $title"
   "attack"->"porque $actor atacou com $title"
   "stadium"->"porque $actor usou o Estádio $title"
   "energy"->"porque $actor ligou $title"
   "tool-trigger"->"por causa da Ferramenta $title ligada ${if(origin.owner==PlayerId.HUMAN)"ao seu Pokémon" else "ao Pokémon do BOT"}"
   else->"porque $actor jogou $title"
  }
  val concise=if(step.player==PlayerId.BOT && origin.owner==PlayerId.BOT)when(origin.kind) {
   "ability"->"pela habilidade de $title"
   "attack"->"pelo ataque de $title"
   "stadium"->"pelo efeito do Estádio $title"
   "energy"->"pelo efeito de $title"
   "trainer"->"pelo efeito de $title"
   else->why
  } else why
  return "$task $concise."
 }
 private fun cause(session:TrainingSession,step:EffectStep):Cause? {
  val frames=session.undo+session.state
  var index=frames.lastIndex
  while(index>0 && frames[index-1].effects.isNotEmpty())index--
  val before=frames.getOrNull(index-1)
  val after=frames[index]
  if(before!=null) {
   // Quantities identify repeated Items without relying on row order or event prose.
   val played=after.publicTrainerPlays.filter{row->row.quantity>
    (before.publicTrainerPlays.firstOrNull{it.player==row.player && it.turn==row.turn && catalogKey(it.cardId)==catalogKey(row.cardId)}?.quantity ?: 0)}
   played.singleOrNull()?.let{return Cause(it.player,it.cardId,"trainer")}
   val owner=before.actingPlayer
   val record=after.botDecisionHistory.lastOrNull().takeIf{after.botDecisionHistory!=before.botDecisionHistory}
   if(record?.kind=="attack") {
    val oldDefender=if(record.targetId==null)before.human.active else RulesSupport.inPlay(before.human).firstOrNull{it.instanceId==record.targetId}
    val damaged=oldDefender?.let{p->RulesSupport.inPlay(after.human).firstOrNull{it.instanceId==p.instanceId}?.damage?.let{it>p.damage} ?: false}==true
    val tool=oldDefender?.tool
    if(step.kind=="draw" && step.player==PlayerId.HUMAN && step.count in 1..2 && damaged &&
     tool?.let{before.cardLookup.find(it)?.effect}=="lucky-helmet")return Cause(PlayerId.HUMAN,tool!!,"tool-trigger")
    return before.bot.active?.let{Cause(PlayerId.BOT,it.cardId,"attack")}
   }
   if(record?.kind=="trainer" && record.cardId!=null)return Cause(PlayerId.BOT,record.cardId,"trainer")
   if(record?.kind=="evolve" && record.cardId?.let{after.cardLookup.find(it)?.ability}!=null)
    return Cause(PlayerId.BOT,record.cardId!!,"ability")
   if(record?.kind=="ability")return publicPokemon(before,after,record.targetId)?.let{Cause(PlayerId.BOT,it.cardId,"ability")}
   val used=after.usedAbilities-before.usedAbilities
   val ability=(RulesSupport.inPlay(after.board(owner))+RulesSupport.inPlay(before.board(owner)))
    .distinctBy{it.instanceId}.singleOrNull{it.instanceId in used}
   if(ability!=null)return Cause(owner,ability.cardId,"ability")
   val oldIds=RulesSupport.inPlay(before.board(owner)).map{it.instanceId}.toSet()
   val entered=RulesSupport.inPlay(after.board(owner)).singleOrNull{it.instanceId !in oldIds && after.cardLookup.find(it.cardId)?.ability!=null}
   if(entered!=null)return Cause(owner,entered.cardId,"ability")
   val oldEnergy=RulesSupport.inPlay(before.board(owner)).flatMap{it.energies}.map{it.instanceId}.toSet()
   val attached=RulesSupport.inPlay(after.board(owner)).flatMap{it.energies}.singleOrNull{it.instanceId !in oldEnergy}
   if(attached!=null)return Cause(owner,attached.cardId,"energy")
   before.stadium?.let{stadium->val effect=before.cardLookup.find(stadium.cardId)?.effect
    if(effect!=null && effect in used)return Cause(owner,stadium.cardId,"stadium")}
   return null
  }
  // Old or long-running continuations may have outlived the 30 undo snapshots.
  // Ignore intermediate choices/draws, but never jump over another root action.
  val record=session.state.botDecisionHistory.lastOrNull{it.kind !in setOf("effect","other")} ?: return null
  if(record.turn!=session.state.turn.number)return null
  return when(record.kind) {
   "trainer"->record.cardId?.let{Cause(PlayerId.BOT,it,"trainer")}
   "ability"->publicPokemon(session.state,session.state,record.targetId)?.let{Cause(PlayerId.BOT,it.cardId,"ability")}
   "evolve"->record.cardId?.takeIf{session.state.cardLookup.find(it)?.ability!=null}?.let{Cause(PlayerId.BOT,it,"ability")}
   else->null
  }
 }
 private fun publicPokemon(before:GameState,after:GameState,id:String?):PokemonInPlay? =
  (RulesSupport.inPlay(before.bot)+RulesSupport.inPlay(after.bot)).firstOrNull{it.instanceId==id}
}
