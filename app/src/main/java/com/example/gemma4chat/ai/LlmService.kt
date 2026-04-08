package com.example.gemma4chat.ai

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.Contents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

class LlmService(private val context: Context) {
    private var engine: Engine? = null
    private var conversation: Conversation? = null
    
    private val modelUrl = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm"
    private val modelFileName = "gemma-4-E2B-it.litertlm"
    
    suspend fun initialize() = withContext(Dispatchers.IO) {
        val modelFile = File(context.filesDir, "models/$modelFileName")
        
        if (!modelFile.exists()) {
            downloadModel(modelFile)
        }
        
        val engineConfig = EngineConfig(
            modelPath = modelFile.absolutePath,
            backend = Backend.CPU(),
            cacheDir = context.cacheDir.path
        )
        
        engine = Engine(engineConfig)
        engine?.initialize()
        
        conversation = engine?.createConversation(
            ConversationConfig(
                systemInstruction = Contents.of("You are a helpful and capable llm.Help the user with all its queries."),
                samplerConfig = SamplerConfig(
                    topK = 40,
                    topP = 0.95,
                    temperature = 0.7
                )
            )
        )
    }

    private fun downloadModel(targetFile: File) {
        targetFile.parentFile?.mkdirs()
        try {
            URL(modelUrl).openStream().use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        } catch (e: java.io.IOException) {
            if (e.message?.contains("ENOSPC") == true || e.message?.contains("No space left") == true) {
                targetFile.delete() // Clean up partial download
                throw java.io.IOException("Not enough disk space to download the model (requires ~2GB).", e)
            }
            throw e
        }
    }
    fun sendMessage(text: String): Flow<String>? {
        // Collect the flow and handle the response correctly
        return conversation?.sendMessageAsync(text)?.map { response ->
            // Option A: If response is an object, use the .text() method
            // Option B: If it's already a string, just return it
            response.toString()
        }
    }

    fun close() {
        conversation?.close()
        engine?.close()
    }
}
