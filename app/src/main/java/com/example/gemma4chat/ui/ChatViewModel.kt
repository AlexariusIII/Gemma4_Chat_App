package com.example.gemma4chat.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gemma4chat.Message
import com.example.gemma4chat.ai.LlmService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val llmService = LlmService(application)
    
    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages.asStateFlow()

    private val _isInitializing = MutableStateFlow(true)
    val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _initializationError = MutableStateFlow<String?>(null)
    val initializationError: StateFlow<String?> = _initializationError.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                llmService.initialize()
            } catch (e: Exception) {
                _initializationError.value = "Failed to load Model: ${e.message}"
                e.printStackTrace()
            } finally {
                _isInitializing.value = false
            }
        }
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return

        val userMessage = Message(text, isFromUser = true)
        _messages.value = _messages.value + userMessage
        _isSending.value = true

        viewModelScope.launch {
            try {
                val responseFlow = llmService.sendMessage(text)
                if (responseFlow != null) {
                    var modelText = ""
                    val modelMessage = Message("", isFromUser = false)
                    _messages.value = _messages.value + modelMessage
                    
                    responseFlow.collect { chunk ->
                        modelText += chunk
                        _messages.value = _messages.value.dropLast(1) + Message(modelText, isFromUser = false)
                    }
                } else {
                    _messages.value = _messages.value + Message("I'm feeling a bit confused right now, sonny.", isFromUser = false)
                }
            } catch (e: Exception) {
                _messages.value = _messages.value + Message("Sorry, my memory isn't what it used to be. (Error: ${e.message})", isFromUser = false)
            } finally {
                _isSending.value = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        llmService.close()
    }
}
