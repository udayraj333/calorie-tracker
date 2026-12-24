package com.example.data.remote

import com.example.domain.AiFoodEstimate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class OpenFoodFactsClient {
  private val client = OkHttpClient.Builder()
    .connectTimeout(12, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .build()

  suspend fun lookupBarcode(barcode: String): Result<AiFoodEstimate?> = withContext(Dispatchers.IO) {
    runCatching {
      val cleanBarcode = barcode.trim()
      if (cleanBarcode.isBlank()) return@runCatching null

      val request = Request.Builder()
        .url("https://world.openfoodfacts.org/api/v2/product/$cleanBarcode.json")
        .header("User-Agent", "MacroLensAndroid/1.0")
        .get()
        .build()

      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return@runCatching null
        val body = response.body?.string().orEmpty()
        val root = JSONObject(body)
        if (root.optInt("status", 0) != 1) return@runCatching null
        val product = root.optJSONObject("product") ?: return@runCatching null
        val nutriments = product.optJSONObject("nutriments") ?: JSONObject()

        val name = product.optString("product_name").ifBlank {
          product.optString("product_name_en").ifBlank { "Packaged food ($cleanBarcode)" }
        }
        val brand = product.optString("brands")
        val fullName = if (brand.isNotBlank() && !name.contains(brand, ignoreCase = true)) "$brand $name" else name
        val serving = product.optString("serving_size").ifBlank { "100g" }

        val hasServingKcal = nutriments.has("energy-kcal_serving") && nutriments.optDouble("energy-kcal_serving", 0.0) > 0
        val calories = if (hasServingKcal) {
          nutriments.optDouble("energy-kcal_serving", 0.0)
        } else {
          nutriments.optDouble("energy-kcal_100g", 0.0)
        }.toInt()

        val protein = if (hasServingKcal && nutriments.has("proteins_serving")) {
          nutriments.optDouble("proteins_serving", 0.0)
        } else {
          nutriments.optDouble("proteins_100g", 0.0)
        }
        val carbs = if (hasServingKcal && nutriments.has("carbohydrates_serving")) {
          nutriments.optDouble("carbohydrates_serving", 0.0)
        } else {
          nutriments.optDouble("carbohydrates_100g", 0.0)
        }
        val fats = if (hasServingKcal && nutriments.has("fat_serving")) {
          nutriments.optDouble("fat_serving", 0.0)
        } else {
          nutriments.optDouble("fat_100g", 0.0)
        }

        if (calories == 0 && protein == 0.0 && carbs == 0.0 && fats == 0.0) {
          return@runCatching null
        }

        AiFoodEstimate(
          foodName = fullName.trim(),
          servingDescription = if (hasServingKcal) serving else "Per 100g",
          calories = calories,
          proteinGrams = protein,
          carbsGrams = carbs,
          fatsGrams = fats,
          notes = "Barcode $cleanBarcode · Open Food Facts",
          groundingSources = listOf("Open Food Facts"),
          sourceType = "barcode",
        )
      }
    }
  }
}
