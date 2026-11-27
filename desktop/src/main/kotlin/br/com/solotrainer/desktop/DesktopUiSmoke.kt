package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import java.nio.file.Files
import java.nio.file.Path
import java.awt.Robot
import java.awt.Window
import java.awt.Rectangle
import javax.imageio.ImageIO
import javax.swing.SwingUtilities
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Real window, isolated DB; used only with explicit --ui-smoke. */
internal object DesktopUiSmoke {
    data class Fixture(val database:Path,val sessionId:String)
    fun prepare():Fixture {
        val file=Files.createTempDirectory("solo-desktop-ui-").resolve("isolated.db")
        var id=""
        DesktopStore(file).use{store->store.preference("audio.independentSessions.v1","true",true);store.preference("music.volume","0",true);val m=DesktopMatch(store);val deck=m.library.decks.first();val basic=deck.entries.first{it.card.basic}.card.id
            val s=m.create(deck,deck,Difficulty.INTERMEDIATE,PlayerId.HUMAN,basic,listOf(basic),m.opening(deck,500),TrainingMode.VIRTUAL,VirtualSessionSetup.checklist.indices.toSet())
            var drawn=m.executeHuman(s,m.humanReports(s).single().id)
            drawn=drawn.copy(state=drawn.state.copy(turn=drawn.state.turn.copy(number=3)))
            store.save(drawn)
            for(effect in listOf("gravity","power","lillie")) {
                val choice=m.actions(drawn).firstOrNull{a->(a.action as? GameAction.PlayTrainer)?.cardId?.let{drawn.state.cardLookup.find(it)?.effect}==effect}
                if(choice!=null)drawn=m.executeHuman(drawn,choice.id)
                var draws=0
                while(m.humanReports(drawn).singleOrNull()?.action is GameAction.RecordDraw && draws++<12)drawn=m.executeHuman(drawn,m.humanReports(drawn).single().id)
            }
            id=drawn.state.id
        }
        return Fixture(file,id)
    }
    val ready=kotlinx.coroutines.CompletableDeferred<Unit>()
    suspend fun capture(window:Window,output:Path) {
        val result=runCatching { kotlinx.coroutines.withTimeout(30000){ready.await()} }
        withContext(Dispatchers.IO){
            Files.createDirectories(output)
            Files.writeString(output.resolve("status.txt"),if(result.isSuccess)"READY: inicialização real concluída com banco sintético, biblioteca, partida e áudio. Capture somente a janela do aplicativo por HWND." else "FAILED: "+result.exceptionOrNull()?.message)
        }
    }
}
