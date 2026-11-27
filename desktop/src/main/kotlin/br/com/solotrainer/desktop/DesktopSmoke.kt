package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import kotlinx.coroutines.runBlocking
import java.nio.file.Files

/** Deterministic synthetic physical opponent; never reads a user's database or devices. */
object DesktopSmoke {
    fun run():String=runBlocking {
        val root=Files.createTempDirectory("solo-desktop-smoke-")
        var total=0;var finished=0
        DesktopStore(root.resolve("test.db")).use{store->
            val m=DesktopMatch(store,clock={123456L})
            m.library.decks.forEachIndexed {i,deck->
                require(DesktopGameData.ready(deck)){"Deck pendente: ${deck.name}"}
                val opening=m.opening(deck,900L+i)
                val human=deck.entries.first{it.card.basic}.card.id
                var s=m.create(deck,deck,Difficulty.INTERMEDIATE,PlayerId.BOT,human,emptyList(),opening,TrainingMode.VIRTUAL,VirtualSessionSetup.checklist.indices.toSet())
                var moves=0
                while(s.state.result==null && moves<1600) {
                    s=when {
                        s.botAcknowledgement!=null->m.acknowledge(s)
                        m.checkup(s)->m.resolveCheckup(s)
                        m.humanReports(s).isNotEmpty()->m.executeHuman(s,m.humanReports(s).first().id)
                        s.state.actingPlayer==PlayerId.BOT-> {
                            require(m.actions(s).isNotEmpty()){"BOT bloqueado em ${deck.name}: ${s.state.effects}"}
                            val proposed=m.propose(s);m.confirm(proposed)
                        }
                        else->{
                            val legal=m.actions(s)
                            val action=legal.firstOrNull{it.action==GameAction.EndTurn} ?: legal.firstOrNull()
                            require(action!=null){"Jogador bloqueado em ${deck.name}: ${s.state.effects}"}
                            m.executeHuman(s,action.id)
                        }
                    }
                    VirtualBot.validate(s.state)
                    PlayerId.entries.forEach{CardAccounting.requireComplete(s.state,it)}
                    moves++
                }
                require(s.state.result!=null){"Limite de simulação em ${deck.name}"}
                require(SessionTransfer.decode(SessionTransfer.encode(s))==s)
                total+=moves;finished++
            }
        }
        "OK: $finished partidas sintéticas concluídas, $total transições, conservação/transferência verificadas. Dados isolados: $root"
    }
}
