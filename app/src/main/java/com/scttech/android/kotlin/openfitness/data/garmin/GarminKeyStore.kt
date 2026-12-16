package com.scttech.android.kotlin.openfitness.data.garmin

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import com.scttech.android.kotlin.openfitness.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.datetime.Instant
import com.scttech.android.kotlin.openfitness.domain.garmin.isAutoSyncDue

/**
 * Each profile's Garmin API key, encrypted with a key that never leaves this phone. The file is also
 * left out of backups.
 *
 * A debug build with `garmin.apiKey` in local.properties uses that key for any profile without one of its own.
 */
@Singleton
class GarminKeyStore @Inject constructor(@ApplicationContext context: Context) {

    private val preferences = context.getSharedPreferences("garmin", Context.MODE_PRIVATE)
    private val changes = MutableStateFlow(0)

    fun observe(profileId: Long): Flow<String?> = changes.map { get(profileId) }

    /** Null when there is none, or it can no longer be decrypted. */
    operator fun get(profileId: Long): String? {
        val stored = preferences.getString(name(profileId), null) ?: return devKey(profileId)
        return try {
            val bytes = Base64.decode(stored, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, bytes, 0, IV_BYTES))
            cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES).decodeToString()
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    operator fun set(profileId: Long, apiKey: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secret())
        val bytes = cipher.iv + cipher.doFinal(apiKey.encodeToByteArray())
        preferences.edit { putString(name(profileId), Base64.encodeToString(bytes, Base64.NO_WRAP)) }
        changes.value++
    }

    fun remove(profileId: Long) {
        preferences.edit {
            remove(name(profileId))
            // Remembered so "Remove key" also holds for the development key, until that key changes.
            if (BuildConfig.GARMIN_API_KEY.isNotEmpty()) {
                putInt(removedName(profileId), BuildConfig.GARMIN_API_KEY.hashCode())
            }
        }
        changes.value++
    }

    /** Whether the app may look for new runs by itself. On unless turned off. */
    fun observeAutoSync(profileId: Long): Flow<Boolean> = changes.map { isAutoSync(profileId) }

    fun setAutoSync(profileId: Long, enabled: Boolean) {
        preferences.edit { putBoolean(autoName(profileId), enabled) }
        changes.value++
    }

    fun isAutoSyncDue(profileId: Long, now: Instant): Boolean {
        val last = preferences.getLong(attemptName(profileId), 0L).takeIf { it != 0L }?.let(Instant::fromEpochMilliseconds)
        return isAutoSyncDue(isAutoSync(profileId), last, now)
    }

    fun noteAutoSync(profileId: Long, now: Instant) {
        preferences.edit { putLong(attemptName(profileId), now.toEpochMilliseconds()) }
    }

    /** Forgets every profile's key and sync settings. */
    fun clear() {
        preferences.edit { clear() }
        changes.value++
    }

    private fun devKey(profileId: Long): String? = BuildConfig.GARMIN_API_KEY.takeIf {
        it.isNotEmpty() && preferences.getInt(removedName(profileId), 0) != it.hashCode()
    }

    private fun isAutoSync(profileId: Long) = preferences.getBoolean(autoName(profileId), true)

    private fun name(profileId: Long) = "key_$profileId"

    private fun autoName(profileId: Long) = "auto_sync_$profileId"

    private fun attemptName(profileId: Long) = "auto_sync_tried_$profileId"

    private fun removedName(profileId: Long) = "removed_dev_key_$profileId"

    // No sign-in required: a prompt on every sync isn't worth it for a download key that never leaves the phone.
    private fun secret(): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT) // NOSONAR kotlin:S6288, see above
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val ALIAS = "garmin_api_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
    }
}
