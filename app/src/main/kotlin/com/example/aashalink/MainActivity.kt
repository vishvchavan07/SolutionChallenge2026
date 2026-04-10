package com.example.aashalink

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.IOException

class MainActivity : AppCompatActivity() {

    // IMPORTANT: Move this to a secure place or BuildConfig in production
    private val GEMINI_API_KEY = "AIzaSyASW8rTof2lebHKllYOlgBYZceV7wAMZdQ"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val input = findViewById<EditText>(R.id.inputSymptoms)
        val button = findViewById<Button>(R.id.btnCheck)
        val resultText = findViewById<TextView>(R.id.resultText)

        button.setOnClickListener {
            val userInput = input.text.toString()
            if (userInput.isNotBlank()) {
                handleSymptomCheck(userInput, resultText)
            } else {
                Toast.makeText(this, "Please enter symptoms", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun handleSymptomCheck(userInput: String, resultView: TextView) {
        if (isInternetAvailable(this)) {
            // Online: Call Gemini API
            callGeminiAPI(userInput, resultView)
        } else {
            // Offline: Fallback to local JSON
            val prediction = predictDiseaseOffline(this, userInput)
            resultView.text = "[OFFLINE MODE]\n$prediction"
        }
    }

    // 1. Detect Internet
    private fun isInternetAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
        return when {
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
            else -> false
        }
    }

    // 2. Gemini API Call
    private fun callGeminiAPI(userInput: String, resultView: TextView) {
        val generativeModel = GenerativeModel(
            modelName = "gemini-1.5-flash",
            apiKey = GEMINI_API_KEY
        )

        val prompt = """
            User Symptoms: $userInput
            Provide a response in the following format:
            Disease Suggestion: [Name]
            Medicine Suggestion: [General Medicine Name]
            Note: Add a disclaimer that this is not a professional diagnosis.
        """.trimIndent()

        resultView.text = "Thinking..."

        lifecycleScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    generativeModel.generateContent(prompt)
                }
                resultView.text = response.text
            } catch (e: Exception) {
                // API Failure Fallback
                val localResult = predictDiseaseOffline(this@MainActivity, userInput)
                resultView.text = "[API ERROR - FALLBACK]\n$localResult"
            }
        }
    }

    // 3. Offline Logic (Local JSON)
    private fun predictDiseaseOffline(context: Context, userInput: String): String {
        val jsonString = loadJSONFromAsset(context, "medical_data.json") ?: return "Error: Data file not found"
        val dataset = JSONArray(jsonString)
        val inputSymptoms = userInput.lowercase().split(",").map { it.trim() }
        
        var bestMatch = "No match found. Consult doctor."
        var maxMatch = 0

        for (i in 0 until dataset.length()) {
            val entry = dataset.getJSONObject(i)
            val diseaseSymptoms = entry.getJSONArray("symptoms")
            var count = 0
            for (j in 0 until diseaseSymptoms.length()) {
                if (inputSymptoms.contains(diseaseSymptoms.getString(j).lowercase())) count++
            }
            if (count > maxMatch) {
                maxMatch = count
                bestMatch = "Disease: ${entry.getString("disease")}\nAdvice: ${entry.getString("advice")}"
            }
        }
        return bestMatch
    }

    private fun loadJSONFromAsset(context: Context, fileName: String): String? {
        return try {
            context.assets.open(fileName).bufferedReader().use { it.readText() }
        } catch (ex: IOException) { null }
    }
}
