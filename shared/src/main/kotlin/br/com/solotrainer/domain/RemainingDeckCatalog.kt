package br.com.solotrainer.domain

/** Exact printings with their printed mechanics; never claim an unverified effect is playable. */
object RemainingDeckCatalog {
    val cards = listOf(
        CardDefinition(CardId("30C", "66"), "Mew ex", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 2, basic = true, stage = 0, hp = 160, type = EnergyType.PSYCHIC, retreatCost = 0, ability = "memory-helix", attacks = listOf(AttackDefinition("remaining-30c-66-0", "Teleportation Burst", listOf(EnergyType.PSYCHIC), 30, effect = "mew-teleport", switchSelf = true)), weakness = EnergyType.DARKNESS, resistance = EnergyType.FIGHTING, source = "https://limitlesstcg.com/cards/pt/30C/66"),
        CardDefinition(CardId("CRI", "61"), "Metagross", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 1, basic = false, stage = 2, hp = 180, type = EnergyType.METAL, retreatCost = 3, evolvesFrom = "Metang", attacks = listOf(AttackDefinition("remaining-cri-61-0", "Bounce Back", listOf(EnergyType.METAL), 60, effect = "forced-switch"), AttackDefinition("remaining-cri-61-1", "Metallic Hammer", listOf(EnergyType.METAL, EnergyType.METAL, EnergyType.METAL, EnergyType.COLORLESS), 150, effect = "discard-3-metal-plus-150")), weakness = EnergyType.FIRE, resistance = EnergyType.GRASS, source = "https://limitlesstcg.com/cards/pt/CRI/61"),
        CardDefinition(CardId("DRI", "78"), "Zeraora", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 1, basic = true, stage = 0, hp = 100, type = EnergyType.LIGHTNING, retreatCost = 1, attacks = listOf(AttackDefinition("remaining-dri-78-0", "Scratch", listOf(EnergyType.COLORLESS), 20), AttackDefinition("remaining-dri-78-1", "Thunder Raid", listOf(EnergyType.LIGHTNING, EnergyType.LIGHTNING, EnergyType.LIGHTNING), 0, effect = "snipe-ex-210")), weakness = EnergyType.FIGHTING, source = "https://limitlesstcg.com/cards/pt/DRI/78"),
        CardDefinition(CardId("PBL", "33"), "Shuppet", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 1, basic = true, stage = 0, hp = 50, type = EnergyType.PSYCHIC, retreatCost = 1, ability = "hide-n-sneak", attacks = listOf(AttackDefinition("remaining-pbl-33-0", "Hang Down", listOf(EnergyType.PSYCHIC), 10)), weakness = EnergyType.DARKNESS, resistance = EnergyType.FIGHTING, source = "https://limitlesstcg.com/cards/pt/PBL/33"),
        CardDefinition(CardId("PBL", "34"), "Banette", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 1, basic = false, stage = 1, hp = 80, type = EnergyType.PSYCHIC, retreatCost = 1, evolvesFrom = "Shuppet", ability = "hide-n-sneak", attacks = listOf(AttackDefinition("remaining-pbl-34-0", "Puppet Pull", listOf(EnergyType.PSYCHIC), 80, effect = "find-any-card")), weakness = EnergyType.DARKNESS, resistance = EnergyType.FIGHTING, source = "https://limitlesstcg.com/cards/pt/PBL/34"),
        CardDefinition(CardId("PBL", "39"), "Dhelmise", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 1, basic = true, stage = 0, hp = 140, type = EnergyType.PSYCHIC, retreatCost = 3, attacks = listOf(AttackDefinition("remaining-pbl-39-0", "Vengeful Anchor", listOf(EnergyType.PSYCHIC), 30, effect = "vengeful-anchor")), weakness = EnergyType.DARKNESS, resistance = EnergyType.FIGHTING, source = "https://limitlesstcg.com/cards/pt/PBL/39"),
        CardDefinition(CardId("PBL", "5"), "Poltchageist", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 1, basic = true, stage = 0, hp = 30, type = EnergyType.GRASS, retreatCost = 0, ability = "hide-n-sneak", attacks = listOf(AttackDefinition("remaining-pbl-5-0", "Furtive Drop", listOf(EnergyType.COLORLESS), 0, effect = "place-one-counter")), weakness = EnergyType.FIRE, source = "https://limitlesstcg.com/cards/pt/PBL/5"),
        CardDefinition(CardId("PBL", "6"), "Sinistcha", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 1, basic = false, stage = 1, hp = 60, type = EnergyType.GRASS, retreatCost = 1, evolvesFrom = "Poltchageist", ability = "hide-n-sneak", attacks = listOf(AttackDefinition("remaining-pbl-6-0", "Matcha Spin", listOf(EnergyType.COLORLESS), 0, effect = "hide-counter-sweep")), weakness = EnergyType.FIRE, source = "https://limitlesstcg.com/cards/pt/PBL/6"),
        CardDefinition(CardId("SCR", "57"), "Slowpoke", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 1, basic = true, stage = 0, hp = 80, type = EnergyType.PSYCHIC, retreatCost = 2, attacks = listOf(AttackDefinition("remaining-scr-57-0", "Dangle Tail", listOf(EnergyType.COLORLESS), 0, effect = "recover-pokemon-attack"), AttackDefinition("remaining-scr-57-1", "Tackle", listOf(EnergyType.PSYCHIC, EnergyType.COLORLESS), 30)), weakness = EnergyType.DARKNESS, resistance = EnergyType.FIGHTING, source = "https://limitlesstcg.com/cards/pt/SCR/57"),
        CardDefinition(CardId("SCR", "58"), "Slowking", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 1, basic = false, stage = 1, hp = 120, type = EnergyType.PSYCHIC, retreatCost = 3, evolvesFrom = "Slowpoke", attacks = listOf(AttackDefinition("remaining-scr-58-0", "Seek Inspiration", listOf(EnergyType.PSYCHIC, EnergyType.COLORLESS), 0, effect = "slowking-seek"), AttackDefinition("remaining-scr-58-1", "Super Psy Bolt", listOf(EnergyType.PSYCHIC, EnergyType.PSYCHIC, EnergyType.COLORLESS), 120)), weakness = EnergyType.DARKNESS, resistance = EnergyType.FIGHTING, source = "https://limitlesstcg.com/cards/pt/SCR/58"),
        CardDefinition(CardId("SFA", "47"), "Kyurem", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 1, basic = true, stage = 0, hp = 130, type = EnergyType.DRAGON, retreatCost = 2, ability = "plasma-bane", attacks = listOf(AttackDefinition("remaining-sfa-47-0", "Trifrost", listOf(EnergyType.WATER, EnergyType.WATER, EnergyType.METAL, EnergyType.METAL, EnergyType.COLORLESS), 0, effect = "trifrost")), source = "https://limitlesstcg.com/cards/pt/SFA/47"),
        CardDefinition(CardId("SFA", "54"), "Academy at Night", CardCategory.TRAINER, copyLimit = 4, validated = true, effect = "academy-night", trainerKind = "Stadium", supporter = false, source = "https://limitlesstcg.com/cards/pt/SFA/54"),
        CardDefinition(CardId("TEF", "147"), "Explorer's Guidance", CardCategory.TRAINER, copyLimit = 4, validated = true, effect = "explorers-guidance", trainerKind = "Supporter", supporter = true, source = "https://limitlesstcg.com/cards/pt/TEF/147"),
        CardDefinition(CardId("TWM", "166"), "Boomerang Energy", CardCategory.ENERGY, copyLimit = 4, validated = true, effect = "boomerang-energy", energyType = EnergyType.COLORLESS, source = "https://limitlesstcg.com/cards/pt/TWM/166"),
        CardDefinition(CardId("TWM", "167"), "Legacy Energy", CardCategory.ENERGY, copyLimit = 1, validated = true, effect = "legacy-energy", energyType = EnergyType.COLORLESS, aceSpec = true, source = "https://limitlesstcg.com/cards/pt/TWM/167"),
    )
    val aliases = mapOf(
        "30C:66" to setOf("Mew ex"),
        "CRI:61" to setOf("Metagross"),
        "DRI:78" to setOf("Zeraora"),
        "PBL:33" to setOf("Shuppet"),
        "PBL:34" to setOf("Banette"),
        "PBL:39" to setOf("Dhelmise"),
        "PBL:5" to setOf("Poltchageist"),
        "PBL:6" to setOf("Sinistcha"),
        "SCR:57" to setOf("Slowpoke"),
        "SCR:58" to setOf("Slowking"),
        "SFA:47" to setOf("Kyurem"),
        "SFA:54" to setOf("Academia à Noite", "Academy at Night"),
        "TEF:147" to setOf("Explorer's Guidance", "Liderança do Explorador"),
        "TWM:166" to setOf("Boomerang Energy", "Energia Bumerangue"),
        "TWM:167" to setOf("Energia Legado", "Legacy Energy"),
    )
}
