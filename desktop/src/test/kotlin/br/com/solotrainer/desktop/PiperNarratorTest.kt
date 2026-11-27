package br.com.solotrainer.desktop

import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files
import javax.sound.sampled.AudioSystem

class PiperNarratorTest {
    @Test fun fullSummaryPreservesPortugueseAndNewlinesWithoutChunks() {
        val text="O Pokémon ativo recebeu 200 pontos de dano.\nCompre duas cartas de Prêmio. ".repeat(30).trim()
        assertEquals(text,PiperNarrator.prepareText(text))
        assertEquals("",PiperNarrator.prepareText("  "))
        assertEquals("a".repeat(10000),PiperNarrator.prepareText("a".repeat(10000)))
        assertEquals("texto; $(dado) `ação`",PiperNarrator.prepareText("texto; $(dado) `ação`"))
    }
    @Test fun missingCorruptOrEscapingResourcesFailBeforeLaunchingTheWorker() {
        val directory=Files.createTempDirectory("piper-missing-")
        assertThrows(IllegalStateException::class.java){PiperModel.verify(directory)}
        val required=listOf("pt_BR-faber-medium.onnx","pt_BR-faber-medium.onnx.json","worker.py","runtime/python.exe","runtime/python313.dll")
        val lines=required.map{name->val file=directory.resolve(name);Files.createDirectories(file.parent);Files.writeString(file,"original");
            val digest=java.security.MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)).joinToString(""){"%02x".format(it)};"$digest  $name"}
        Files.writeString(directory.resolve("files.sha256"),lines.joinToString("\n"))
        PiperModel.verify(directory)
        Files.writeString(directory.resolve("worker.py"),"corrompido")
        assertThrows(IllegalStateException::class.java){PiperModel.verify(directory)}
        Files.writeString(directory.resolve("worker.py"),"original")
        Files.writeString(directory.resolve("files.sha256"),lines.joinToString("\n")+"\n"+"0".repeat(64)+"  ../outside.onnx")
        assertThrows(IllegalStateException::class.java){PiperModel.verify(directory)}
    }
    @Test fun portableAndInstalledResourcesTakePrecedenceOverDevelopmentPaths() {
        val previous=System.getProperty("compose.application.resources.dir")
        try{System.setProperty("compose.application.resources.dir","C:/Aplicativo portátil/app/resources")
            assertEquals(java.nio.file.Path.of("C:/Aplicativo portátil/app/resources/piper"),PiperModel.locate())
        }finally{if(previous==null)System.clearProperty("compose.application.resources.dir") else System.setProperty("compose.application.resources.dir",previous)}
    }
    @Test fun actualBundledFaberSynthesizesAudiblePortugueseWithNoInstalledPython() {
        if(!System.getProperty("os.name").startsWith("Windows"))return
        PiperModel().use{model->
            val audio=checkNotNull(model.generate("Sua vez de jogar."){false})
            assertEquals(22050,audio.sampleRate);assertTrue(audio.frames>10000)
            AudioSystem.getAudioInputStream(audio.file.toFile()).use{pcm->
                assertEquals(22050f,pcm.format.sampleRate,0f);assertEquals(1,pcm.format.channels)
                val raw=pcm.readAllBytes();assertTrue(raw.any{it.toInt()!=0})
            }
            assertNull(model.generate("Não deve falar."){true})
        }
    }
    @Test fun cancellationBeforeSynthesisDoesNotStartModelOrDeliverAudio() {
        val folder=Files.createTempDirectory("piper-cancel-");var created=false;var played=false
        PiperNarrator(folder,{_,_,_->played=true},{created=true;PiperModel(folder)}).use{narrator->
            val id=narrator.cancel();narrator.cancel();narrator.speak("Não deve falar",id)
            Thread.sleep(200);assertFalse(created);assertFalse(played)
        }
    }
    @Test fun unicodeDirectoriesUseSafeNativeAliasesAndLeaveOriginalFilesIntact() {
        if(!System.getProperty("os.name").startsWith("Windows"))return
        val folder=Files.createTempDirectory("piper-portátil-");val file=folder.resolve("original.txt");Files.writeString(file,"preservado")
        PiperNativePath.open(folder).use{alias->assertTrue(alias.directory.toString().all{it.code in 32..126});assertEquals("preservado",Files.readString(alias.directory.resolve("original.txt")))}
        assertEquals("preservado",Files.readString(file))
    }
    @Test fun deepAsciiDirectoriesAlsoUseShortAliasesForNativePythonImports() {
        if(!System.getProperty("os.name").startsWith("Windows"))return
        val folder=Files.createTempDirectory("piper-deep-").resolve("nested-directory-".repeat(7));Files.createDirectories(folder)
        Files.writeString(folder.resolve("original.txt"),"preservado")
        assertTrue(folder.toString().length>100)
        PiperNativePath.open(folder).use{alias->assertTrue(alias.directory.toString().length<=100);assertEquals("preservado",Files.readString(alias.directory.resolve("original.txt")))}
        assertEquals("preservado",Files.readString(folder.resolve("original.txt")))
    }
    @Test fun audioBridgeContainsNoKokoroOrWindowsSpeechEngine() {
        val script=DesktopGameData.stream("windows-audio.ps1").bufferedReader().use{it.readText()}
        listOf("SAPI","SpVoice","System.Speech","Kokoro","pf_dora").forEach{assertFalse(script.contains(it))}
        assertTrue(script.contains("voiceFile"));assertTrue(script.contains("voiceGeneration"));assertTrue(script.contains("Faber"))
    }
    @Test fun warmModelAcceptsSequentialRequestsWithoutReloadingAndRejectsExcessiveText() {
        if(!System.getProperty("os.name").startsWith("Windows"))return
        PiperModel().use{model->
            val first=checkNotNull(model.generate("Sua vez."){false});val load=model.loadMs
            val summary="O BOT jogou Giovanni da Equipe Rocket e preparou seu atacante. ".repeat(24)
            assertTrue(summary.length>1024)
            val second=checkNotNull(model.generate(summary){false})
            assertNotEquals(first.file,second.file);assertEquals(load,model.loadMs)
            assertTrue(second.frames>0);assertTrue(second.synthesisMs<60000)
            assertThrows(IllegalArgumentException::class.java){model.generate("x".repeat(PiperModel.MAX_TEXT_LENGTH+1)){false}}
        }
    }
    @Test fun cancellingNativeSynthesisStopsTheProcessAndTheNextUtteranceRecovers() {
        if(!System.getProperty("os.name").startsWith("Windows"))return
        val pool=java.util.concurrent.Executors.newSingleThreadExecutor()
        try{PiperModel().use{model->
            checkNotNull(model.generate("Olá."){false})
            val cancelled=java.util.concurrent.atomic.AtomicBoolean(false)
            val pending=pool.submit<PiperSpeech?>{model.generate("O Pokémon ativo recebeu duzentos pontos de dano. ".repeat(10)){cancelled.get()}}
            Thread.sleep(100);cancelled.set(true)
            assertNull(pending.get(5,java.util.concurrent.TimeUnit.SECONDS))
            assertTrue(checkNotNull(model.generate("Sua vez."){false}).frames>0)
        }}finally{pool.shutdownNow()}
    }
}
