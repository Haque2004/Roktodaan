package com.example.roktodaan.activities

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.roktodaan.BuildConfig
import com.example.roktodaan.databinding.ActivityAiAssistantBinding
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.launch

class AiAssistantActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiAssistantBinding
    private var generativeModel: GenerativeModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiAssistantBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val apiKey = BuildConfig.GEMINI_API_KEY
        
        if (apiKey.isBlank() || apiKey.contains("REPLACE") || apiKey == "YOUR_API_KEY") {
            binding.tvAiResponse.text = "API Key Error: Please set your valid GEMINI_API_KEY in gradle.properties and sync the project."
            Log.e("AiAssistant", "Invalid API Key in BuildConfig")
        } else {
            // Initialize Gemini model
            try {
                generativeModel = GenerativeModel(
                    modelName = "gemini-2.5-flash-lite",
                    apiKey = apiKey,
                    generationConfig = generationConfig {
                        temperature = 0.7f
                        topK = 40
                        topP = 0.95f
                        maxOutputTokens = 8192
                    }
                )
            } catch (e: Exception) {
                Log.e("AiAssistant", "AI Init Error: ${e.message}", e)
                Toast.makeText(this, "AI initialization failed", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnSend.setOnClickListener {
            val question = binding.etQuestion.text.toString().trim()
            if (question.isNotEmpty()) {
                if (generativeModel != null) {
                    askAi(question)
                } else {
                    Toast.makeText(this, "AI not initialized. Check your API key.", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Please enter a question", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun askAi(prompt: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnSend.isEnabled = false
        binding.tvAiResponse.text = "Thinking..."
        binding.etQuestion.text?.clear()

        lifecycleScope.launch {
            try {
                val fullPrompt = "You are a medical assistant for 'Roktodaan', a blood donation app. " +
                        "Provide info about blood donation and health. Question: $prompt"

                val response = generativeModel?.generateContent(fullPrompt)
                binding.tvAiResponse.text = response?.text ?: "No response received."
                
            } catch (e: Exception) {
                Log.e("AiAssistant", "AI Error: ${e.message}", e)
                
                val errorMsg = e.toString()
                if (errorMsg.contains("404") || errorMsg.contains("not found")) {
                    binding.tvAiResponse.text = "Error 404: Gemini model not found.\n\n" +
                            "This usually means:\n" +
                            "1. Your API key might be from Google Cloud (Vertex AI) instead of Google AI Studio.\n" +
                            "2. The 'gemini-2.5-flash' model isn't enabled for your key in AI Studio.\n" +
                            "3. Your region might not have access to this specific model yet.\n\n" +
                            "Please visit https://aistudio.google.com/ to check your key and model access."
                } else if (errorMsg.contains("MissingFieldException")) {
                    binding.tvAiResponse.text = "Error: Internal serialization issue.\n\n" +
                            "The AI service returned an error response that the app couldn't parse. This often happens alongside a 404 or a quota limit."
                } else {
                    binding.tvAiResponse.text = "Sorry, I encountered an error: ${e.localizedMessage ?: "Unknown error"}"
                }
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.btnSend.isEnabled = true
            }
        }
    }
}