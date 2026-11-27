package br.com.solotrainer.desktop
import org.junit.Assert.*
import org.junit.Test
class DesktopGamesTest {
    @Test fun allSeventeenDecksCompleteSyntheticGamesWithSameSharedEngine() { assertTrue(DesktopSmoke.run().contains("17 partidas")) }
}
