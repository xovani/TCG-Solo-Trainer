package br.com.solotrainer.domain

/** 19 novas impressões, texto e IDs autenticados; pendências não são executadas por aproximação. */
object TwoNewDeckCatalog {
    val cards = listOf(
        CardDefinition(CardId("ASC", "121"), "Koraidon ex", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 2, basic = true, stage = 0, hp = 230, retreatCost = 2, type = EnergyType.FIGHTING, attacks = listOf(AttackDefinition("twodeck-asc-121-0", "Orichalcum Fang", listOf(EnergyType.FIGHTING, EnergyType.COLORLESS), 50, effect = "revenge-ko-120"), AttackDefinition("twodeck-asc-121-1", "Impact Blow", listOf(EnergyType.FIGHTING, EnergyType.FIGHTING, EnergyType.COLORLESS), 200, effect = "cooldown")), weakness = EnergyType.PSYCHIC, source = "https://limitlesstcg.com/cards/pt/ASC/121"),
        CardDefinition(CardId("DLR", "84"), "Mega Rayquaza ex", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 3, basic = true, stage = 0, hp = 280, retreatCost = 2, type = EnergyType.COLORLESS, ability = "rulers-roar", attacks = listOf(AttackDefinition("twodeck-dlr-84-0", "Storm Emerald", listOf(EnergyType.FIRE, EnergyType.LIGHTNING, EnergyType.COLORLESS), 50, effect = "storm-emerald")), weakness = EnergyType.LIGHTNING, resistance = EnergyType.FIGHTING, source = "https://limitlesstcg.com/cards/pt/DLR/84"),
        CardDefinition(CardId("DLR", "88"), "Talonflame ex", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 2, basic = true, stage = 0, hp = 280, retreatCost = 0, type = EnergyType.COLORLESS, ability = "excited-dive", attacks = listOf(AttackDefinition("twodeck-dlr-88-0", "Talon Hunt", listOf(EnergyType.COLORLESS, EnergyType.COLORLESS), 150, effect = "talon-hunt")), weakness = EnergyType.LIGHTNING, resistance = EnergyType.FIGHTING, source = "https://limitlesstcg.com/cards/pt/DLR/88"),
        CardDefinition(CardId("DLR", "90"), "Adventure Lantern", CardCategory.TRAINER, copyLimit = 4, validated = true, effect = "adventure-lantern", trainerKind = "Item", supporter = false, source = "https://limitlesstcg.com/cards/pt/DLR/90"),
        CardDefinition(CardId("DLR", "94"), "Legendary Pyroduct", CardCategory.TRAINER, copyLimit = 4, validated = true, effect = "legendary-pyroduct", trainerKind = "Stadium", supporter = false, source = "https://limitlesstcg.com/cards/pt/DLR/94"),
        CardDefinition(CardId("DLR", "95"), "Legendary Pyroduct", CardCategory.TRAINER, copyLimit = 4, validated = true, effect = "legendary-pyroduct", trainerKind = "Stadium", supporter = false, source = "https://limitlesstcg.com/cards/pt/DLR/95"),
        CardDefinition(CardId("DRI", "39"), "Ethan's Ho-Oh ex", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 2, basic = true, stage = 0, hp = 230, retreatCost = 2, type = EnergyType.FIRE, ability = "golden-flame", attacks = listOf(AttackDefinition("twodeck-dri-39-0", "Shining Feathers", listOf(EnergyType.FIRE, EnergyType.FIRE, EnergyType.FIRE, EnergyType.FIRE), 160, effect = "healing-feathers")), weakness = EnergyType.WATER, source = "https://limitlesstcg.com/cards/pt/DRI/39"),
        CardDefinition(CardId("MEE", "11"), "Basic Water Energy", CardCategory.ENERGY, copyLimit = 60, validated = true, energyType = EnergyType.WATER, source = "https://limitlesstcg.com/cards/pt/MEE/11"),
        CardDefinition(CardId("MEG", "104"), "Mega Kangaskhan ex", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 3, basic = true, stage = 0, hp = 300, retreatCost = 3, type = EnergyType.COLORLESS, ability = "run-errand", attacks = listOf(AttackDefinition("twodeck-meg-104-0", "Rapid-Fire Combo", listOf(EnergyType.COLORLESS, EnergyType.COLORLESS, EnergyType.COLORLESS), 200, effect = "rapid-fire-combo")), weakness = EnergyType.FIGHTING, source = "https://limitlesstcg.com/cards/pt/MEG/104"),
        CardDefinition(CardId("PFL", "14"), "Moltres", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 1, basic = true, stage = 0, hp = 120, retreatCost = 1, type = EnergyType.FIRE, attacks = listOf(AttackDefinition("twodeck-pfl-14-0", "Fighting Wings", listOf(EnergyType.FIRE), 20, effect = "bonus-vs-ex-90")), weakness = EnergyType.WATER, source = "https://limitlesstcg.com/cards/pt/PFL/14"),
        CardDefinition(CardId("SCR", "131"), "Area Zero Underdepths", CardCategory.TRAINER, copyLimit = 4, validated = true, effect = "area-zero", trainerKind = "Stadium", supporter = false, source = "https://limitlesstcg.com/cards/pt/SCR/131"),
        CardDefinition(CardId("SSP", "56"), "Chien-Pao", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 1, basic = true, stage = 0, hp = 120, retreatCost = 1, type = EnergyType.WATER, ability = "snow-sink", attacks = listOf(AttackDefinition("twodeck-ssp-56-0", "Icicle Loop", listOf(EnergyType.WATER, EnergyType.WATER, EnergyType.COLORLESS), 120, effect = "icicle-loop")), weakness = EnergyType.METAL, source = "https://limitlesstcg.com/cards/pt/SSP/56"),
        CardDefinition(CardId("SSP", "76"), "Latias ex", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 2, basic = true, stage = 0, hp = 210, retreatCost = 2, type = EnergyType.PSYCHIC, ability = "skyliner", attacks = listOf(AttackDefinition("twodeck-ssp-76-0", "Eon Blade", listOf(EnergyType.PSYCHIC, EnergyType.PSYCHIC, EnergyType.COLORLESS), 200, effect = "no-attack")), weakness = EnergyType.DARKNESS, resistance = EnergyType.FIGHTING, source = "https://limitlesstcg.com/cards/pt/SSP/76"),
        CardDefinition(CardId("SVI", "176"), "Judge", CardCategory.TRAINER, copyLimit = 4, validated = true, effect = "judge", trainerKind = "Supporter", supporter = true, source = "https://limitlesstcg.com/cards/pt/SVI/176"),
        CardDefinition(CardId("TEF", "145"), "Ciphermaniac's Codebreaking", CardCategory.TRAINER, copyLimit = 4, validated = true, effect = "ciphermaniac", trainerKind = "Supporter", supporter = true, source = "https://limitlesstcg.com/cards/pt/TEF/145"),
        CardDefinition(CardId("TEF", "152"), "Hero's Cape", CardCategory.TRAINER, copyLimit = 4, validated = true, effect = "hero-cape", trainerKind = "Tool", supporter = false, aceSpec = true, source = "https://limitlesstcg.com/cards/pt/TEF/152"),
        CardDefinition(CardId("TEF", "25"), "Iron Leaves ex", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 2, basic = true, stage = 0, hp = 220, retreatCost = 1, type = EnergyType.GRASS, ability = "rapid-vernier", attacks = listOf(AttackDefinition("twodeck-tef-25-0", "Prism Edge", listOf(EnergyType.GRASS, EnergyType.GRASS, EnergyType.COLORLESS), 180, effect = "no-attack")), weakness = EnergyType.FIRE, source = "https://limitlesstcg.com/cards/pt/TEF/25"),
        CardDefinition(CardId("TWM", "25"), "Teal Mask Ogerpon ex", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 2, basic = true, stage = 0, hp = 210, retreatCost = 1, type = EnergyType.GRASS, ability = "teal-dance", tera = true, attacks = listOf(AttackDefinition("twodeck-twm-25-0", "Myriad Leaf Shower", listOf(EnergyType.GRASS, EnergyType.GRASS, EnergyType.GRASS), 30, effect = "myriad-leaf-shower")), weakness = EnergyType.FIRE, source = "https://limitlesstcg.com/cards/pt/TWM/25"),
        CardDefinition(CardId("TWM", "64"), "Wellspring Mask Ogerpon ex", CardCategory.POKEMON, copyLimit = 4, validated = true, prizeValue = 2, basic = true, stage = 0, hp = 210, retreatCost = 1, type = EnergyType.WATER, tera = true, attacks = listOf(AttackDefinition("twodeck-twm-64-0", "Sob", listOf(EnergyType.COLORLESS), 20, effect = "corner"), AttackDefinition("twodeck-twm-64-1", "Torrential Pump", listOf(EnergyType.WATER, EnergyType.COLORLESS, EnergyType.COLORLESS), 100, effect = "return-3-and-snipe")), weakness = EnergyType.LIGHTNING, source = "https://limitlesstcg.com/cards/pt/TWM/64"),
    )
    val aliases = mapOf(
        "ASC:121" to setOf("Koraidon ex"),
        "DLR:84" to setOf("Mega Rayquaza ex"),
        "DLR:88" to setOf("Talonflame ex"),
        "DLR:90" to setOf("Adventure Lantern", "Lanterna de Aventura"),
        "DLR:94" to setOf("Legendary Pyroduct", "Tubo de Lava Lendário"),
        "DLR:95" to setOf("Legendary Pyroduct", "Tubo de Lava Lendário"),
        "DRI:39" to setOf("Ethan's Ho-Oh ex", "Ho-Oh ex do Ethan"),
        "MEE:11" to setOf("Basic Water Energy", "Energia de Água", "Energia Água"),
        "MEG:104" to setOf("Mega Kangaskhan ex"),
        "PFL:14" to setOf("Moltres"),
        "SCR:131" to setOf("Abismo da Área Zero", "Area Zero Underdepths"),
        "SSP:56" to setOf("Chien-Pao"),
        "SSP:76" to setOf("Latias ex"),
        "SVI:176" to setOf("Judge", "Juiz"),
        "TEF:145" to setOf("Ciphermaniac's Codebreaking", "Decodificação da Criptomaníaca"),
        "TEF:152" to setOf("Capa de Herói", "Hero's Cape"),
        "TEF:25" to setOf("Folhas Férreas ex", "Iron Leaves ex"),
        "TWM:25" to setOf("Ogerpon Máscara Turquesa ex", "Teal Mask Ogerpon ex"),
        "TWM:64" to setOf("Ogerpon Máscara Nascente ex", "Wellspring Mask Ogerpon ex"),
    )
}
