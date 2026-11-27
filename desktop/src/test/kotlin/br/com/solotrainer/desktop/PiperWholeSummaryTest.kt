package br.com.solotrainer.desktop

import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CountDownLatch
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.io.ByteArrayInputStream
import javax.sound.sampled.*
import org.junit.Assert.*
import org.junit.Test

class PiperWholeSummaryTest {
    private class FakeEngine(val folder:Path, val gate:CountDownLatch?=null):PiperSpeechEngine {
        val inputs=CopyOnWriteArrayList<String>()
        val started=CountDownLatch(1)
        val closed=CountDownLatch(1)
        override fun generate(text:String,cancelled:()->Boolean):PiperSpeech {
            inputs+=text
            started.countDown()
            if(inputs.size==1 && gate!=null)check(gate.await(5,TimeUnit.SECONDS))
            val file=folder.resolve("generated-${inputs.size}.wav")
            Files.writeString(file,text)
            return PiperSpeech(file,22050,22050,1)
        }
        override fun close(){closed.countDown()}
    }
    @Test fun wholeSummaryIsSynthesizedExactlyOnceAndPlayedOnlyAfterItIsComplete() {
        val folder=Files.createTempDirectory("piper-whole-")
        val playing=CountDownLatch(1);val release=CountDownLatch(1);val closed=CountDownLatch(1)
        val inputs=CopyOnWriteArrayList<String>();val count=AtomicInteger();val cancelledSeen=AtomicBoolean()
        val native=PiperModel()
        val summary="O Pokémon recebeu dano e pegou duas cartas de Prêmio. ".repeat(35).trim()
        assertTrue(summary.length>1024)
        val engine=object:PiperSpeechEngine {
            override fun generate(text:String,cancelled:()->Boolean):PiperSpeech? {inputs+=text;return native.generate(text,cancelled)}
            override fun close(){native.close();closed.countDown()}
        }
        val narrator=PiperNarrator(folder,{file,_,cancelled->
            AudioSystem.getAudioInputStream(file.toFile()).use{audio->
                assertEquals(22050f,audio.format.sampleRate,0f);assertTrue(audio.frameLength>10000)
            }
            count.incrementAndGet();playing.countDown()
            check(release.await(10,TimeUnit.SECONDS));cancelledSeen.set(cancelled())
        },{engine})
        try {
            narrator.speak(summary,narrator.cancel())
            assertTrue("O resumo inteiro deve produzir um WAV antes de tocar: "+narrator.status,playing.await(150,TimeUnit.SECONDS))
            assertEquals(listOf(summary),inputs.toList());assertEquals(1,count.get())
            narrator.cancel();release.countDown()
        }finally {release.countDown();narrator.close()}
        assertTrue(closed.await(5,TimeUnit.SECONDS));assertTrue(cancelledSeen.get())
    }
    @Test fun cancellationWhilePreparingNeverDeliversLateAudio() {
        val folder=Files.createTempDirectory("piper-cancel-prepare-")
        val gate=CountDownLatch(1);val engine=FakeEngine(folder,gate);val played=AtomicBoolean()
        val narrator=PiperNarrator(folder,{_,_,_->played.set(true)},{engine})
        try {
            narrator.speak("Resumo completo.",narrator.cancel())
            assertTrue(engine.started.await(5,TimeUnit.SECONDS))
            narrator.cancel();gate.countDown()
        }finally {gate.countDown();narrator.close()}
        assertTrue(engine.closed.await(5,TimeUnit.SECONDS))
        assertFalse(played.get())
        Files.list(folder).use{assertEquals(0L,it.count())}
    }
    @Test fun replacingSummaryDiscardsOldPreparedWaveAndPlaysOnlyLatestGeneration() {
        val folder=Files.createTempDirectory("piper-replace-")
        val gate=CountDownLatch(1);val engine=FakeEngine(folder,gate)
        val played=CountDownLatch(1);val texts=CopyOnWriteArrayList<String>()
        val narrator=PiperNarrator(folder,{file,_,_->texts+=Files.readString(file);played.countDown()},{engine})
        try {
            narrator.speak("Primeiro resumo.",narrator.cancel())
            assertTrue(engine.started.await(5,TimeUnit.SECONDS))
            narrator.speak("Novo resumo inteiro.",narrator.cancel());gate.countDown()
            assertTrue(played.await(5,TimeUnit.SECONDS))
            assertEquals(listOf("Primeiro resumo.","Novo resumo inteiro."),engine.inputs.toList())
            assertEquals(listOf("Novo resumo inteiro."),texts.toList())
        }finally {gate.countDown();narrator.close()}
        assertTrue(engine.closed.await(5,TimeUnit.SECONDS))
    }
    @Test fun cancellationDuringPlaybackRemainsVisibleToTheAudioBridge() {
        val folder=Files.createTempDirectory("piper-cancel-play-");val engine=FakeEngine(folder)
        val playing=CountDownLatch(1);val release=CountDownLatch(1);val cancelledSeen=AtomicBoolean()
        val narrator=PiperNarrator(folder,{_,_,cancelled->playing.countDown();check(release.await(5,TimeUnit.SECONDS));cancelledSeen.set(cancelled())},{engine})
        try {
            narrator.speak("Resumo em reprodução.",narrator.cancel())
            assertTrue(playing.await(5,TimeUnit.SECONDS));narrator.cancel();release.countDown()
        }finally {release.countDown();narrator.close()}
        assertTrue(engine.closed.await(5,TimeUnit.SECONDS));assertTrue(cancelledSeen.get())
    }
    @Test fun excessiveTextIsRejectedRatherThanTruncatedAndControlCharactersAreNormalized() {
        assertThrows(IllegalArgumentException::class.java){PiperNarrator.prepareText("x".repeat(PiperModel.MAX_TEXT_LENGTH+1))}
        assertEquals("á".repeat(PiperModel.MAX_TEXT_LENGTH),PiperNarrator.prepareText("á".repeat(PiperModel.MAX_TEXT_LENGTH)))
        assertEquals("Olá. \nBoa jogada.",PiperNarrator.prepareText("Olá.\u0000\nBoa jogada."))
    }
    @Test fun playbackDeadlineUsesTheDurationOfTheEntireWave() {
        val file=Files.createTempFile("piper-long-wave-",".wav")
        val format=AudioFormat(8000f,8,1,false,false)
        AudioInputStream(ByteArrayInputStream(ByteArray(8000*125)),format,8000L*125).use {
            AudioSystem.write(it,AudioFileFormat.Type.WAVE,file.toFile())
        }
        assertEquals(155L,narrationPlaybackTimeoutSeconds(file))
    }
    @Test fun unrecognizedWaveUsesTheExistingMinimumTimeout() {
        val file=Files.createTempFile("piper-invalid-wave-",".wav");Files.writeString(file,"invalid")
        assertEquals(90L,narrationPlaybackTimeoutSeconds(file))
    }
}
