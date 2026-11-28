package br.com.solotrainer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import android.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.solotrainer.data.CardArtworkRepository
import br.com.solotrainer.data.PreferencesRepository
import br.com.solotrainer.data.LocalTrainerRepository
import br.com.solotrainer.data.KnowledgeRepository
import br.com.solotrainer.data.TrainerDatabase
import br.com.solotrainer.data.CardCatalogRepository
import br.com.solotrainer.data.TcgdexRemote
import br.com.solotrainer.data.RoomCatalogStore
import br.com.solotrainer.data.DeckLibraryInstaller
import br.com.solotrainer.ui.SoloTrainerApp
import br.com.solotrainer.ui.TrainerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.rgb(8, 7, 13)),
        )
        val preferences = PreferencesRepository(applicationContext)
        val factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(TrainerViewModel::class.java))
                val database = TrainerDatabase.get(applicationContext)
                @Suppress("UNCHECKED_CAST")
                return TrainerViewModel(preferences, LocalTrainerRepository(database.dao()), CardCatalogRepository(RoomCatalogStore(database.catalogDao()), TcgdexRemote()),
                    installPresets = { DeckLibraryInstaller.install(applicationContext, database) }, knowledge = KnowledgeRepository(database),
                    cacheArtwork = { refs ->
                        val artwork = CardArtworkRepository.get(applicationContext)
                        var available = 0
                        for (ref in refs) if (artwork.load(ref.id, ref.providerId, 140) != null) available++
                        available
                    }) as T
            }
        }
        setContent {
            val model: TrainerViewModel = viewModel(factory = factory)
            SoloTrainerApp(model)
        }
    }
}
