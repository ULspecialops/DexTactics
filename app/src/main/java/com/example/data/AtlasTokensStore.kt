package com.example.data

import android.content.Context
import com.example.domain.AtlasTeamToken
import com.example.domain.AtlasTeamTokenCodec

/**
 * Lightweight offline SharedPreferences persistence for per-region multi-team Atlas tokens
 * (positions, custom symbols, colors, and currently selected team).
 */
object AtlasTokensStore {
    private const val PREFS_NAME = "dex_tactics_atlas_tokens_v1"
    private const val KEY_PREFIX_TOKENS = "tokens_"
    private const val KEY_PREFIX_SELECTED = "selected_"
    private val lock = Any()

    fun loadTokens(context: Context, regionId: String): List<AtlasTeamToken> = synchronized(lock) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("$KEY_PREFIX_TOKENS$regionId", "").orEmpty()
        AtlasTeamTokenCodec.decode(raw)
    }

    fun saveTokens(context: Context, regionId: String, tokens: List<AtlasTeamToken>) = synchronized(lock) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString("$KEY_PREFIX_TOKENS$regionId", AtlasTeamTokenCodec.encode(tokens)).apply()
    }

    fun loadSelectedTeamId(context: Context, regionId: String): Long? = synchronized(lock) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "$KEY_PREFIX_SELECTED$regionId"
        if (prefs.contains(key)) prefs.getLong(key, AtlasTeamTokenCodec.FALLBACK_PARTY_ID) else null
    }

    fun saveSelectedTeamId(context: Context, regionId: String, teamId: Long) = synchronized(lock) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong("$KEY_PREFIX_SELECTED$regionId", teamId).apply()
    }

    fun removeTeamFromAllRegions(context: Context, teamId: Long) = synchronized(lock) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        val all = prefs.all
        for ((key, value) in all) {
            if (key.startsWith(KEY_PREFIX_TOKENS) && value is String) {
                val filtered = AtlasTeamTokenCodec.decode(value).filterNot { it.teamId == teamId }
                editor.putString(key, AtlasTeamTokenCodec.encode(filtered))
            } else if (key.startsWith(KEY_PREFIX_SELECTED) && value is Long && value == teamId) {
                editor.remove(key)
            }
        }
        editor.apply()
    }

    fun deleteRegionKeys(context: Context, regionId: String) = synchronized(lock) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove("$KEY_PREFIX_TOKENS$regionId")
            .remove("$KEY_PREFIX_SELECTED$regionId")
            .apply()
    }
}
