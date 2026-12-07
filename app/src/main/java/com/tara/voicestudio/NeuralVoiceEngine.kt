package com.tara.voicestudio

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.github.csukuangfj.piper.phonemize.piperPhonemizeInitialize
import com.github.csukuangfj.piper.phonemize.piperPhonemizeText
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.getOfflineTtsConfig
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class NeuralVoiceEngine(
    context: Context,
    private val listener: Listener
) {
    interface Listener {
        fun onStatus(message: String)
        fun onAudioReady(file: File)
    }

    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    @Volatile private var engine: OfflineTts? = null
    @Volatile private var ready = false
    private val modelName = "vits-piper-hi_IN-priyamvada-medium"
    private val modelUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-hi_IN-priyamvada-medium-int8.tar.bz2"
    private val modelRoot = File(appContext.filesDir, "tara-voice-models")
    private val audioFile = File(appContext.filesDir, "tara-generated.wav")

    fun isReady(): Boolean = ready

    fun downloadAndPrepare() {
        worker.execute {
            try {
                if (locateModelDir() == null) {
                    postStatus("Hindi voice model download ho raha hai (लगभग 21 MB)…")
                    if (!modelRoot.exists() && !modelRoot.mkdirs()) {
                        throw IllegalStateException("Model folder नहीं बन पाया")
                    }
                    val archive = File(appContext.cacheDir, "$modelName-int8.tar.bz2")
                    download(modelUrl, archive)
                    postStatus("Voice model तैयार किया जा रहा है…")
                    extractSafely(archive, modelRoot)
                    archive.delete()
                }
                val installedModelDir = locateModelDir()
                    ?: throw IllegalStateException("Extracted Hindi model folder नहीं मिली")
                val onnx = installedModelDir.listFiles()?.firstOrNull {
                    it.isFile && it.extension.equals("onnx", true)
                } ?: throw IllegalStateException("Model ONNX file नहीं मिली")

                piperPhonemizeInitialize(appContext)
                val config = getOfflineTtsConfig(
                    modelDir = installedModelDir.absolutePath,
                    modelName = onnx.name,
                    numThreads = 2
                )
                engine = OfflineTts(config = config)
                ready = true
                postStatus("TARA Hindi neural voice तैयार है — अब offline चलेगी")
            } catch (e: Exception) {
                ready = false
                postStatus("Voice setup failed: ${e.message ?: "unknown error"}")
            }
        }
    }

    fun generate(text: String, speed: Float) {
        worker.execute {
            try {
                val active = engine ?: throw IllegalStateException("पहले Hindi voice model डाउनलोड करें")
                postStatus("TARA आवाज़ बना रही है…")
                val voice = active.lang().ifBlank { "hi" }
                val phonemes = piperPhonemizeText(text, voice)
                    ?: throw IllegalStateException("Hindi text phonemize नहीं हो पाया")
                val codepoints = try {
                    Array(phonemes.numSentences) { index -> phonemes.getPhonemes(index) }
                } finally {
                    phonemes.close()
                }
                val config = GenerationConfig(
                    speed = speed.coerceIn(0.6f, 1.6f),
                    phonemeCodepoints = codepoints
                )
                val audio = active.generateWithConfig("", config)
                if (audio.samples.isEmpty() || !audio.save(audioFile.absolutePath)) {
                    throw IllegalStateException("Audio file नहीं बन पाई")
                }
                main.post {
                    listener.onStatus("TARA voice sample तैयार है")
                    listener.onAudioReady(audioFile)
                }
            } catch (e: Exception) {
                postStatus("Voice generation failed: ${e.message ?: "unknown error"}")
            }
        }
    }

    private fun locateModelDir(): File? =
        modelRoot.walkTopDown().firstOrNull { directory ->
            directory.isDirectory &&
                File(directory, "tokens.txt").isFile &&
                directory.listFiles()?.any { it.isFile && it.extension.equals("onnx", true) } == true
        }

    private fun download(address: String, destination: File) {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 60000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "TARA-Voice-Studio")
        }
        try {
            connection.connect()
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("Model download HTTP ${connection.responseCode}")
            }
            connection.inputStream.use { input ->
                FileOutputStream(destination).use { output -> input.copyTo(output) }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun extractSafely(archive: File, destination: File) {
        val root = destination.canonicalFile
        TarArchiveInputStream(
            BZip2CompressorInputStream(BufferedInputStream(FileInputStream(archive)))
        ).use { tar ->
            var entry = tar.nextTarEntry
            while (entry != null) {
                val out = File(destination, entry.name).canonicalFile
                if (out.path != root.path && !out.path.startsWith(root.path + File.separator)) {
                    throw SecurityException("Invalid model archive path")
                }
                if (entry.isDirectory) {
                    out.mkdirs()
                } else if (entry.isFile && !entry.isSymbolicLink && !entry.isLink) {
                    out.parentFile?.mkdirs()
                    FileOutputStream(out).use { output -> tar.copyTo(output) }
                }
                entry = tar.nextTarEntry
            }
        }
    }

    private fun postStatus(message: String) {
        main.post { listener.onStatus(message) }
    }

    fun close() {
        ready = false
        worker.execute {
            engine?.release()
            engine = null
        }
        worker.shutdown()
    }
}
