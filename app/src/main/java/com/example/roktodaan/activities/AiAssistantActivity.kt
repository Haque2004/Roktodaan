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
            binding.tvAiResponse.text = getString(R.string.api_key_error)
            Log.e("AiAssistant", "Invalid API Key in BuildConfig")
        } else {
            // Initialize Gemini model
            try {
                // Using gemini-1.5-flash as it is supported in SDK 0.9.0
                generativeModel = GenerativeModel(
                    modelName = "gemini-1.5-flash",
                    apiKey = apiKey,
                    generationConfig = generationConfig {
                        temperature = 0.7f
                        topK = 40
                        topP = 0.95f
                        maxOutputTokens = 1024
                    }
                )
            } catch (e: Exception) {
                Log.e("AiAssistant", "AI Init Error: ${e.message}", e)
                Toast.makeText(this, getString(R.string.ai_init_failed), Toast.LENGTH_SHORT).show()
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
                    Toast.makeText(this, getString(R.string.ai_not_initialized), Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, getString(R.string.enter_question), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun askAi(prompt: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnSend.isEnabled = false
        binding.tvAiResponse.text = getString(R.string.thinking)
        binding.etQuestion.text?.clear()

        lifecycleScope.launch {
            try {
                val fullPrompt = "You are a medical assistant for 'Roktodaan', a blood donation app. " +
                        "Provide info about blood donation and health. Question: $prompt"

                val response = generativeModel?.generateContent(fullPrompt)
                binding.tvAiResponse.text = response?.text ?: getString(R.string.no_response)
                
            } catch (e: Exception) {
                Log.e("AiAssistant", "AI Error: ${e.message}", e)
                
                val errorMsg = e.toString()
                if (errorMsg.contains("404") || errorMsg.contains("not found")) {
                    binding.tvAiResponse.text = getString(R.string.error_404_message)
                } else if (errorMsg.contains("MissingFieldException")) {
                    binding.tvAiResponse.text = getString(R.string.serialization_error)
                } else {
                    val message = e.localizedMessage ?: getString(R.string.unknown_error)
                    binding.tvAiResponse.text = getString(R.string.ai_error_prefix, message)
                }
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.btnSend.isEnabled = true
            }
        }
    }
}
