package br.com.solotrainer.desktop

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.solotrainer.domain.*

/** Preserve library ordering and the user's saved identity/name for an identical preset. */
internal fun availableDecks(native:List<Deck>,custom:List<Deck>):List<Deck> =
    (native.map{preset->custom.firstOrNull{DeckLibrary.fingerprint(it)==DeckLibrary.fingerprint(preset)} ?: preset}+custom)
        .filterNot(DeckLibrary::isRetired).distinctBy(DeckLibrary::fingerprint)

@Composable internal fun DesktopLibrary(m:DesktopMatch,custom:List<Deck>,enabled:Boolean,onCard:(CardId)->Unit,onKnowledge:()->Unit,onImport:()->Unit) {
    val decks=availableDecks(m.library.decks,custom)
    var deck by remember{mutableStateOf(decks.first())};var preview by remember(deck.id){mutableStateOf(deck.entries.first().card.id)}
    var query by remember{mutableStateOf("")}
    Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        Surface(color=tableSurface,shape=RoundedCornerShape(18.dp),modifier=Modifier.width(290.dp).fillMaxHeight()) {
            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text("MEUS DECKS",color=tablePurple,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)
                Text("${decks.size} decks • biblioteca offline",color=Color.LightGray)
                Button(enabled=enabled,onClick=onImport,modifier=Modifier.fillMaxWidth()){Text("Importar deck")}
                OutlinedButton(enabled=enabled,onClick=onKnowledge,modifier=Modifier.fillMaxWidth()){Text("Central de Efeitos")}
                OutlinedTextField(query,{query=it},label={Text("Buscar deck")},singleLine=true,modifier=Modifier.fillMaxWidth())
                LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)){items(decks.filter{it.name.contains(query,true)},key={it.id}){d->
                    Surface(onClick={deck=d},color=if(d.id==deck.id)Color(0xFF49305F) else Color(0xFF191320),shape=RoundedCornerShape(12.dp),border=BorderStroke(1.dp,if(d.id==deck.id)tablePurple else Color(0xFF3D2F4A)),modifier=Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(13.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){Text(d.name,fontWeight=FontWeight.Bold);Text("${d.total} cartas • ${d.entries.size} referências",style=MaterialTheme.typography.labelMedium,color=Color.LightGray)}
                    }
                }}
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            val ready=remember(deck,custom){m.ready(deck)}
            Surface(color=Color(0xFF2D1C40),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){Text(deck.name,color=tablePurple,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.headlineSmall);Text("${deck.total} CARTAS  •  ${deck.entries.size} REFERÊNCIAS",style=MaterialTheme.typography.labelLarge);Text(if(ready)"Pronto para jogar • efeitos suportados" else "Há componentes pendentes; consulte a cobertura antes de jogar",color=if(ready)Color(0xFF8DE1BB) else Color(0xFFFFCC80))}
            }
            LazyColumn(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                CardCategory.entries.filter{category->deck.entries.any{it.card.category==category}}.forEach{category->
                    val rows=deck.entries.filter{it.card.category==category}
                    item{Text(when(category){CardCategory.POKEMON->"POKÉMON";CardCategory.TRAINER->"TREINADORES";CardCategory.ENERGY->"ENERGIAS";else->"OUTRAS"}+" • "+rows.sumOf{it.quantity},color=tablePurple,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=14.dp,bottom=4.dp))}
                    items(rows,key={catalogKey(it.card.id)}){entry->Surface(onClick={preview=entry.card.id},color=if(catalogKey(preview)==catalogKey(entry.card.id))Color(0xFF352342) else tableSurface,shape=RoundedCornerShape(10.dp),modifier=Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Surface(color=Color(0xFF57376E),shape=RoundedCornerShape(8.dp)){Text("${entry.quantity}×",fontWeight=FontWeight.Bold,modifier=Modifier.padding(9.dp))};Column(Modifier.weight(1f)){Text(m.name(entry.card.id),fontWeight=FontWeight.Medium);Text("${entry.card.id.setCode} ${entry.card.id.number}",color=Color.LightGray,style=MaterialTheme.typography.labelSmall)}}
                    }}
                }
            }
        }
        Surface(color=tableSurface,shape=RoundedCornerShape(18.dp),modifier=Modifier.width(300.dp).fillMaxHeight()) {
            Column(Modifier.padding(14.dp).verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){Text("CARTA EM DESTAQUE",color=tablePurple,fontWeight=FontWeight.Bold);Artwork(preview,350){onCard(preview)};Text(m.name(preview),fontWeight=FontWeight.Bold);OutlinedButton(onClick={onCard(preview)}){Text("Ampliar e ver detalhes")}}
        }
    }
}
