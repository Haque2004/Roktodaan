package com.example.roktodaan.activities

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.roktodaan.BuildConfig
import com.example.roktodaan.R
import com.example.roktodaan.databinding.ActivityAiAssistantBinding
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.Content
import com.google.ai.client.generativeai.type.TextPart
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.launch

class AiAssistantActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiAssistantBinding
    private var generativeModel: GenerativeModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAiAssistantBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initializeGemini()

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnSend.setOnClickListener {
            val question = binding.etQuestion.text.toString().trim()

            if (question.isEmpty()) {
                Toast.makeText(this, getString(R.string.enter_question), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (generativeModel == null) {
                Toast.makeText(this, getString(R.string.ai_not_initialized), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            askAi(question)
        }
    }

    private fun initializeGemini() {
        try {
            val apiKey = BuildConfig.GEMINI_API_KEY

            if (apiKey.isBlank() || apiKey.contains("REPLACE")) {
                binding.tvAiResponse.text = getString(R.string.api_key_error)
                Log.e("AiAssistant", "Invalid API Key")
                return
            }

            generativeModel = GenerativeModel(
                modelName = "gemini-2.5-flash-lite",
                apiKey = apiKey,
                generationConfig = generationConfig {
                    temperature = 0.7f
                    topK = 32
                    topP = 0.95f
                    maxOutputTokens = 2048
                }

            )
        } catch (e: Exception) {
            Log.e("AiAssistant", "Initialization Error", e)
            binding.tvAiResponse.text = getString(R.string.ai_init_failed, e.message ?: "Unknown error")
        }
    }

    private fun askAi(prompt: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnSend.isEnabled = false
        binding.tvAiResponse.text = getString(R.string.thinking)
        binding.etQuestion.text?.clear()

        lifecycleScope.launch {
            try {
                val fullPrompt = """
                    You are an AI medical assistant for Roktodaan, a blood donation application.
                    Provide short, safe, helpful answers related to:
                    - blood donation
                    - donor health
                    - emergency blood requests
                    
                    User question: $prompt
                """.trimIndent()

                val response = generativeModel?.generateContent(
                    Content(parts = listOf(TextPart(fullPrompt)))
                )

                val aiText = response?.text?.trim()

                binding.tvAiResponse.text = if (!aiText.isNullOrEmpty()) {
                    aiText
                } else {
                    getString(R.string.no_response)
                }
            } catch (e: Exception) {
                Log.e("AiAssistant", "AI Error", e)
                val errorMessage = e.localizedMessage ?: getString(R.string.unknown_error)
                
                when {
                    errorMessage.contains("404", ignoreCase = true) -> {
                        binding.tvAiResponse.text = getString(R.string.error_404_message)
                    }
                    errorMessage.contains("quota", ignoreCase = true) -> {
                        binding.tvAiResponse.text = getString(R.string.quota_error)
                    }
                    else -> {
                        binding.tvAiResponse.text = getString(R.string.ai_error_prefix, errorMessage)
                    }
                }
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.btnSend.isEnabled = true
            }
        }
    }
}