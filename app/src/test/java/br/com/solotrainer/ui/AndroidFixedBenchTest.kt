package br.com.solotrainer.ui

import android.view.WindowManager
import android.content.ContextWrapper
import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelProvider
import org.robolectric.Shadows.shadowOf
import java.io.File
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import br.com.solotrainer.presentation.EventHistory
import br.com.solotrainer.MainActivity
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28],qualifiers="w800dp-h1000dp-port")
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class AndroidFixedBenchTest {
    @get:Rule val compose=createComposeRule()
    private val basic=CardId("JTG","97");private val dark=CardId("MEE","15")
    private val engine=SelectedRulesEngine({1L},{java.util.UUID.randomUUID().toString()})
    private fun fixture():TrainingSession {
        val entries=listOf(DeckEntry(CardCatalog.find(basic)!!,4),DeckEntry(CardCatalog.find(CardId("TWM","95"))!!,1),DeckEntry(CardCatalog.find(CardId("JTG","98"))!!,1),DeckEntry(CardCatalog.find(dark)!!,54))
        val deck=Deck("fixed-android","Banco isolado",entries)
        val h=PlayerBoard(PokemonInPlay("active",basic,0), (1..3).map{PokemonInPlay("b$it",basic,0)},knownDeckCount=44,handCount=6)
        val b=PlayerBoard(PokemonInPlay("bot",basic,0),knownDeckCount=47,handCount=6)
        return TrainingSession(GameState("android-fixed",h,b,List(6){dark},TurnState(3,PlayerId.HUMAN,drawPending=false),ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true,humanDeckEntries=entries,botDeckEntries=entries),deck,deck,Difficulty.INTERMEDIATE,1,1)
    }
    private fun slots(repo:LocalTrainerRepository,s:TrainingSession,p:PlayerId=PlayerId.HUMAN)=repo.benchLayout(s.state).slots(s.state,p).map{it?.instanceId}
    private fun counts(s:TrainingSession)=PlayerId.entries.forEach{assertEquals(60,CardAccounting.count(s.state,it).total)}
    @Test fun promotionVacancyRefillReopenUndoAndLegacyPayloadAreStable()=runBlocking {
        val context=RuntimeEnvironment.getApplication() as android.content.Context
        val name="fixed-bench-${java.util.UUID.randomUUID()}.db"
        var db=Room.databaseBuilder(context,TrainerDatabase::class.java,name).allowMainThreadQueries().build()
        lateinit var saved:TrainingSession
        try {
            var repo=LocalTrainerRepository(db.dao());val start=fixture()
            // Legacy row has no Android presentation field.
            db.dao().putSession(SessionRecord(start.state.id,Json.encodeToString(start),1))
            val initial=repo.find(start.state.id)!!;assertEquals(start,initial)
            val legacy=GameEvent("legacy",2,1,InformationOrigin.USER_REPORTED,"Movimento registrado")
            assertEquals("JOGADOR",EventHistory.label(legacy,PlayerId.BOT))
            assertEquals("BOT",EventHistory.label(legacy.copy(actor=PlayerId.BOT),PlayerId.BOT))
            assertEquals("BOT",EventHistory.label(legacy.copy(description="Prêmio físico registrado por BOT; identidade preservada."),PlayerId.BOT))
            assertEquals("28/11 10:20:30 · JOGADOR · T2",EventHistory.heading(legacy,PlayerId.BOT,"28/11 10:20:30"))
            assertEquals(legacy,Json{ignoreUnknownKeys=true}.decodeFromString<GameEvent>(Json.encodeToString(legacy)))
            val ko=SessionSetup.commit(initial,initial.state.copy(human=initial.state.human.copy(active=null,discard=listOf(basic))),2)
            repo.save(ko);counts(ko)
            val moved=(engine.apply(ko.state,GameAction.Promote("b2")) as ApplyResult.Applied).state
            saved=SessionSetup.commit(ko,moved,3);repo.save(saved);counts(saved)
            assertEquals(listOf("b1",null,"b3",null,null),slots(repo,saved))
            val label=actionChoiceLabel(saved.state,GameAction.ReportEnergy("b3",dark),{"Zorua do N"},{it},repo.benchLayout(saved.state))
            assertTrue(label.endsWith("Banco 3"));assertFalse(label.contains("Banco 2"))
            val refill=(engine.apply(saved.state,GameAction.ReportPlayBasic(CardId("TWM","95"))) as ApplyResult.Applied).state
            val filled=SessionSetup.commit(saved,refill,4)
            val added=filled.state.human.bench.first{it.instanceId !in setOf("b1","b3")}.instanceId
            // Explicitly choose Banco 5 even though Banco 2 is also vacant.
            repo.save(filled,added to 4);counts(filled)
            assertEquals(listOf("b1",null,"b3",null,added),slots(repo,filled))
            db.close();db=Room.databaseBuilder(context,TrainerDatabase::class.java,name).allowMainThreadQueries().build()
            val reopened=LocalTrainerRepository(db.dao());repo=reopened;assertEquals(filled,reopened.find(filled.state.id))
            assertEquals(listOf("b1",null,"b3",null,added),slots(reopened,filled))
            saved=SessionSetup.undo(filled,5);repo.save(saved)
            assertEquals(listOf("b1",null,"b3",null,null),slots(repo,saved))
            db.close();db=Room.databaseBuilder(context,TrainerDatabase::class.java,name).allowMainThreadQueries().build()
            val reloaded=LocalTrainerRepository(db.dao());val restored=reloaded.find(saved.state.id)!!
            assertEquals(saved,restored);assertEquals(listOf("b1",null,"b3",null,null),slots(reloaded,restored))
            val undone=SessionSetup.undo(restored,6);reloaded.save(undone)
            assertEquals(listOf("b1","b2","b3",null,null),slots(reloaded,undone));counts(undone)
            // A real long game exceeded the Android CursorWindow. Read UTF-8 byte chunks
            // transactionally, including a multibyte character split at a chunk boundary.
            val longDescription="á😀".repeat(450_000)
            val large=undone.copy(state=undone.state.copy(id="large-session",events=listOf(GameEvent("large",3,10,InformationOrigin.USER_REPORTED,longDescription))),undo=emptyList())
            reloaded.save(large)
            assertTrue(db.dao().sessionHeader(large.state.id)!!.payloadBytes>2*1024*1024)
            assertEquals(large,reloaded.find(large.state.id))
            assertTrue(reloaded.sessions.first().contains(large))
            db.close();db=Room.databaseBuilder(context,TrainerDatabase::class.java,name).allowMainThreadQueries().build()
            val largeReopened=LocalTrainerRepository(db.dao())
            assertEquals(large,largeReopened.find(large.state.id))
            val revised=large.copy(updatedAt=11)
            largeReopened.save(revised);assertEquals(revised,largeReopened.find(large.state.id));counts(revised)
        } finally { db.close() }
    }
    @Test fun retreatEvolutionBothSidesCorrectionAndAtomicFailureKeepPositions()=runBlocking {
        val db=Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(),TrainerDatabase::class.java).allowMainThreadQueries().build()
        try {
            val repo=LocalTrainerRepository(db.dao());val initial=fixture().let{s->s.copy(state=s.state.copy(human=s.state.human.copy(active=s.state.human.active!!.copy(energies=listOf(AttachedEnergy("e",dark))),knownDeckCount=43)))}
            repo.save(initial);counts(initial)
            val retreat=(engine.legalActions(initial.state,PlayerId.HUMAN).first{(it.action as? GameAction.Retreat)?.pokemonId=="b2"}).action
            val moved=SessionSetup.commit(initial,(engine.apply(initial.state,retreat) as ApplyResult.Applied).state,2);repo.save(moved);counts(moved)
            assertEquals(listOf("b1","active","b3",null,null),slots(repo,moved))
            val evolved=moved.copy(state=moved.state.copy(human=moved.state.human.copy(handCount=5,bench=moved.state.human.bench.map{if(it.instanceId=="b3")it.copy(cardId=CardId("JTG","98"),evolutionStack=listOf(basic)) else it})))
            repo.save(evolved);counts(evolved);assertEquals(listOf("b1","active","b3",null,null),slots(repo,evolved))
            val state=evolved.state
            val corrected=SessionSetup.commit(evolved,TableCorrection.removePokemon(state,PlayerId.HUMAN,"b1",TableCorrection.Destination.HAND),3)
            db.openHelper.writableDatabase.execSQL("CREATE TRIGGER reject_fixed BEFORE INSERT ON sessions BEGIN SELECT RAISE(ABORT,'isolated rollback'); END")
            try {repo.save(corrected);fail("Expected rollback")}catch(expected:android.database.sqlite.SQLiteException){}
            assertEquals(evolved,repo.find(evolved.state.id));assertEquals(listOf("b1","active","b3",null,null),slots(repo,evolved))
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER reject_fixed")
            repo.save(corrected);counts(corrected);assertEquals(listOf(null,"active","b3",null,null),slots(repo,corrected))
            val botBefore=state.copy(bot=state.bot.copy(bench=(1..3).map{PokemonInPlay("bot$it",basic,0)}))
            val botAfter=botBefore.copy(bot=botBefore.bot.copy(active=botBefore.bot.bench[1],bench=listOf(botBefore.bot.bench[0],botBefore.bot.bench[2])))
            assertEquals(mapOf("bot1" to 0,"bot3" to 2),nextAndroidBenchLayout(botBefore,botAfter,AndroidBenchLayout.initial(botBefore)).bot)
            val beforeLayout=repo.benchLayout(moved.state);val afterLayout=nextAndroidBenchLayout(moved.state,state,beforeLayout)
            val history=AndroidPublicActionHistory.describe(moved.state,state,GameAction.Evolve("b3",CardId("JTG","98")),state.cardLookup,beforeLayout,afterLayout)
            assertFalse(history.contains("Banco 3 → Banco 2"))
            val physical=physicalActionInstruction(corrected.state,GameAction.ReportEnergy("b3",dark),"Ligue Energia em Zoroark (Banco 2).",repo.benchLayout(corrected.state))
            assertEquals("Ligue Energia em Zoroark (Banco 3).",physical)
            val counters=corrected.state.copy(effects=listOf(EffectStep("counters",PlayerId.BOT,2)))
            val pending=PendingDecision(counters,LegalAction("test",GameAction.ResolveEffect(targetId="b3"),""),DecisionExplanation("test",""),mapOf("b3" to 2))
            assertTrue(physicalDecisionInstruction(pending,repo.benchLayout(corrected.state)).endsWith("(Banco 3)"))
            // The identical shared executor is shipped to Android and Windows.
            val lucario=CardId("MEG","77");val riolu=CardId("MEG","76");val power=CardId("MEG","124");val fighting=CardId("SVE","6")
            val powerEntries=listOf(DeckEntry(CardCatalog.find(riolu)!!,4),DeckEntry(CardCatalog.find(lucario)!!,3),DeckEntry(CardCatalog.find(power)!!,4),DeckEntry(CardCatalog.find(fighting)!!,49))
            fun powerPokemon(id:String)=PokemonInPlay(id,lucario,0,evolutionStack=listOf(riolu),energies=listOf(AttachedEnergy(id+"-1",fighting),AttachedEnergy(id+"-2",fighting)))
            for(actor in PlayerId.entries)for(attackId in listOf("aura-jab","mega-brave"))for(copies in 1..2){
                var state=GameState("premium-$actor-$attackId-$copies",PlayerBoard(powerPokemon("human-lucario"),knownDeckCount=44,handCount=6),PlayerBoard(powerPokemon("bot-lucario"),knownDeckCount=44,handCount=6),listOf(power,power,power,power,fighting,fighting),TurnState(3,actor,drawPending=false),ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true,humanDeckEntries=powerEntries,botDeckEntries=powerEntries)
                repeat(copies){state=(engine.apply(state,GameAction.PlayTrainer(power,handIndex=if(actor==PlayerId.BOT)0 else null)) as ApplyResult.Applied).state}
                assertEquals(copies*30,state.powerBonus)
                val frozen=Json{ignoreUnknownKeys=true}.decodeFromString<GameState>(Json.encodeToString(state));assertEquals(state,frozen)
                if(attackId=="mega-brave" && copies==1){
                    val defending=frozen.otherBoard(actor)
                    val talon=PokemonInPlay("talon",CardId("DLR","88"),0)
                    val realTarget=frozen.withBoard(actor.opponent(),defending.copy(active=talon,knownDeckCount=defending.knownDeckCount!!+3))
                    val resisted=(engine.apply(realTarget,GameAction.Attack(realTarget.board(actor).active!!.instanceId,attackId)) as ApplyResult.Applied).state
                    assertEquals(270,resisted.otherBoard(actor).active!!.damage) // 270+30-30 Fighting Resistance.
                    PlayerId.entries.forEach{assertEquals(60,CardAccounting.count(resisted,it).total)}
                }
                val hit=(engine.apply(frozen,GameAction.Attack(frozen.board(actor).active!!.instanceId,attackId)) as ApplyResult.Applied).state
                assertEquals((if(attackId=="mega-brave")270 else 130)+copies*30,hit.otherBoard(actor).active!!.damage)
                assertEquals(0,hit.powerBonus);assertEquals(actor,hit.events.last().actor)
                PlayerId.entries.forEach{assertEquals(60,CardAccounting.count(hit,it).total)}
            }
            val pendingPrize=fixture().state.copy(pendingPrizeClaims=mapOf(PlayerId.BOT to 1),prizeClaimsDuringTurn=mapOf(PlayerId.BOT to 1))
            val prize=(engine.apply(pendingPrize,GameAction.TakePrize(dark)) as ApplyResult.Applied).state
            assertEquals(PlayerId.BOT,prize.events.last().actor) // BOT receives a Prize during HUMAN turn.
            val undone=SessionSetup.undo(SessionSetup.commit(fixture(),prize,5),6)
            assertEquals(PlayerId.HUMAN,undone.state.events.last().actor)
            val okidogi=CardId("ASC","122");val latias=CardId("SSP","76")
            for(owner in PlayerId.entries)for(prizes in 0..3){
                var calculation=fixture().state.copy(turn=TurnState(20,owner,drawPending=false),prizeGains=mapOf("${owner.opponent().name}:19" to prizes))
                calculation=calculation.withBoard(owner,calculation.board(owner).copy(active=PokemonInPlay("okidogi",okidogi,0)))
                    .withBoard(owner.opponent(),calculation.board(owner.opponent()).copy(active=PokemonInPlay("latias",latias,0)))
                val attack=CardCatalog.find(okidogi)!!.attacks[1]
                assertEquals(50+60*prizes,RulesSupport.attackDamage(calculation,owner,attack,calculation.otherBoard(owner).active!!))
                val oldPrizes=calculation.copy(prizeGains=mapOf("${owner.opponent().name}:17" to 3))
                assertEquals(50,RulesSupport.attackDamage(oldPrizes,owner,attack,oldPrizes.otherBoard(owner).active!!))
            }
            val kang=CardId("MEG","104");val luc=CardId("MEG","77");val rio=CardId("MEG","76")
            val coinEntries=listOf(DeckEntry(CardCatalog.find(kang)!!,1),DeckEntry(CardCatalog.find(luc)!!,1),DeckEntry(CardCatalog.find(rio)!!,1),DeckEntry(CardCatalog.find(basic)!!,4),DeckEntry(CardCatalog.find(dark)!!,53))
            val coinDeck=Deck("coin-deck","Moeda isolada",coinEntries)
            val source="four:kang:"+CardCatalog.find(kang)!!.attacks.first{it.effect=="rapid-fire-combo"}.id
            val base=fixture().state
            val pendingState=base.copy(id="native-coin",human=base.human.copy(active=PokemonInPlay("victim",luc,0,damage=200,evolutionStack=listOf(rio)),knownDeckCount=43),
                bot=base.bot.copy(active=PokemonInPlay("kang",kang,0,energies=(1..3).map{AttachedEnergy("coin-energy$it",dark)}),knownDeckCount=44),
                turn=TurnState(3,PlayerId.BOT,drawPending=false),effects=listOf(EffectStep("coin",PlayerId.BOT,sourceId=source)),betweenTurns=true,checkupPending=true,humanDeckEntries=coinEntries,botDeckEntries=coinEntries,effectKnowledge=SessionEffectKnowledge.capture(listOf(coinDeck)))
            val pendingSession=TrainingSession(pendingState,coinDeck,coinDeck,Difficulty.INTERMEDIATE,1,1)
            repo.save(pendingSession);counts(pendingSession)
            val store=ViewModelStore()
            lateinit var model:TrainerViewModel
            val context=RuntimeEnvironment.getApplication() as android.content.Context
            val isolated=object:ContextWrapper(context){
                private val folder=File(context.cacheDir,"coin-model-${java.util.UUID.randomUUID()}").also{it.mkdirs()}
                override fun getApplicationContext():android.content.Context=this
                override fun getFilesDir():File=folder
            }
            fun awaitModel(check:()->Boolean){repeat(1000){shadowOf(Looper.getMainLooper()).idle();if(check())return;Thread.sleep(5)};fail("Moeda não concluiu a operação")}
            try {
                compose.runOnIdle{model=ViewModelProvider(store,object:ViewModelProvider.Factory{
                    override fun <T:ViewModel> create(modelClass:Class<T>):T {
                        @Suppress("UNCHECKED_CAST")
                        return TrainerViewModel(PreferencesRepository(isolated),repo,CardCatalogRepository(RoomCatalogStore(db.catalogDao()),CatalogRemote{error("Fixture offline")})) as T
                    }
                })[TrainerViewModel::class.java];model.openSession(pendingState.id)}
                awaitModel{model.active.value?.state?.id==pendingState.id && !model.busy.value}
                compose.runOnIdle{model.flipCoin()}
                awaitModel{!model.busy.value && model.active.value!!.state.events.isNotEmpty()}
                assertNull(model.error.value)
                assertTrue(model.active.value!!.state.events.any{it.description.startsWith("Moeda virtual de Combo de Disparo Rápido")})
                assertFalse(model.active.value!!.state.events.any{it.description.startsWith("Moeda virtual:")})
                counts(model.active.value!!)
                compose.runOnIdle{model.undo()};awaitModel{!model.busy.value && model.active.value!!.state.effects.firstOrNull()?.sourceId==source}
                val previousEvents=model.active.value!!.state.events.size
                compose.runOnIdle{model.flipPendingEffectCoin()};awaitModel{!model.busy.value && model.active.value!!.state.events.size>previousEvents}
                assertNull(model.error.value);counts(model.active.value!!)
                val baseVacancy=fixture()
                val vacant=baseVacancy.copy(state=baseVacancy.state.copy(id="vacant-model",human=baseVacancy.state.human.copy(bench=listOf(baseVacancy.state.human.bench[0],baseVacancy.state.human.bench[2]),discard=listOf(basic))))
                repo.save(vacant)
                compose.runOnIdle{model.openSession(vacant.state.id)}
                awaitModel{!model.busy.value && model.active.value?.state?.id==vacant.state.id}
                val beforePlacement=model.active.value!!
                compose.runOnIdle{model.apply(GameAction.ReportPlayBasic(CardId("TWM","95")),4)}
                awaitModel{!model.busy.value}
                assertNull(model.error.value)
                val placed=model.active.value!!;counts(placed)
                val newcomer=placed.state.human.bench.single{it.cardId==CardId("TWM","95")}
                assertEquals(4,model.benchLayout(placed.state).human[newcomer.instanceId])
                assertTrue(placed.state.events.last().description,placed.state.events.last().description.contains("Banco 5"))
                assertFalse(placed.state.events.last().description.contains("Banco 3"))
                assertEquals(0,model.benchLayout(placed.state).human["b1"])
                assertEquals(1,model.benchLayout(placed.state).human["b3"])
                // Occupied slots and non-basic actions cannot use the placement entry point.
                compose.runOnIdle{model.apply(GameAction.ReportPlayBasic(basic),0)};awaitModel{!model.busy.value}
                assertNotNull(model.error.value);assertEquals(placed,model.active.value)
                assertEquals(placed,repo.find(placed.state.id))
                compose.runOnIdle{model.undo()};awaitModel{!model.busy.value}
                assertEquals(beforePlacement.state.human,model.active.value!!.state.human);counts(model.active.value!!)
                assertEquals(listOf("b1","b3",null,null,null),slots(repo,model.active.value!!))
                // The existing menu path without an explicit slot still fills the first vacancy.
                compose.runOnIdle{model.apply(GameAction.ReportPlayBasic(CardId("TWM","95")))};awaitModel{!model.busy.value}
                assertNull(model.error.value);counts(model.active.value!!)
                val automatic=model.active.value!!.state.human.bench.single{it.cardId==CardId("TWM","95")}
                assertEquals(2,model.benchLayout(model.active.value!!.state).human[automatic.instanceId])
            } finally {compose.runOnIdle{store.clear()}}


        } finally {db.close()}
    }
    @Test fun phoneTableRendersVacancyTargetsStayNumberedAndActivityKeepsScreenOn() {
        val before=fixture().state;val state=before.copy(human=before.human.copy(active=before.human.bench[1],bench=listOf(before.human.bench[0],before.human.bench[2])))
        val layout=nextAndroidBenchLayout(before,state,AndroidBenchLayout.initial(before))
        var chosenSlot by mutableStateOf<Int?>(null)
        var submitted:GameAction?=null
        var tablet by mutableStateOf(false)
        var menu by mutableStateOf(false)
        compose.setContent{TrainerTheme{CompositionLocalProvider(LocalAndroidBenchLayout provides layout,LocalEmptyHumanBenchTap provides {chosenSlot=it}){
            if(chosenSlot==null && !menu) {if(tablet) CompactBattleTable(state){} else PhoneBoard(PlayerId.HUMAN,state,{},false,Modifier.fillMaxWidth())}
            else DirectMatchActions(state,engine.reportedHumanActions(state).filter{it.action is GameAction.ReportPlayBasic},false,null,{chosenSlot=null},emptyBenchSlot=chosenSlot,placementOnly=!menu,selectBenchSlot={chosenSlot=it}){submitted=it.action}
        }}}
        compose.onNodeWithText("Banco 2").assertExists()
        compose.onNodeWithTag("empty-human-bench-2").performClick()
        assertEquals(1,chosenSlot)
        compose.onNodeWithText("Baixar Pokémon · Banco 2").assertExists()
        val basicChoice=engine.reportedHumanActions(state).first{it.action is GameAction.ReportPlayBasic}
        compose.onNodeWithTag("direct-action-"+basicChoice.id).performClick()
        assertEquals(basicChoice.action,submitted)
        compose.runOnIdle{chosenSlot=null;tablet=true}
        compose.onNodeWithTag("empty-human-bench-2").performClick()
        assertEquals(1,chosenSlot)
        compose.runOnIdle{menu=true;chosenSlot=null;submitted=null}
        compose.onNodeWithTag("basic-slot-4").performClick()
        assertEquals(4,chosenSlot)
        compose.onNodeWithTag("direct-action-"+basicChoice.id).performClick()
        assertEquals(basicChoice.action,submitted)
        assertEquals("Banco 3",layout.position(state,PlayerId.HUMAN,"b3"))
        val controller=Robolectric.buildActivity(MainActivity::class.java).create()
        try {assertTrue(controller.get().window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)}finally{controller.destroy()}
    }
}
