package br.com.solotrainer.domain

/** Exact printings in Gustavo's list; executable effects are the existing native handlers. */
object RocketGustavoCatalog {
    val cards=listOf(
        CardDefinition(CardId("PRE","102"),"Bug Catching Set",CardCategory.TRAINER,copyLimit=4,validated=true,effect="bug-set",trainerKind="Item",source="https://limitlesstcg.com/cards/PRE/102"),
        CardDefinition(CardId("MEG","173"),"Night Stretcher",CardCategory.TRAINER,copyLimit=4,validated=true,effect="stretcher",trainerKind="Item",source="https://limitlesstcg.com/cards/MEG/173"),
        CardDefinition(CardId("PRE","117"),"Maximum Belt",CardCategory.TRAINER,copyLimit=4,validated=true,effect="maximum-belt",trainerKind="Tool",aceSpec=true,source="https://limitlesstcg.com/cards/PRE/117"),
        CardDefinition(CardId("MEE","1"),"Basic Grass Energy",CardCategory.ENERGY,copyLimit=60,validated=true,energyType=EnergyType.GRASS,source="https://limitlesstcg.com/cards/MEE/1")
    )
    val aliases=mapOf(
        "PRE:102" to setOf("Bug Catching Set","Kit Caça-inseto"),
        "MEG:173" to setOf("Night Stretcher","Maca Noturna"),
        "PRE:117" to setOf("Maximum Belt","Cinturão Máximo"),
        "MEE:1" to setOf("Basic Grass Energy","Basic {G} Energy","Grass Energy","Energia Planta","Energia de Planta","Energia de Grama")
    )
}
