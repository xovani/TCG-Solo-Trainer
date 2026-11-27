package br.com.solotrainer.ui

import android.app.Activity
import android.content.*
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import br.com.solotrainer.domain.effects.EffectPackageLimits
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver
import java.io.File
import java.util.UUID
import javax.xml.parsers.DocumentBuilderFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], manifest = Config.NONE)
class EffectAndroidFilesTest {
    private val root get() = generateSequence(File(System.getProperty("user.dir")!!)) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }
    @Test fun `native clipboard keeps exact prompt and ChatGPT opens externally with no payload`() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val prompt = "Texto público\n{\"reference\":\"exact\"}"
        EffectAndroidFiles.copyPrompt(activity, prompt)
        assertEquals(prompt, EffectAndroidFiles.clipboard(activity))
        EffectAndroidFiles.openChatGPT(activity)
        val intent = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, intent.action); assertEquals("https://chatgpt.com/", intent.dataString)
        assertNull(intent.extras)
        activity.finish()
    }
    @Test fun `SAF uses only explicitly selected content URIs and limits input bytes`() = runBlocking {
        val context = RuntimeEnvironment.getApplication() as Context
        val folder = File(root, "app/build/isolated-saf/${UUID.randomUUID()}").also { it.mkdirs() }
        val file = File(folder, "document.json").also { it.writeText("{\"public\":true}") }
        val provider = object : ContentProvider() {
            override fun onCreate() = true
            override fun getType(uri: Uri) = "application/json"
            override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
            override fun insert(uri: Uri, values: ContentValues?): Uri? = null
            override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
            override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
            override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor = ParcelFileDescriptor.open(file,
                if (mode.startsWith("w")) ParcelFileDescriptor.MODE_WRITE_ONLY or ParcelFileDescriptor.MODE_TRUNCATE else ParcelFileDescriptor.MODE_READ_ONLY)
        }
        provider.attachInfo(context, ProviderInfo().apply { authority = "isolated.saf"; exported = false })
        ShadowContentResolver.registerProviderInternal("isolated.saf", provider)
        val uri = Uri.parse("content://isolated.saf/document")
        assertEquals("{\"public\":true}", EffectAndroidFiles.read(context, uri).toString(Charsets.UTF_8))
        EffectAndroidFiles.write(context, uri, "saved".toByteArray())
        assertEquals("saved", file.readText())
        file.writeBytes(ByteArray(EffectPackageLimits.MAX_BYTES + 1))
        try { EffectAndroidFiles.read(context, uri); fail("Deveria limitar a leitura") } catch (_: IllegalArgumentException) { }
        try { EffectAndroidFiles.read(context, Uri.fromFile(file)); fail("Não deve abrir file://") } catch (_: IllegalArgumentException) { }
    }
    @Test fun `sharing configuration is non exported read grant with only a dedicated cache path and no storage permission`() {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val manifest = factory.newDocumentBuilder().parse(File(root, "app/src/main/AndroidManifest.xml"))
        val android = "http://schemas.android.com/apk/res/android"
        val providers = manifest.getElementsByTagName("provider")
        assertEquals(1, providers.length)
        val provider = providers.item(0) as org.w3c.dom.Element
        assertEquals("false", provider.getAttributeNS(android, "exported")); assertEquals("true", provider.getAttributeNS(android, "grantUriPermissions"))
        assertEquals("androidx.core.content.FileProvider", provider.getAttributeNS(android, "name"))
        val permissions = manifest.getElementsByTagName("uses-permission")
        for (i in 0 until permissions.length) {
            val name = (permissions.item(i) as org.w3c.dom.Element).getAttributeNS(android, "name")
            assertFalse(name.contains("STORAGE")); assertFalse(name.contains("MANAGE_EXTERNAL"))
        }
        val paths = factory.newDocumentBuilder().parse(File(root, "app/src/main/res/xml/knowledge_file_paths.xml"))
        assertEquals(0, paths.getElementsByTagName("root-path").length); assertEquals(0, paths.getElementsByTagName("files-path").length)
        val cache = paths.getElementsByTagName("cache-path"); assertEquals(1, cache.length)
        assertEquals("knowledge-share/", (cache.item(0) as org.w3c.dom.Element).getAttribute("path"))
    }
}
