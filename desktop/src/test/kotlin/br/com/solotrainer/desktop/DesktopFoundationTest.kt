package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import org.junit.Assert.*
import org.junit.Test
import org.jetbrains.skia.Image

class DesktopFoundationTest {
    @Test fun offlinePackageMatchesSharedMotorAndPortugueseArtwork() {
        val status = DesktopGameData.verify()
        assertTrue(status, status.contains("17 decks"))
        assertTrue(status, status.contains("230"))
        val decks = DesktopGameData.loadLibrary()
        val first = decks.decks.first().entries.first().card.id
        val path = requireNotNull(DesktopGameData.artworkPath(first))
        val image = Image.makeFromEncoded(DesktopGameData.stream(path).use { it.readBytes() })
        assertTrue(image.width > 100)
        assertTrue(image.height > 100)
    }
}
