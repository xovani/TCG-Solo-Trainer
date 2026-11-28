package br.com.solotrainer.ui

import android.media.AudioManager
import android.media.AudioAttributes
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Shadows.shadowOf
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.*
import br.com.solotrainer.domain.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28],qualifiers="w360dp-h740dp-port")
class PokemonTablePresentationTest {
    @get:Rule val ui=createComposeRule()
    private val basic=CardId("JTG","97")
    private val balloon=CardId("ASC","181")
    private val helmet=CardId("TWM","158")
    private val dark=CardId("MEE","15")
    private val rocket=CardId("DRI","182")
    private fun names(id:CardId)=when(id){basic->"Zorua do N";balloon->"Balão de Ar";helmet->"Capacete da Sorte";dark->"Energia Escuridão";rocket->"Energia da Equipe Rocket";else->CardCatalog.label(id)}
    private fun fixture():GameState {
        val h=PokemonInPlay("h",basic,0,tool=balloon,conditions=setOf(SpecialCondition.POISONED),retreatBlockedTurn=3,blockedAttack="*",blockedAttackTurn=3)
        val b=PokemonInPlay("b",basic,0,tool=helmet,energies=listOf(AttachedEnergy("d1",dark),AttachedEnergy("d2",dark),AttachedEnergy("r",rocket)))
        val bot=PokemonInPlay("bot",CardId("DRI","81"),0,tool=helmet,conditions=setOf(SpecialCondition.BURNED),energies=listOf(AttachedEnergy("br",rocket)))
        return GameState("status-test",PlayerBoard(h,listOf(b),knownDeckCount=40),PlayerBoard(bot,knownDeckCount=40),emptyList(),TurnState(3,PlayerId.HUMAN,drawPending=false),ruleset=CardCatalog.REAL_RULESET,attackShields=mapOf("bot" to 3))
    }
    private fun detail(text:String)=ui.onNode(hasText(text,substring=true) and hasAnyAncestor(hasTestTag("pokemon-in-play-details")))
    @Test fun phoneShowsToolWithoutEnergyAndPopupUsesTheSelectedInstanceAndLiveAttachments() {
        val manager=ApplicationProvider.getApplicationContext<android.content.Context>().getSystemService(AudioManager::class.java)
        val shadow=shadowOf(manager);val volume=manager.getStreamVolume(AudioManager.STREAM_MUSIC)
        shadow.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        val focus=BotSpeechAudioFocus(manager)
        assertTrue(focus.acquire{})
        val request=shadow.lastAudioFocusRequest.audioFocusRequest
        assertEquals(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,request.focusGain)
        assertEquals(AudioAttributes.CONTENT_TYPE_SPEECH,request.audioAttributes.contentType)
        assertFalse(request.acceptsDelayedFocusGain())
        focus.release();focus.release()
        assertFalse(focus.isHeld);assertSame(request,shadow.lastAbandonedAudioFocusRequest)
        assertEquals(volume,manager.getStreamVolume(AudioManager.STREAM_MUSIC))
        var state by mutableStateOf(fixture());val before=state
        ui.setContent{TrainerTheme{CompositionLocalProvider(LocalCardNames provides ::names){
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){PhoneBoard(PlayerId.HUMAN,state,null,false)}
        }}}
        ui.onNodeWithTag("pokemon-tool-h").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Envenenado").assertExists()
        ui.onNodeWithText("Recuo bloqueado").assertExists()
        ui.onNodeWithText("Ataques bloqueados").assertExists()
        ui.onNodeWithTag("pokemon-art-b").performScrollTo().performClick()
        detail("Energias ligadas (3 cartas)").performScrollTo().assertIsDisplayed()
        detail("2 × Energia Escuridão").assertExists()
        detail("1 × Energia da Equipe Rocket").assertExists()
        val art=ui.onNodeWithTag("zoom-main-art").fetchSemanticsNode().boundsInRoot
        val info=ui.onNodeWithTag("zoom-side-info").fetchSemanticsNode().boundsInRoot
        assertTrue(art.right<=info.left);assertTrue(art.width>info.width)
        assertTrue(art.height>art.width)
        detail("Recuo").assertDoesNotExist();detail("Evoluções anteriores").assertDoesNotExist()
        detail("Normal").performScrollTo().assertIsDisplayed()
        ui.onNode(hasTestTag("card-art-"+catalogKey(helmet)) and hasAnyAncestor(hasTestTag("pokemon-in-play-details"))).performScrollTo().performClick()
        ui.onNodeWithTag("card-zoom-"+catalogKey(helmet)).assertExists()
        ui.onNode(hasText("Fechar") and hasAnyAncestor(hasTestTag("card-zoom-"+catalogKey(helmet)))).performClick()
        ui.onNodeWithTag("pokemon-in-play-details").assertExists()
        ui.onNodeWithText("Fechar").performClick()
        ui.runOnIdle{
            assertEquals(before,state)
            state=state.copy(human=state.human.copy(bench=listOf(state.human.bench.single().copy(tool=null,energies=emptyList(),conditions=setOf(SpecialCondition.ASLEEP)))))
        }
        ui.onNodeWithTag("pokemon-art-b").performScrollTo().performClick()
        detail("Nenhuma Energia ligada.").performScrollTo().assertIsDisplayed()
        detail("Nenhuma Ferramenta ligada.").performScrollTo().assertIsDisplayed()
        detail("Adormecido").performScrollTo().assertIsDisplayed()
    }
    @Test @Config(qualifiers="sw800dp-w1280dp-h800dp-land") fun tabletAlsoShowsBotAttachmentsAndExpiredRestrictionsAreNotPresentedAsActive() {
        val manager=ApplicationProvider.getApplicationContext<android.content.Context>().getSystemService(AudioManager::class.java)
        shadowOf(manager).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        val focus=BotSpeechAudioFocus(manager)
        assertFalse(focus.acquire{fail("Denied focus cannot start a narration")});assertFalse(focus.isHeld)
        val state=fixture()
        ui.setContent{TrainerTheme{CompositionLocalProvider(LocalCardNames provides ::names){
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){CompactBattleTable(state,{})}
        }}}
        ui.onNodeWithTag("tablet-trainer-rail").assertExists()
        ui.onNodeWithTag("pokemon-tool-bot").assertExists()
        ui.onNodeWithText("Queimado").assertExists()
        ui.onNodeWithTag("pokemon-art-bot").performScrollTo().performClick()
        detail(CardCatalog.label(state.bot.active!!.cardId)).assertExists()
        detail("Energia da Equipe Rocket").performScrollTo().assertIsDisplayed()
        ui.onNode(hasTestTag("card-art-"+catalogKey(helmet)) and hasAnyAncestor(hasTestTag("pokemon-in-play-details"))).performScrollTo().assertIsDisplayed()
        val art=ui.onNodeWithTag("zoom-main-art").fetchSemanticsNode().boundsInRoot
        val info=ui.onNodeWithTag("zoom-side-info").fetchSemanticsNode().boundsInRoot
        assertTrue(art.right<=info.left);assertTrue(art.height>300)
        detail("Em jogo").assertDoesNotExist();detail("Recuo").assertDoesNotExist()
        val original=pokemonPublicStatuses(state,state.human.active!!)
        assertTrue(original.any{it.label=="Recuo bloqueado"})
        val later=state.copy(turn=state.turn.copy(number=4))
        val expired=pokemonPublicStatuses(later,later.human.active!!)
        assertFalse(expired.any{it.label.contains("bloquead")})
        assertTrue(expired.any{it.label=="Envenenado"})
        assertFalse(pokemonPublicStatuses(later,later.bot.active!!).any{it.label=="Proteção"})
        assertEquals(original,pokemonPublicStatuses(state.copy(botPrivateHand=listOf(basic,balloon,dark)),state.human.active!!))
    }
    @Test @Config(qualifiers="sw800dp-w800dp-h800dp") fun responsiveFrameNeverOverlapsTableAndTrainerSubgroupsKeepDirectExecution() {
        val manager=ApplicationProvider.getApplicationContext<android.content.Context>().getSystemService(AudioManager::class.java)
        val audio=shadowOf(manager);audio.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        val focus=BotSpeechAudioFocus(manager);var lost=0
        assertTrue(focus.acquire{lost++});val old=audio.lastAudioFocusRequest
        assertTrue(focus.acquire{lost++});val current=audio.lastAudioFocusRequest
        old.listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS)
        assertEquals(0,lost);assertTrue(focus.isHeld)
        current.listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        assertEquals(1,lost);assertFalse(focus.isHeld)
        focus.release()
        var width by mutableStateOf(360f);var height by mutableStateOf(640f);var font by mutableStateOf(1f)
        var screen by mutableStateOf(0);var submitted:String?=null
        val state=fixture()
        val trainerIds=listOf(CardId("MEG","131"),CardId("MEG","119"),CardId("SSP","177"),balloon)
        val choices=trainerIds.mapIndexed{i,id->LegalAction("trainer-$i",GameAction.PlayTrainer(id,"h"),"Jogar carta")}
        ui.setContent{val density=LocalDensity.current;TrainerTheme{CompositionLocalProvider(LocalDensity provides Density(density.density,font),LocalCardNames provides ::names){
            Box(Modifier.size(width.dp,height.dp)) {
                if(screen==0)MatchWorkspaceFrame(
                    header={MatchWorkspaceHeader(it,"Turno 3 · Sua vez · Intermediário",{})},
                    table={Text("Mesa")},controls={MatchTurnControls(it,false,true,true,{},{},{},{})})
                else DirectMatchActions(state,choices,false,null,{}){submitted=it.id}
            }
        }}}
        fun check(){
            val table=ui.onNodeWithTag("match-table-viewport").fetchSemanticsNode().boundsInRoot
            val bar=ui.onNodeWithTag("match-fixed-controls").fetchSemanticsNode().boundsInRoot
            val root=ui.onNodeWithTag("match-workspace").fetchSemanticsNode().boundsInRoot
            assertTrue(table.bottom<=bar.top+1)
            assertTrue(bar.height<=root.height*.30f)
            assertTrue(table.height>root.height*.50f)
            ui.onNodeWithTag("pinned-actions").assertIsDisplayed()
        }
        check()
        ui.runOnIdle{width=700f;height=320f;font=1.6f};check()
        ui.runOnIdle{width=320f;height=320f};check()
        val small=boardCardMetrics(320f,220f,2,5,1.6f,3)
        val large=boardCardMetrics(1000f,650f,2,5,1f,0)
        assertTrue(small.activeHeight<large.activeHeight);assertTrue(small.benchWidth<large.benchWidth)
        assertTrue(small.benchWidth>=48f)
        ui.runOnIdle{width=700f;height=600f;font=1f;screen=1}
        ui.onNodeWithTag("direct-group-Treinador").performClick()
        listOf("Item","Apoiador","Estádios","Ferramentas").forEachIndexed{i,label->
            ui.onNodeWithTag("direct-trainer-$label").performScrollTo().performClick()
            ui.onNodeWithTag("direct-action-trainer-$i").assertExists()
            choices.filterNot{it.id=="trainer-$i"}.forEach{ui.onNodeWithTag("direct-action-"+it.id).assertDoesNotExist()}
        }
        ui.onNodeWithTag("direct-trainer-Item").performScrollTo().performClick()
        ui.onNodeWithTag("direct-action-trainer-0").performScrollTo().performClick()
        ui.onNodeWithTag("action-confirm").assertDoesNotExist()
        ui.runOnIdle{assertEquals("trainer-0",submitted)}
    }
}
