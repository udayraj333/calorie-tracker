package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AccentTheme
import com.example.domain.AiModelOption
import com.example.domain.WeightUnit
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "macrolens_prefs")

data class AppPreferences(
  val apiKey: String = "",
  val defaultModel: AiModelOption = AiModelOption.HYDROGEN,
  val videoModel: AiModelOption = AiModelOption.FLASH_LITE,
  val searchGroundingEnabled: Boolean = true,
  val liveVideoIntervalMs: Int = 2500,
  val accentTheme: AccentTheme = AccentTheme.PERIWINKLE,
  val weightUnit: WeightUnit = WeightUnit.KG,
  val hapticsEnabled: Boolean = true,
  val rebalanceFutureOnly: Boolean = true,
  val lastKeyValidated: Boolean = false,
)

class SecurePreferences(private val context: Context) {
  companion object {
    private const val KEYSTORE_ALIAS = "macrolens_gemini_key_aes"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private val KEY_ENCRYPTED_API = stringPreferencesKey("encrypted_gemini_api_key")
    private val KEY_DEFAULT_MODEL = stringPreferencesKey("default_ai_model")
    private val KEY_VIDEO_MODEL = stringPreferencesKey("video_ai_model")
    private val KEY_SEARCH_GROUNDING = booleanPreferencesKey("search_grounding_enabled")
    private val KEY_LIVE_INTERVAL = intPreferencesKey("live_video_interval_ms")
    private val KEY_ACCENT_THEME = stringPreferencesKey("accent_theme")
    private val KEY_WEIGHT_UNIT = stringPreferencesKey("weight_unit")
    private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    private val KEY_REBALANCE_FUTURE_ONLY = booleanPreferencesKey("rebalance_future_only")
    private val KEY_LAST_VALIDATED = booleanPreferencesKey("last_key_validated")
  }

  val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
    val encrypted = prefs[KEY_ENCRYPTED_API].orEmpty()
    val apiKey = if (encrypted.isNotBlank()) decrypt(encrypted) else ""
    AppPreferences(
      apiKey = apiKey,
      defaultModel = AiModelOption.fromId(prefs[KEY_DEFAULT_MODEL]),
      videoModel = AiModelOption.fromId(prefs[KEY_VIDEO_MODEL] ?: AiModelOption.FLASH_LITE.modelId),
      searchGroundingEnabled = prefs[KEY_SEARCH_GROUNDING] ?: true,
      liveVideoIntervalMs = (prefs[KEY_LIVE_INTERVAL] ?: 2500).coerceIn(1500, 6000),
      accentTheme = AccentTheme.fromName(prefs[KEY_ACCENT_THEME]),
      weightUnit = WeightUnit.fromName(prefs[KEY_WEIGHT_UNIT]),
      hapticsEnabled = prefs[KEY_HAPTICS_ENABLED] ?: true,
      rebalanceFutureOnly = prefs[KEY_REBALANCE_FUTURE_ONLY] ?: true,
      lastKeyValidated = prefs[KEY_LAST_VALIDATED] ?: false,
    )
  }

  suspend fun getCurrentPreferences(): AppPreferences = preferencesFlow.first()

  suspend fun saveApiKey(rawKey: String, validated: Boolean = false) {
    val trimmed = rawKey.trim()
    context.dataStore.edit { prefs ->
      if (trimmed.isEmpty()) {
        prefs.remove(KEY_ENCRYPTED_API)
        prefs[KEY_LAST_VALIDATED] = false
      } else {
        prefs[KEY_ENCRYPTED_API] = encrypt(trimmed)
        prefs[KEY_LAST_VALIDATED] = validated
      }
    }
  }

  suspend fun setKeyValidated(validated: Boolean) {
    context.dataStore.edit { prefs -> prefs[KEY_LAST_VALIDATED] = validated }
  }

  suspend fun setDefaultModel(model: AiModelOption) {
    context.dataStore.edit { prefs -> prefs[KEY_DEFAULT_MODEL] = model.modelId }
  }

  suspend fun setVideoModel(model: AiModelOption) {
    context.dataStore.edit { prefs -> prefs[KEY_VIDEO_MODEL] = model.modelId }
  }

  suspend fun setSearchGrounding(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[KEY_SEARCH_GROUNDING] = enabled }
  }

  suspend fun setLiveVideoIntervalMs(intervalMs: Int) {
    context.dataStore.edit { prefs -> prefs[KEY_LIVE_INTERVAL] = intervalMs.coerceIn(1500, 6000) }
  }

  suspend fun setAccentTheme(theme: AccentTheme) {
    context.dataStore.edit { prefs -> prefs[KEY_ACCENT_THEME] = theme.name }
  }

  suspend fun setWeightUnit(unit: WeightUnit) {
    context.dataStore.edit { prefs -> prefs[KEY_WEIGHT_UNIT] = unit.name }
  }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[KEY_HAPTICS_ENABLED] = enabled }
  }

  suspend fun setRebalanceFutureOnly(futureOnly: Boolean) {
    context.dataStore.edit { prefs -> prefs[KEY_REBALANCE_FUTURE_ONLY] = futureOnly }
  }

  suspend fun clearAll() {
    context.dataStore.edit { it.clear() }
  }

  private fun getOrCreateKey(): SecretKey? {
    return runCatching {
      val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
      val existing = keyStore.getEntry(KEYSTORE_ALIAS, null) as? KeyStore.SecretKeyEntry
      if (existing != null) return@runCatching existing.secretKey

      val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
      val spec = KeyGenParameterSpec.Builder(
        KEYSTORE_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
      )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
      keyGenerator.init(spec)
      keyGenerator.generateKey()
    }.getOrNull()
  }

  private fun encrypt(plainText: String): String {
    val key = getOrCreateKey() ?: return "b64:" + Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    return runCatching {
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, key)
      val iv = cipher.iv
      val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
      val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
      val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
      "gcm:$ivB64:$dataB64"
    }.getOrElse {
      "b64:" + Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }
  }

  private fun decrypt(encoded: String): String {
    if (encoded.startsWith("b64:")) {
      return runCatching {
        String(Base64.decode(encoded.removePrefix("b64:"), Base64.NO_WRAP), Charsets.UTF_8)
      }.getOrDefault("")
    }
    if (!encoded.startsWith("gcm:")) return ""
    val key = getOrCreateKey() ?: return ""
    return runCatching {
      val parts = encoded.split(":")
      if (parts.size != 3) return@runCatching ""
      val iv = Base64.decode(parts[1], Base64.NO_WRAP)
      val cipherBytes = Base64.decode(parts[2], Base64.NO_WRAP)
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
      String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }.getOrDefault("")
  }
}
