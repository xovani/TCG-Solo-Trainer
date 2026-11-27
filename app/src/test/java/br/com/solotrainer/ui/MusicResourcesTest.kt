package br.com.solotrainer.ui

import br.com.solotrainer.R
import br.com.solotrainer.data.TrainerPreferences
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], manifest = Config.NONE)
class MusicResourcesTest {
    @Test fun `soundtrack defaults to off with adjustable forty percent volume`() {
        val preferences = TrainerPreferences()
        assertFalse(preferences.musicEnabled)
        assertEquals(40, preferences.musicVolume)
    }
    @Test fun `both songs are packaged as offline Android raw resources`() {
        val resources = RuntimeEnvironment.getApplication().resources
        for (track in listOf(R.raw.pokemon_tcg_trainer_music, R.raw.pokemon_funk)) {
            resources.openRawResource(track).use { stream ->
                val head = ByteArray(3)
                assertEquals(3, stream.read(head))
                assertTrue(head.contentEquals("ID3".toByteArray()) ||
                    (head[0].toInt() and 0xff) == 0xff)
                assertTrue(stream.readBytes().size > 1_000_000)
            }
        }
    }
}
