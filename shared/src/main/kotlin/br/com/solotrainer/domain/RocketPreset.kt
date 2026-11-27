package br.com.solotrainer.domain

/** User-supplied 60-card list, preserved as an editable deck after its first installation. */
object RocketPreset {
    const val ID = "preset-rocket-mewtwo-v1"
    const val NAME = "Batalha de Liga — Mewtwo da Equipe Rocket"
    val list = """
        3 Team Rocket's Mewtwo ex DRI 81
        3 Team Rocket's Spidops DRI 20
        3 Team Rocket's Tarountula DRI 19
        2 Team Rocket's Crobat ex DRI 122
        2 Team Rocket's Golbat DRI 121
        2 Team Rocket's Zubat DRI 120
        1 Team Rocket's Articuno DRI 51
        1 Team Rocket's Mimikyu DRI 87
        4 Team Rocket's Ariana DRI 171
        4 Team Rocket's Proton DRI 177
        2 Team Rocket's Archer DRI 170
        2 Team Rocket's Giovanni DRI 174
        1 Team Rocket's Petrel DRI 176
        4 Team Rocket's Transceiver DRI 178
        4 Ultra Ball SVI 196
        2 Energy Switch SVI 173
        2 Night Stretcher SFA 61
        2 Switch SVI 194
        1 Scramble Switch SSP 186
        3 Team Rocket's Factory DRI 173
        4 Team Rocket's Energy DRI 182
        3 Basic {G} Energy SVE 9
        3 Basic {P} Energy SVE 13
        2 Basic {D} Energy SVE 15
    """.trimIndent()
    fun deck(): Deck {
        val imported = DeckImporter.parse(list)
        require(imported.issues.isEmpty())
        return CardCatalog.resolve(Deck(ID, NAME, imported.entries))
    }
}
