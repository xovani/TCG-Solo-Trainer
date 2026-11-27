package br.com.solotrainer.ui

import br.com.solotrainer.R
import br.com.solotrainer.domain.GameResult
import br.com.solotrainer.domain.PlayerId
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], manifest = Config.NONE)
class MatchOutcomeSoundTest {
    @Test fun `winning as player selects victory cue`() {
        assertEquals(MatchOutcomeCue.VICTORY,
            outcomeCue(GameResult(PlayerId.HUMAN, "Todos os prêmios.")))
    }
    @Test fun `losing or surrendering selects defeat cue`() {
        assertEquals(MatchOutcomeCue.DEFEAT,
            outcomeCue(GameResult(PlayerId.BOT, "Nocaute.")))
        assertEquals(MatchOutcomeCue.DEFEAT,
            outcomeCue(GameResult(null, "Jogador desistiu.", abandoned = true)))
        assertEquals(MatchOutcomeCue.DEFEAT,
            outcomeCue(GameResult(PlayerId.HUMAN, "Desistência.", abandoned = true)))
    }
    @Test fun `ongoing match and non-abandoned draw do not play ending music`() {
        assertNull(outcomeCue(null))
        assertNull(outcomeCue(GameResult(null, "Empate por acordo.")))
    }
    @Test fun `both sounds are bundled as mp3 resources offline`() {
        val resources = RuntimeEnvironment.getApplication().resources
        for (id in listOf(R.raw.som_vitoria, R.raw.som_derrota)) {
            resources.openRawResource(id).use { input ->
                val signature = ByteArray(3)
                assertEquals(3, input.read(signature))
                assertTrue(signature.contentEquals("ID3".toByteArray()) ||
                    (signature[0].toInt() and 255) == 255)
                assertTrue(input.readBytes().size > 20_000)
            }
        }
    }
}
