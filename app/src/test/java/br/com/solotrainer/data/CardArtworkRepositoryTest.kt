package br.com.solotrainer.data

import android.content.Context
import android.graphics.BitmapFactory
import br.com.solotrainer.domain.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28],manifest=Config.NONE)
class CardArtworkRepositoryTest {
    private fun bytes(path:String)=javaClass.getResourceAsStream("/$path")!!.use{it.readBytes()}
    private val index get()=Json.parseToJsonElement(bytes("card-images/index.json").toString(Charsets.UTF_8)).jsonObject
    @Test fun `all bundled printings have valid Portuguese artwork offline`() {
        val library=DeckLibrary.load{bytes(it).toString(Charsets.UTF_8)}
        assertEquals(library.references.map{catalogKey(it.id)}.toSet(),index.keys)
        assertEquals(230,index.size)
        index.forEach{(key,value)->
            val entry=value.jsonObject;assertEquals("pt",entry.getValue("language").jsonPrimitive.content)
            val path=entry.getValue("asset").jsonPrimitive.content
            assertTrue(path.startsWith("card-images/pt/"));assertFalse(path.contains(".."))
            val raw=bytes(path);assertEquals(key,entry.getValue("bytes").jsonPrimitive.int,raw.size)
            val bitmap=BitmapFactory.decodeByteArray(raw,0,raw.size)
            assertNotNull(key,bitmap);assertTrue(key,bitmap.width>0 && bitmap.height>0) // Shadow gráfico não reproduz dimensões WebP; auditoria Pillow verifica as dimensões reais.
            val url=java.net.URI(entry.getValue("url").jsonPrimitive.content)
            assertEquals("https",url.scheme);assertTrue(url.path.contains("/pt/") || url.path.contains("_PT_"))
            bitmap.recycle()
        }
    }
    @Test fun `repository loads assets without provider network and survives new repository`()=runBlocking {
        val context=RuntimeEnvironment.getApplication() as Context
        val repo=CardArtworkRepository(context)
        val card=CardId("TWM","130")
        val active=repo.load(card,null,300);assertNotNull(active)
        assertSame(active,repo.load(card,null,300))
        val bench=repo.load(card,null,140);assertNotNull(bench);assertTrue(bench!!.width<=active!!.width)
        assertNotNull(CardArtworkRepository(context).load(card,null,300))
    }
    @Test fun `missing printing has safe empty image without affecting game state`()=runBlocking {
        val repo=CardArtworkRepository(RuntimeEnvironment.getApplication() as Context)
        assertNull(repo.load(CardId("UNKNOWN","999"),null,140))
    }
}
