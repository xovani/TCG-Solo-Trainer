package br.com.solotrainer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

/** Compact per-energy-type counters. Counts attached cards, not virtual units of special energy. */
@Composable
internal fun EnergyTypeBadges(state: GameState, pokemon: PokemonInPlay) {
    val byType = pokemon.energies.groupingBy { energy ->
        state.cardLookup.find(energy.cardId)?.energyType ?: RulesSupport.energyType(energy, state.cardLookup)
    }.eachCount()
    if (pokemon.energies.isEmpty()) {
        Text("Sem Energia", style = MaterialTheme.typography.labelSmall)
        return
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(21.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically) {
        byType.entries.sortedBy { it.key?.ordinal ?: Int.MAX_VALUE }.forEach { (type, count) ->
            val (symbol, color, label) = energyBadge(type)
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics { contentDescription = "$count Energia(s) $label" }) {
                Box(Modifier.size(15.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
                    Text(symbol, style = MaterialTheme.typography.labelSmall,
                        color = if (type == EnergyType.LIGHTNING || type == EnergyType.COLORLESS) Color.Black else Color.White)
                }
                Text(count.toString(), style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 2.dp))
            }
        }
        if (pokemon.tool != null) Text("🧰", style = MaterialTheme.typography.labelSmall)
    }
}

private fun energyBadge(type: EnergyType?): Triple<String, Color, String> = when(type) {
    EnergyType.GRASS -> Triple("♣", Color(0xFF2E7D32), "Planta")
    EnergyType.FIRE -> Triple("✦", Color(0xFFE65100), "Fogo")
    EnergyType.WATER -> Triple("≈", Color(0xFF1565C0), "Água")
    EnergyType.LIGHTNING -> Triple("ϟ", Color(0xFFFDD835), "Elétrica")
    EnergyType.PSYCHIC -> Triple("◉", Color(0xFF8E24AA), "Psíquica")
    EnergyType.FIGHTING -> Triple("✊", Color(0xFFA45E36), "Lutador")
    EnergyType.DARKNESS -> Triple("☾", Color(0xFF37474F), "Sombria")
    EnergyType.METAL -> Triple("⚙", Color(0xFF607D8B), "Metálica")
    EnergyType.FAIRY -> Triple("✿", Color(0xFFEC407A), "Fada")
    EnergyType.COLORLESS -> Triple("◇", Color(0xFFCFD8DC), "Incolor")
    EnergyType.DRAGON -> Triple("◈", Color(0xFF9E7A25), "Dragão")
    null -> Triple("?", Color(0xFF757575), "Especial / não identificada")
}
