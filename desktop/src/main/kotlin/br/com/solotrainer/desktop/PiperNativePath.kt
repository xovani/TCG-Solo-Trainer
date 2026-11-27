package br.com.solotrainer.desktop

import kotlinx.serialization.json.*
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

/** eSpeak requires ASCII paths on Windows; a local alias preserves portable Unicode folders. */
internal class PiperNativePath private constructor(val directory:Path,private val owned:Path?):AutoCloseable {
    override fun close(){
        owned?.let { root->
            // Delete only our junction entry and its empty parent; NEVER traverse the target.
            runCatching{Files.deleteIfExists(root.resolve("model"));Files.deleteIfExists(root)}
        }
    }
    companion object {
        fun open(source:Path):PiperNativePath {
            val absolute=source.toAbsolutePath().normalize()
            if(absolute.toString().length<=100 && absolute.toString().all{it.code in 32..126})return PiperNativePath(absolute,null)
            check(System.getProperty("os.name").startsWith("Windows")){"Caminho nativo Piper incompatível."}
            val helper=Files.createTempDirectory("solo-piper-path-")
            try {
                val script=helper.resolve("path.ps1");val result=helper.resolve("path.json")
                DesktopGameData.stream("piper-native-path.ps1").use{Files.copy(it,script)}
                val process=ProcessBuilder("powershell.exe","-NoProfile","-NonInteractive","-WindowStyle","Hidden","-ExecutionPolicy","Bypass","-File",script.toString())
                    .apply {environment()["SOLO_PIPER_SOURCE"]=absolute.toString();environment()["SOLO_PIPER_RESULT"]=result.toString()}
                    .redirectErrorStream(true).redirectOutput(helper.resolve("log.txt").toFile()).start()
                if(!process.waitFor(15,TimeUnit.SECONDS)){process.destroy();error("Tempo excedido ao preparar os arquivos Piper.")}
                check(process.exitValue()==0 && Files.isRegularFile(result)){"Não foi possível preparar o Piper nesta pasta: "+Files.readString(helper.resolve("log.txt")).take(400)}
                val data=Json.parseToJsonElement(Files.readString(result)).jsonObject
                val path=Path.of(data.getValue("path").jsonPrimitive.content)
                val root=data.getValue("owned").jsonPrimitive.content.takeIf{it.isNotEmpty()}?.let(Path::of)
                check(path.toString().length<=100 && path.toString().all{it.code in 32..126} && Files.isDirectory(path)){"Caminho nativo Piper inválido."}
                return PiperNativePath(path,root)
            }finally{Files.walk(helper).use{paths->paths.sorted(Comparator.reverseOrder()).forEach{Files.deleteIfExists(it)}}}
        }
    }
}

