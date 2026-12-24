package com.example.data

import android.content.Context
import com.example.domain.SessionWalletSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight, strictly offline persistence for Poké Dollars, Poké Mart bag quantities,
 * and the Active Session Strip expanded state. Avoids Room schema churn so v14 saves stay intact.
 */
class SessionWalletStore(context: Context) {

    private val lock = Any()
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(readSnapshot())
    val state: StateFlow<SessionWalletSnapshot> = _state.asStateFlow()

    private fun readSnapshot(): SessionWalletSnapshot {
        val dollars = prefs.getInt(KEY_DOLLARS, SessionWalletSnapshot.DEFAULT_STARTING_DOLLARS)
            .coerceIn(0, SessionWalletSnapshot.MAX_DOLLARS)
        val rawBag = prefs.getString(KEY_BAG, "").orEmpty()
        val bag = HashMap<String, Int>()
        if (rawBag.isNotBlank()) {
            rawBag.split(';').forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val k = SessionWalletSnapshot.itemKey(pair.substring(0, idx))
                    val v = pair.substring(idx + 1).toIntOrNull() ?: 0
                    if (k.isNotEmpty() && v > 0) bag[k] = v.coerceAtMost(SessionWalletSnapshot.MAX_ITEM_STACK)
                }
            }
        }
        val expanded = prefs.getBoolean(KEY_STRIP_EXPANDED, true)
        val gmInfinite = prefs.getBoolean(KEY_GM_INFINITE_MONEY, false)
        return SessionWalletSnapshot(
            pokeDollars = dollars,
            bagCounts = bag,
            sessionStripExpanded = expanded,
            gmInfiniteMoney = gmInfinite
        )
    }

    private fun persistLocked(snapshot: SessionWalletSnapshot) {
        val serializedBag = snapshot.bagCounts.entries
            .map { SessionWalletSnapshot.itemKey(it.key) to it.value }
            .filter { (key, qty) -> key.isNotEmpty() && qty > 0 }
            .joinToString(";") { (key, qty) -> "$key=$qty" }
        prefs.edit()
            .putInt(KEY_DOLLARS, snapshot.pokeDollars)
            .putString(KEY_BAG, serializedBag)
            .putBoolean(KEY_STRIP_EXPANDED, snapshot.sessionStripExpanded)
            .putBoolean(KEY_GM_INFINITE_MONEY, snapshot.gmInfiniteMoney)
            .apply()
        _state.value = snapshot
    }

    fun earnDollars(amount: Int): Int = synchronized(lock) {
        val cur = _state.value
        val next = SessionWalletSnapshot.earn(cur, amount)
        val delta = next.pokeDollars - cur.pokeDollars
        if (delta > 0) persistLocked(next)
        delta
    }

    fun setDollars(amount: Int): Int = synchronized(lock) {
        val next = SessionWalletSnapshot.setDollars(_state.value, amount)
        persistLocked(next)
        next.pokeDollars
    }

    fun setGmInfiniteMoney(enabled: Boolean) = synchronized(lock) {
        val next = SessionWalletSnapshot.setGmInfiniteMoney(_state.value, enabled)
        persistLocked(next)
    }

    fun purchaseItem(itemName: String, price: Int): Boolean = synchronized(lock) {
        val next = SessionWalletSnapshot.spendAndAddItem(_state.value, itemName, price) ?: return@synchronized false
        persistLocked(next)
        true
    }

    fun consumeItem(itemName: String): Boolean = synchronized(lock) {
        val next = SessionWalletSnapshot.consumeItem(_state.value, itemName) ?: return@synchronized false
        persistLocked(next)
        true
    }

    fun addItem(itemName: String, qty: Int = 1) = synchronized(lock) {
        val key = SessionWalletSnapshot.itemKey(itemName)
        if (key.isEmpty() || qty <= 0) return@synchronized
        val cur = _state.value
        val nextQty = (cur.countOf(key).toLong() + qty.toLong())
            .coerceIn(0L, SessionWalletSnapshot.MAX_ITEM_STACK.toLong()).toInt()
        val nextBag = cur.bagCounts.toMutableMap().apply { put(key, nextQty) }
        persistLocked(cur.copy(bagCounts = nextBag))
    }

    fun setStripExpanded(expanded: Boolean) = synchronized(lock) {
        val next = _state.value.copy(sessionStripExpanded = expanded)
        persistLocked(next)
    }

    companion object {
        private const val PREFS_NAME = "dextactics_session_wallet"
        private const val KEY_DOLLARS = "poke_dollars"
        private const val KEY_BAG = "bag_items"
        private const val KEY_STRIP_EXPANDED = "session_strip_expanded"
        private const val KEY_GM_INFINITE_MONEY = "gm_infinite_money"
    }
}
