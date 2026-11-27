package br.com.solotrainer.domain

/** Exchange with the selected slot, retaining every unrelated bench position. */
fun PlayerBoard.swapActiveWithBench(targetId: String, outgoing: PokemonInPlay? = active): PlayerBoard {
    val index = bench.indexOfFirst { it.instanceId == targetId }
    require(index >= 0) { "O Pokémon escolhido não está no Banco." }
    return copy(active = bench[index], bench = bench.mapIndexedNotNull { i, pokemon ->
        if (i == index) outgoing else pokemon
    })
}
