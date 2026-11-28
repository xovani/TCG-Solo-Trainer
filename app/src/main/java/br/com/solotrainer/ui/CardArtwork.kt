package br.com.solotrainer.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.solotrainer.data.CardArtworkRepository
import br.com.solotrainer.domain.*

internal val LocalArtworkProvider = staticCompositionLocalOf<(CardId) -> String?> { { null } }

@Composable
internal fun CardArtwork(id: CardId, active: Boolean, height: Dp = if (active) 160.dp else 104.dp,
    pokemon: PokemonInPlay? = null, state: GameState? = null) {
    if (id.setCode == "DEMO") return
    val context = LocalContext.current
    val repository = remember(context.applicationContext) { CardArtworkRepository.get(context) }
    val provider = LocalArtworkProvider.current(id)
    val name = LocalCardNames.current(id)
    var zoom by remember(id) { mutableStateOf(false) }
    var image by remember(id) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(id) { mutableStateOf(true) }
    LaunchedEffect(id, provider, active) { image = repository.load(id, provider, if (active) 300 else 140); loading = false }
    Box(Modifier.fillMaxWidth().height(height)
        .testTag(pokemon?.let{"pokemon-art-${it.instanceId}"} ?: "card-art-${catalogKey(id)}")
        .clickable(onClickLabel="Ampliar $name"){zoom=true}, contentAlignment = Alignment.Center) {
        image?.let { bitmap -> Image(bitmap.asImageBitmap(), "Imagem de $name. Toque para ampliar.",
            modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.small), contentScale = ContentScale.Fit) }
            ?: if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Imagem PT indisponível", style = MaterialTheme.typography.labelSmall)
    }
    if (zoom) Dialog(onDismissRequest = { zoom = false },properties=DialogProperties(usePlatformDefaultWidth=false)) {
        var full by remember(id) { mutableStateOf(image) }
        LaunchedEffect(id) { full = repository.load(id, provider, 600) ?: image }
        val attached=pokemon?.takeIf{it.cardId==id && state!=null}
        Surface(shape = MaterialTheme.shapes.large,modifier=Modifier.widthIn(max=1200.dp).fillMaxWidth(0.96f).fillMaxHeight(0.94f)
            .testTag("card-zoom-${catalogKey(id)}")) {
            Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if(attached!=null) {
                    Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        ZoomArtwork(full,name,Modifier.weight(1.65f).fillMaxHeight().testTag("zoom-main-art"))
                        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).testTag("zoom-side-info")) {
                            PokemonInPlayDetails(requireNotNull(state),attached)
                        }
                    }
                } else {
                    Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    ZoomArtwork(full,name,Modifier.weight(1f).fillMaxWidth().testTag("zoom-main-art"))
                }
                TextButton(onClick = { zoom = false }, modifier = Modifier.fillMaxWidth()) { Text("Fechar") }
            }
        }
    }
}

@Composable private fun ZoomArtwork(bitmap:Bitmap?,name:String,modifier:Modifier) {
    Box(modifier,contentAlignment=Alignment.Center) {
        bitmap?.let{Image(it.asImageBitmap(),"Carta $name em português",Modifier.fillMaxSize(),contentScale=ContentScale.Fit)}
            ?: Text("Imagem PT indisponível",style=MaterialTheme.typography.labelSmall)
    }
}
