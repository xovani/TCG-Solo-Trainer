package br.com.solotrainer.desktop

import kotlinx.serialization.json.*
import java.io.BufferedReader
import java.io.BufferedWriter
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

internal data class PiperSpeech(val file:Path,val frames:Long,val sampleRate:Int,val synthesisMs:Long)

internal interface PiperSpeechEngine:AutoCloseable {
    fun generate(text:String,cancelled:()->Boolean):PiperSpeech?
}

/** Official Piper in a bundled, isolated runtime. Persistent worker keeps the Faber model loaded. */
internal class PiperModel(private val directory:Path=locate()):PiperSpeechEngine {
    private val temporary=Files.createTempDirectory("solo-piper-model-")
    private var alias:PiperNativePath?=null
    private var process:Process?=null
    private var input:BufferedWriter?=null
    private var output:BufferedReader?=null
    private var verified=false
    private var requestId=0L
    var loadMs=0L;private set
    private fun response(cancelled:()->Boolean,seconds:Long):JsonObject? {
        val deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(seconds)
        while(System.nanoTime()<deadline) {
            if(cancelled()){stopRuntime();return null}
            if(output?.ready()==true){
                val line=output!!.readLine() ?: error("O processo Piper foi encerrado.")
                check(line.length<=8192){"Resposta Piper excede o limite."}
                return Json.parseToJsonElement(line).jsonObject
            }
            if(process?.isAlive!=true)error("Piper não iniciou: "+runCatching{Files.readString(temporary.resolve("worker.log")).takeLast(1000)}.getOrDefault("processo encerrado"))
            Thread.sleep(30)
        }
        stopRuntime();error("Tempo excedido ao preparar a narração Piper.")
    }
    private fun prepare(cancelled:()->Boolean):Boolean {
        if(process?.isAlive==true)return true
        if(cancelled())return false
        if(!verified){verify(directory);verified=true}
        val base=(alias ?: PiperNativePath.open(directory).also{alias=it}).directory
        val child=ProcessBuilder(base.resolve("runtime/python.exe").toString(),"-I","-B","-X","utf8","-u",base.resolve("worker.py").toString(),temporary.toString())
            .directory(temporary.toFile()).redirectError(temporary.resolve("worker.log").toFile()).start()
        process=child;input=child.outputWriter(Charsets.UTF_8);output=child.inputReader(Charsets.UTF_8)
        val ready=response(cancelled,60) ?: return false
        check(ready["ready"]?.jsonPrimitive?.booleanOrNull==true && ready["voice"]?.jsonPrimitive?.content=="Faber"){"O Piper não carregou a voz Faber."}
        check(ready["maxTextLength"]?.jsonPrimitive?.intOrNull==MAX_TEXT_LENGTH){"O runtime Piper não é compatível com a narração completa."}
        loadMs=ready["loadMs"]?.jsonPrimitive?.longOrNull ?: 0L
        return true
    }
    override fun generate(text:String,cancelled:()->Boolean):PiperSpeech? {
        require(text.isNotBlank() && text.length<=MAX_TEXT_LENGTH)
        if(!prepare(cancelled) || cancelled())return null
        val id=++requestId;val name="synthesis-$id.wav";val file=temporary.resolve(name)
        val request=buildJsonObject{put("id",id);put("text",text);put("file",name)}
        input!!.apply{write(request.toString());newLine();flush()}
        val result=response(cancelled,minOf(1800L,90L+text.length/40L)) ?: return null
        check(result["id"]?.jsonPrimitive?.longOrNull==id){"Resposta Piper fora de sequência."}
        check(result["ok"]?.jsonPrimitive?.booleanOrNull==true){result["error"]?.jsonPrimitive?.content ?: "Falha ao sintetizar a voz Piper."}
        check(result["file"]?.jsonPrimitive?.content==name && Files.isRegularFile(file)){"Arquivo de narração inválido."}
        if(cancelled()){Files.deleteIfExists(file);return null}
        return PiperSpeech(file,result.getValue("frames").jsonPrimitive.long,result.getValue("sampleRate").jsonPrimitive.int,result.getValue("synthesisMs").jsonPrimitive.long)
    }
    private fun stopRuntime() {
        process?.let{child->if(child.isAlive){child.destroy();if(!child.waitFor(1,TimeUnit.SECONDS)){child.destroyForcibly();child.waitFor(2,TimeUnit.SECONDS)}}}
        runCatching{input?.close()};runCatching{output?.close()}
        input=null;output=null;process=null
        Files.newDirectoryStream(temporary,"synthesis-*").use{files->files.forEach{runCatching{Files.deleteIfExists(it)}}}
    }
    override fun close(){
        stopRuntime();alias?.close();alias=null
        runCatching{Files.walk(temporary).use{paths->paths.sorted(Comparator.reverseOrder()).forEach{Files.deleteIfExists(it)}}}
    }
    companion object {
        const val MAX_TEXT_LENGTH=120000
        const val MODEL_FOLDER="piper"
        fun locate():Path {
            val bundled=System.getProperty("compose.application.resources.dir")
            if(!bundled.isNullOrBlank())return Path.of(bundled).resolve(MODEL_FOLDER)
            return Path.of(System.getProperty("solo.piper.dir") ?: "desktop/piper-resources/common/piper").toAbsolutePath()
        }
        fun verify(directory:Path) {
            val manifest=directory.resolve("files.sha256")
            check(Files.isRegularFile(manifest)){"Arquivos Piper ausentes. Extraia o ZIP completo ou reinstale o programa."}
            val lines=Files.readAllLines(manifest).filter{it.isNotBlank()}
            val names=lines.map{it.substringAfter("  ","")}.toSet()
            check(names.containsAll(listOf("pt_BR-faber-medium.onnx","pt_BR-faber-medium.onnx.json","worker.py","runtime/python.exe","runtime/python313.dll"))){"Manifesto Piper incompleto."}
            lines.forEach{line->
                val fields=line.split("  ",limit=2)
                check(fields.size==2 && fields[0].matches(Regex("[0-9a-f]{64}"))){"Manifesto Piper inválido."}
                val path=directory.resolve(fields[1]).normalize()
                check(path.startsWith(directory.normalize()) && Files.isRegularFile(path)){"Arquivo Piper ausente: ${fields[1]}"}
                val digest=MessageDigest.getInstance("SHA-256")
                Files.newInputStream(path).use{stream->val buffer=ByteArray(65536);while(true){val n=stream.read(buffer);if(n<0)break;digest.update(buffer,0,n)}}
                check(digest.digest().joinToString(""){"%02x".format(it)}==fields[0]){"Arquivo Piper corrompido: ${fields[1]}"}
            }
        }
    }
}
