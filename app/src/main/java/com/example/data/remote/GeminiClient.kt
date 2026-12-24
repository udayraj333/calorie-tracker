package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.CoachMessageEntity
import com.example.domain.AiFoodEstimate
import com.example.domain.AiModelOption
import com.example.domain.LiveVisionIngredient
import com.example.domain.LiveVisionSnapshot
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiClient"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val LIVE_FRAME_TIMEOUT_MS = 14_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

class GeminiClient {
  companion object {
    private const val INDIAN_CUISINE_SYSTEM_INSTRUCTION = """
You are MacroLens, a precision nutritionist specialized in Indian home-cooked meals, South & North Indian tiffins, street food, and restaurant dishes.
Always distinguish subtle preparation differences accurately:
- Beverages: coffee with jaggery vs. coffee with sugar; chai with skimmed/toned vs. full-cream milk; unsweetened black coffee.
- Flatbreads: chapati/phulka with vs. without ghee or oil; tandoori roti vs. butter naan; jowar/ragi bhakri; plain vs. stuffed paratha.
- Dals & Curries: home-style dal tadka vs. restaurant dal fry; sambar; paneer/chicken curries with realistic oil/cream assumptions.
- Tiffins: plain dosa, masala dosa, set dosa, ghee karam dosa, pesarattu, steamed idli, medu vada, poha, upma, coconut chutney.
- Bowls & Street Food: curd/dahi (toned vs. full-cream), steamed vs. jeera rice, Hyderabadi biryani, chicken shawarma roll, protein oat bowls (oats + whey + chia/pumpkin seeds + almonds/cashews + raisins).
"""

    private val foodEstimateSchema = Schema.obj(
      properties = mapOf(
        "foodName" to Schema.string(description = "Concise meal title"),
        "servingDescription" to Schema.string(description = "Clear serving size or count"),
        "calories" to Schema.integer(description = "Estimated total calories in kcal"),
        "proteinGrams" to Schema.double(description = "Estimated protein in grams"),
        "carbsGrams" to Schema.double(description = "Estimated carbohydrates in grams"),
        "fatsGrams" to Schema.double(description = "Estimated fats in grams"),
        "notes" to Schema.string(description = "Key assumptions about oil, ghee, milk, jaggery, or portion size"),
        "confidence" to Schema.double(description = "Confidence score from 0.0 to 1.0"),
        "detectedIngredients" to Schema.array(
          items = Schema.string(),
          description = "Short list of detected items or ingredients",
        ),
      ),
      optionalProperties = listOf("notes", "confidence", "detectedIngredients"),
    )

    private val liveVisionSchema = Schema.obj(
      properties = mapOf(
        "mealTitle" to Schema.string(description = "Short combined meal name, or 'Point camera at a meal' if no food visible"),
        "ingredients" to Schema.array(
          items = Schema.obj(
            properties = mapOf(
              "name" to Schema.string(description = "Ingredient name"),
              "portion" to Schema.string(description = "Estimated portion size, e.g. 2 medium / 1 katori"),
              "calories" to Schema.integer(description = "Calories in kcal"),
              "protein" to Schema.double(description = "Protein in grams"),
              "carbs" to Schema.double(description = "Carbs in grams"),
              "fats" to Schema.double(description = "Fats in grams"),
            ),
          ),
          description = "All visible food items and drinks",
        ),
        "totalCalories" to Schema.integer(description = "Total combined calories"),
        "totalProtein" to Schema.double(description = "Total combined protein in grams"),
        "totalCarbs" to Schema.double(description = "Total combined carbs in grams"),
        "totalFats" to Schema.double(description = "Total combined fats in grams"),
        "confidence" to Schema.double(description = "Confidence score from 0.0 to 1.0"),
        "notes" to Schema.string(description = "Short helpful tip about oil/ghee or camera angle"),
      ),
      optionalProperties = listOf("notes", "confidence"),
    )
  }

  private fun thinkingLevelFor(model: AiModelOption): ThinkingLevel = when (model) {
    AiModelOption.FLASH_LITE -> ThinkingLevel.MINIMAL
    AiModelOption.HYDROGEN, AiModelOption.FLASH_38 -> ThinkingLevel.LOW
  }

