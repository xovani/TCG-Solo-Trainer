package br.com.solotrainer.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.Dialog
import br.com.solotrainer.data.CardArtworkRepository
import br.com.solotrainer.domain.CardId

internal val LocalArtworkProvider = staticCompositionLocalOf<(CardId) -> String?> { { null } }

@Composable
internal fun CardArtwork(id: CardId, active: Boolean, height: Dp = if (active) 160.dp else 104.dp) {
    if (id.setCode == "DEMO") return
    val context = LocalContext.current
    val repository = remember(context.applicationContext) { CardArtworkRepository.get(context) }
    val provider = LocalArtworkProvider.current(id)
    val name = LocalCardNames.current(id)
    var zoom by remember(id) { mutableStateOf(false) }
    var image by remember(id) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(id) { mutableStateOf(true) }
    LaunchedEffect(id, provider, active) { image = repository.load(id, provider, if (active) 300 else 140); loading = false }
    Box(Modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
        image?.let { bitmap -> Image(bitmap.asImageBitmap(), "Imagem de $name. Toque para ampliar.",
            modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.small).clickable(onClickLabel = "Ampliar $name") { zoom = true }, contentScale = ContentScale.Fit) }
            ?: if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Imagem PT indisponível", style = MaterialTheme.typography.labelSmall)
    }
    if (zoom) Dialog(onDismissRequest = { zoom = false }) {
        var full by remember(id) { mutableStateOf(image) }
        LaunchedEffect(id) { full = repository.load(id, provider, 600) ?: image }
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().fillMaxHeight(0.9f).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                full?.let { Image(it.asImageBitmap(), "Carta $name em português", Modifier.weight(1f).fillMaxWidth(), contentScale = ContentScale.Fit) }
                TextButton(onClick = { zoom = false }, modifier = Modifier.fillMaxWidth()) { Text("Fechar") }
            }
        }
    }
}
