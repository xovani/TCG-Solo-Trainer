package br.com.solotrainer.desktop

import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/** One complete synthesis and one playback per summary. Ciente invalidates late results. */
internal class PiperNarrator(
    private val folder:Path,
    private val play:(Path,Long,()->Boolean)->Unit,
    private val modelFactory:()->PiperSpeechEngine={PiperModel()}
):AutoCloseable {
    private val generation=AtomicLong()
    private val worker=ThreadPoolExecutor(1,1,0L,TimeUnit.MILLISECONDS,ArrayBlockingQueue(1),
        { task->Thread(task,"piper-faber").apply{isDaemon=true} })
    @Volatile var status="Piper • Faber disponível offline.";private set
    @Volatile private var closed=false
    private var model:PiperSpeechEngine?=null // native access exclusively on this worker
    fun cancel():Long {val id=generation.incrementAndGet();worker.queue.clear();status="Piper • Faber disponível offline.";return id}
    /** Warm the model silently; summaries themselves are never divided into utterances. */
    @Synchronized fun preload() {
        if(closed || model!=null)return
        val id=generation.get()
        worker.queue.clear()
        worker.execute {
            val cancelled={closed || generation.get()!=id}
            try {
                if(!cancelled()) {
                    status="Piper • Faber: carregando voz…"
                    val engine=model ?: modelFactory().also{model=it}
                    engine.generate("Olá.",cancelled)?.let{Files.deleteIfExists(it.file)}
                    if(!cancelled())status="Piper • Faber pronta para narrar."
                }
            }catch(e:Exception){if(!cancelled())status="Não foi possível preparar o Piper: ${e.message}"}
             catch(e:LinkageError){if(!cancelled())status="Runtime Piper indisponível: ${e.message}"}
            finally {if(closed){model?.close();model=null}}
        }
    }
    @Synchronized fun speak(text:String,id:Long) {
        if(closed)return
        worker.queue.clear()
        worker.execute {
            val cancelled={closed || generation.get()!=id}
            var file:Path?=null
            try {
                if(cancelled())return@execute
                val summary=prepareText(text)
                if(summary.isBlank())return@execute
                status="Piper • Faber: preparando resumo completo…"
                val engine=model ?: modelFactory().also{model=it}
                val audio=engine.generate(summary,cancelled) ?: return@execute
                file=audio.file
                if(cancelled())return@execute
                val ready=folder.resolve("voice-$id-0.wav")
                Files.move(audio.file,ready,java.nio.file.StandardCopyOption.REPLACE_EXISTING)
                file=ready
                if(cancelled())return@execute
                status="Piper • Faber: narrando…"
                play(ready,id,cancelled)
                if(!cancelled())status="Piper • Faber pronta para narrar."
            } catch(e:Exception) {if(!cancelled())status="Narração Piper indisponível: ${e.cause?.message ?: e.message}. A partida pode continuar sem voz."}
              catch(e:LinkageError) {if(!cancelled())status="Runtime Piper indisponível: ${e.message}. Nenhuma voz do Windows será usada."}
            finally {
                file?.let{runCatching{Files.deleteIfExists(it)}}
                if(closed){model?.close();model=null}
            }
        }
    }
    @Synchronized override fun close(){
        if(closed)return
        closed=true;cancel()
        worker.execute {model?.close();model=null}
        worker.shutdown()
    }
    companion object {
        fun prepareText(text:String):String {
            require(text.length<=PiperModel.MAX_TEXT_LENGTH){"O resumo excede o limite de ${PiperModel.MAX_TEXT_LENGTH} caracteres para narração."}
            return text.replace(Regex("[\\p{Cc}&&[^\\n\\t]]")," ").trim()
        }
    }
}