  private fun createFoodModel(model: AiModelOption): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = model.modelId,
      systemInstruction = content { text(INDIAN_CUISINE_SYSTEM_INSTRUCTION) },
      generationConfig = generationConfig {
        temperature = 0.2f
        responseMimeType = "application/json"
        responseSchema = foodEstimateSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = thinkingLevelFor(model)
        }
      },
    )

  private fun createLiveVisionModel(model: AiModelOption): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = model.modelId,
      systemInstruction = content { text(INDIAN_CUISINE_SYSTEM_INSTRUCTION) },
      generationConfig = generationConfig {
        temperature = 0.2f
        responseMimeType = "application/json"
        responseSchema = liveVisionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = thinkingLevelFor(model)
        }
      },
    )

  private fun createCoachModel(model: AiModelOption): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = model.modelId,
      systemInstruction = content {
        text(
          "You are an empathetic AI Progress Coach inside MacroLens. Give clear bulleted insights, mention realistic Indian meal swaps (e.g., phulka/curd/paneer/egg whites/whey), highlight cheat-day balance, and avoid medical claims.",
        )
      },
      generationConfig = generationConfig {
        temperature = 0.5f
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
          thinkingLevel = thinkingLevelFor(model)
        }
      },
    )

  private val fallbackFoodModel by lazy { createFoodModel(AiModelOption.FLASH_LITE) }
  private val fallbackCoachModel by lazy { createCoachModel(AiModelOption.FLASH_LITE) }
  private val liveFastModel by lazy { createLiveVisionModel(AiModelOption.FLASH_LITE) }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
    fallbackTimeoutMs: Long = FALLBACK_TIMEOUT_MS,
    block: suspend (GenerativeModel) -> T,
  ): T {
    if (primary === fallback) {
      return withTimeout(primaryTimeoutMs) { block(primary) }
    }
    try {
      return withTimeout(primaryTimeoutMs) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${primaryTimeoutMs}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) throw e
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(fallbackTimeoutMs) { block(fallback) }
  }

  suspend fun checkConnection(model: AiModelOption): Result<String> {
    return try {
      val testModel = createCoachModel(model)
      val response = withTimeout(PRIMARY_TIMEOUT_MS) {
        testModel.generateContent("Reply with a short greeting confirming MacroLens AI is online.")
      }
      if (!response.text.isNullOrBlank()) {
        Result.success("Connected via Firebase AI Logic (${model.modelId})")
      } else {
        Result.failure(IllegalStateException("Received an empty response from Gemini."))
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Connection check timed out", e)
      Result.failure(IllegalStateException("Connection check timed out. Please retry."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Connection check failed", e)
      Result.failure(e)
    }
  }

  suspend fun analyzeFoodText(
    description: String,
    model: AiModelOption,
  ): Result<AiFoodEstimate> {
    return try {
      val primary = createFoodModel(model)
      val fallback = if (model == AiModelOption.FLASH_LITE) primary else fallbackFoodModel
      val jsonString = runWithFallback(primary, fallback) { active ->
        val buffer = StringBuilder()
        active.generateContentStream(
          "Analyze this meal description and calculate realistic calories and macros:\n\"$description\"",
        ).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) buffer.append(delta)
        }
        buffer.toString()
      }
      if (jsonString.isBlank()) {
        return Result.failure(IllegalStateException("Model returned an empty response."))
      }
      Result.success(parseAiFoodEstimate(jsonString, sourceType = "describe"))
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Food text analysis timed out", e)
      Result.failure(IllegalStateException("Analysis timed out. Please try again."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Food text analysis failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to analyze meal."))
    }
  }

  suspend fun analyzeFoodImage(
    bitmap: Bitmap,
    extraHint: String,
    model: AiModelOption,
  ): Result<AiFoodEstimate> {
    return try {
      val scaled = scaleBitmapIfNeeded(bitmap, maxDim = 960)
      val hintClause = if (extraHint.isNotBlank()) "\nUser context: \"$extraHint\"" else ""
      val prompt = content {
        image(scaled)
        text("Identify all visible food items and drinks in this photo, estimate realistic Indian/global portion sizes, and calculate combined calories and macros.$hintClause")
      }
      val primary = createFoodModel(model)
      val fallback = if (model == AiModelOption.FLASH_LITE) primary else fallbackFoodModel
      val jsonString = runWithFallback(primary, fallback) { active ->
        val buffer = StringBuilder()
        active.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) buffer.append(delta)
        }
        buffer.toString()
      }
      if (jsonString.isBlank()) {
        return Result.failure(IllegalStateException("Model returned an empty response."))
      }
      Result.success(parseAiFoodEstimate(jsonString, sourceType = "photo"))
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Food image analysis timed out", e)
      Result.failure(IllegalStateException("Photo analysis timed out. Please try again."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Food image analysis failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to analyze photo."))
    }
  }

  suspend fun analyzeVideoClip(
    videoBytes: ByteArray,
    mimeType: String,
    extraHint: String,
    model: AiModelOption,
  ): Result<AiFoodEstimate> {
    return try {
      val hintClause = if (extraHint.isNotBlank()) "\nUser note: \"$extraHint\"" else ""
      val prompt = content {
        inlineData(bytes = videoBytes, mimeType = mimeType)
        text("Watch this short meal video, identify every dish, side, drink, and garnish shown across all angles, estimate portions, and calculate combined calories and macros.$hintClause")
      }
      val primary = createFoodModel(model)
      val fallback = if (model == AiModelOption.FLASH_LITE) primary else fallbackFoodModel
      val jsonString = runWithFallback(primary, fallback) { active ->
        val buffer = StringBuilder()
        active.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) buffer.append(delta)
        }
        buffer.toString()
      }
      if (jsonString.isBlank()) {
        return Result.failure(IllegalStateException("Model returned an empty response."))
      }
      Result.success(parseAiFoodEstimate(jsonString, sourceType = "video"))
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Video analysis timed out", e)
      Result.failure(IllegalStateException("Video analysis timed out. Try a shorter clip."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Video analysis failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to analyze video."))
    }
  }

  suspend fun analyzeLiveVideoFrame(
    bitmap: Bitmap,
    model: AiModelOption,
  ): Result<LiveVisionSnapshot> {
    return try {
      val scaled = scaleBitmapIfNeeded(bitmap, maxDim = 640)
      val prompt = content {
        image(scaled)
        text(
          "Analyze this live camera frame of food. Identify EVERY visible food item, drink, side, or ingredient, estimate realistic portion size, and compute combined macros. If no food is clearly visible, set mealTitle to 'Point camera at a meal', empty ingredients, all totals 0, confidence 0.",
        )
      }
      val primary = if (model == AiModelOption.FLASH_LITE) liveFastModel else createLiveVisionModel(model)
      val jsonString = runWithFallback(
        primary = primary,
        fallback = liveFastModel,
        primaryTimeoutMs = LIVE_FRAME_TIMEOUT_MS,
        fallbackTimeoutMs = LIVE_FRAME_TIMEOUT_MS,
      ) { active ->
        val buffer = StringBuilder()
        active.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) buffer.append(delta)
        }
        buffer.toString()
      }
      if (jsonString.isBlank()) {
        return Result.failure(IllegalStateException("Empty live frame response."))
      }
      Result.success(parseLiveVisionSnapshot(jsonString))
    } catch (e: TimeoutCancellationException) {
      Log.w(TAG, "Live frame analysis timed out")
      Result.failure(IllegalStateException("Frame timed out — retrying on next frame…"))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Live frame analysis failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Live vision failed."))
    }
  }

  suspend fun lookupBarcodeWithAi(
    barcode: String,
    productHint: String,
    model: AiModelOption,
  ): Result<AiFoodEstimate> {
    return try {
      val primary = createFoodModel(model)
      val fallback = if (model == AiModelOption.FLASH_LITE) primary else fallbackFoodModel
      val jsonString = runWithFallback(primary, fallback) { active ->
        val buffer = StringBuilder()
        active.generateContentStream(
          "Estimate nutrition facts for packaged food barcode: $barcode ${if (productHint.isNotBlank()) "($productHint)" else ""}. Provide nutrition per typical single serving as sold in India/globally.",
        ).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) buffer.append(delta)
        }
        buffer.toString()
      }
      if (jsonString.isBlank()) {
        return Result.failure(IllegalStateException("Model returned an empty response."))
      }
      Result.success(parseAiFoodEstimate(jsonString, sourceType = "barcode"))
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Barcode AI lookup timed out", e)
      Result.failure(IllegalStateException("Barcode lookup timed out."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Barcode AI lookup failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Barcode lookup failed."))
    }
  }

  suspend fun generateCoachResponse(
    metricsSummary: String,
    history: List<CoachMessageEntity>,
    userPrompt: String,
    model: AiModelOption,
  ): Result<String> {
    return try {
      val chatHistory = buildList {
        add(
          content("user") {
            text("Here is my current local nutrition & body summary:\n$metricsSummary\nKeep answers encouraging, concise, practical for Indian foods, and data-driven.")
          },
        )
        add(content("model") { text("Got it! I have your local MacroLens metrics ready.") })
        history.takeLast(8).forEach { msg ->
          val role = if (msg.role == "user") "user" else "model"
          add(content(role) { text(msg.content) })
        }
      }

      val primary = createCoachModel(model)
      val fallback = if (model == AiModelOption.FLASH_LITE) primary else fallbackCoachModel
      val replyText = runWithFallback(primary, fallback) { active ->
        val chat = active.startChat(history = chatHistory)
        val buffer = StringBuilder()
        chat.sendMessageStream(userPrompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) buffer.append(delta)
        }
        buffer.toString()
      }
      if (replyText.isNotBlank()) {
        Result.success(replyText.trim())
      } else {
        Result.failure(IllegalStateException("Coach returned an empty response."))
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Coach chat timed out", e)
      Result.failure(IllegalStateException("Coach timed out. Please try again."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Coach chat failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Coach could not respond right now."))
    }
  }

  private fun parseAiFoodEstimate(rawJson: String, sourceType: String): AiFoodEstimate {
    val jsonObj = JSONObject(rawJson)
    val ingredients = mutableListOf<String>()
    jsonObj.optJSONArray("detectedIngredients")?.let { arr ->
      for (i in 0 until arr.length()) {
        val item = arr.optString(i)
        if (item.isNotBlank()) ingredients.add(item)
      }
    }
    return AiFoodEstimate(
      foodName = jsonObj.optString("foodName", "Meal").ifBlank { "Meal" },
      servingDescription = jsonObj.optString("servingDescription", "1 serving").ifBlank { "1 serving" },
      calories = jsonObj.optDouble("calories", 0.0).toInt().coerceAtLeast(0),
      proteinGrams = jsonObj.optDouble("proteinGrams", 0.0).coerceAtLeast(0.0),
      carbsGrams = jsonObj.optDouble("carbsGrams", 0.0).coerceAtLeast(0.0),
      fatsGrams = jsonObj.optDouble("fatsGrams", 0.0).coerceAtLeast(0.0),
      notes = jsonObj.optString("notes", ""),
      groundingSources = listOf("Firebase AI Logic"),
      sourceType = sourceType,
      confidence = jsonObj.optDouble("confidence", 0.85).coerceIn(0.0, 1.0),
      detectedIngredients = ingredients,
    )
  }

  private fun parseLiveVisionSnapshot(rawJson: String): LiveVisionSnapshot {
    val jsonObj = JSONObject(rawJson)
    val ingredients = mutableListOf<LiveVisionIngredient>()
    jsonObj.optJSONArray("ingredients")?.let { arr ->
      for (i in 0 until arr.length()) {
        val item = arr.optJSONObject(i) ?: continue
        ingredients.add(
          LiveVisionIngredient(
            name = item.optString("name", "Food item"),
            portion = item.optString("portion", "1 serving"),
            calories = item.optDouble("calories", 0.0).toInt().coerceAtLeast(0),
            protein = item.optDouble("protein", 0.0).coerceAtLeast(0.0),
            carbs = item.optDouble("carbs", 0.0).coerceAtLeast(0.0),
            fats = item.optDouble("fats", 0.0).coerceAtLeast(0.0),
          ),
        )
      }
    }

    val sumKcal = ingredients.sumOf { it.calories }
    val sumP = ingredients.sumOf { it.protein }
    val sumC = ingredients.sumOf { it.carbs }
    val sumF = ingredients.sumOf { it.fats }

    return LiveVisionSnapshot(
      mealTitle = jsonObj.optString("mealTitle", "Point camera at a meal"),
      ingredients = ingredients,
      totalCalories = jsonObj.optDouble("totalCalories", sumKcal.toDouble()).toInt().coerceAtLeast(0),
      totalProtein = jsonObj.optDouble("totalProtein", sumP).coerceAtLeast(0.0),
      totalCarbs = jsonObj.optDouble("totalCarbs", sumC).coerceAtLeast(0.0),
      totalFats = jsonObj.optDouble("totalFats", sumF).coerceAtLeast(0.0),
      confidence = jsonObj.optDouble("confidence", 0.0).coerceIn(0.0, 1.0),
      notes = jsonObj.optString("notes", ""),
    )
  }

  private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= maxDim && h <= maxDim) return bitmap
    val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
    return Bitmap.createScaledBitmap(
      bitmap,
      (w * ratio).toInt().coerceAtLeast(1),
      (h * ratio).toInt().coerceAtLeast(1),
      true,
    )
  }
}
