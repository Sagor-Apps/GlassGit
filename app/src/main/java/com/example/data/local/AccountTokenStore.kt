package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.domain.model.StoredAccount
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class AccountRecord(
  val id: Long,
  val login: String,
  val name: String? = null,
  val avatarUrl: String? = null,
  val token: String,
)

@Singleton
class AccountTokenStore @Inject constructor(
  @ApplicationContext context: Context,
) {
  private val json = Json { ignoreUnknownKeys = true }

  private val prefs: SharedPreferences by lazy {
    createEncryptedPrefs(context)
  }

  private fun createEncryptedPrefs(context: Context): SharedPreferences {
    fun buildEncrypted(): SharedPreferences {
      val masterKey =
        MasterKey.Builder(context)
          .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
          .build()
      return EncryptedSharedPreferences.create(
        context,
        PREFS_NAME,
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
      )
    }

    return try {
      buildEncrypted()
    } catch (_: Exception) {
      // Recover cleanly if Android Keystore key was invalidated (e.g. backup restore or OS key reset)
      runCatching { context.deleteSharedPreferences(PREFS_NAME) }
      runCatching { buildEncrypted() }.getOrElse {
        context.getSharedPreferences("${PREFS_NAME}_fallback", Context.MODE_PRIVATE)
      }
    }
  }

  private val _accountsFlow = MutableStateFlow<List<StoredAccount>>(emptyList())
  val accountsFlow: StateFlow<List<StoredAccount>> = _accountsFlow.asStateFlow()

  private val _activeAccountFlow = MutableStateFlow<StoredAccount?>(null)
  val activeAccountFlow: StateFlow<StoredAccount?> = _activeAccountFlow.asStateFlow()

  @Volatile
  private var cachedActiveToken: String? = null

  init {
    refreshState()
  }

  fun getActiveToken(): String? = cachedActiveToken

  @Synchronized
  fun saveAccount(account: StoredAccount, token: String) {
    val records = loadRecords().toMutableList()
    records.removeAll { it.id == account.id || it.login.equals(account.login, ignoreCase = true) }
    records.add(
      0,
      AccountRecord(
        id = account.id,
        login = account.login,
        name = account.name,
        avatarUrl = account.avatarUrl,
        token = token,
      ),
    )
    persistRecords(records, activeId = account.id)
    refreshState()
  }

  @Synchronized
  fun switchAccount(accountId: Long) {
    val records = loadRecords()
    if (records.any { it.id == accountId }) {
      prefs.edit().putLong(KEY_ACTIVE_ID, accountId).apply()
      refreshState()
    }
  }

  @Synchronized
  fun removeAccount(accountId: Long) {
    val records = loadRecords().filterNot { it.id == accountId }
    val nextActive =
      if (prefs.getLong(KEY_ACTIVE_ID, -1L) == accountId) records.firstOrNull()?.id ?: -1L
      else prefs.getLong(KEY_ACTIVE_ID, -1L)
    persistRecords(records, activeId = nextActive)
    refreshState()
  }

  @Synchronized
  fun clearActiveSession() {
    val activeId = prefs.getLong(KEY_ACTIVE_ID, -1L)
    if (activeId != -1L) {
      removeAccount(activeId)
    }
  }

  private fun refreshState() {
    val records = loadRecords()
    val activeId = prefs.getLong(KEY_ACTIVE_ID, -1L)
    val active = records.firstOrNull { it.id == activeId } ?: records.firstOrNull()
    cachedActiveToken = active?.token
    _accountsFlow.value =
      records.map { StoredAccount(id = it.id, login = it.login, name = it.name, avatarUrl = it.avatarUrl) }
    _activeAccountFlow.value =
      active?.let { StoredAccount(id = it.id, login = it.login, name = it.name, avatarUrl = it.avatarUrl) }
  }

  private fun loadRecords(): List<AccountRecord> {
    val raw = prefs.getString(KEY_ACCOUNTS_JSON, null) ?: return emptyList()
    return runCatching { json.decodeFromString<List<AccountRecord>>(raw) }.getOrDefault(emptyList())
  }

  private fun persistRecords(records: List<AccountRecord>, activeId: Long) {
    prefs
      .edit()
      .putString(KEY_ACCOUNTS_JSON, json.encodeToString(records))
      .putLong(KEY_ACTIVE_ID, activeId)
      .apply()
  }

  companion object {
    private const val PREFS_NAME = "glassgit_secure_tokens"
    private const val KEY_ACCOUNTS_JSON = "accounts_json"
    private const val KEY_ACTIVE_ID = "active_account_id"
  }
}
