package com.duebook.app.data.backup

import com.duebook.app.data.local.LedgerEntity
import com.duebook.app.data.local.LedgerEntryEntity
import com.duebook.app.data.local.ProfileEntity
import com.duebook.app.model.EntryType
import com.duebook.app.model.LedgerCategory
import com.duebook.app.model.SortOrder
import com.duebook.app.model.ThemeMode
import com.duebook.app.util.ExpressionEvaluator.roundToCents
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max

data class BackupPayload(
    val schemaVersion: Int,
    val updatedAtMillis: Long,
    val profile: BackupProfile,
    val ledgers: List<LedgerEntity>,
    val entries: List<LedgerEntryEntity>
)

data class BackupProfile(
    val displayName: String = "",
    val bio: String = "",
    val themeMode: String = ThemeMode.SYSTEM.name,
    val sortOrder: String = SortOrder.HIGHEST_DUE.name,
    val compactCards: Boolean = false
)

object BackupSerializer {
    const val CURRENT_SCHEMA_VERSION = 1

    fun serialize(
        profile: ProfileEntity?,
        ledgers: List<LedgerEntity>,
        entries: List<LedgerEntryEntity>,
        updatedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", CURRENT_SCHEMA_VERSION)
        root.put("updatedAtMillis", updatedAtMillis)

        val profileJson = JSONObject().apply {
            put("displayName", profile?.displayName.orEmpty())
            put("bio", profile?.bio.orEmpty())
            put("themeMode", profile?.themeMode ?: ThemeMode.SYSTEM.name)
            put("sortOrder", profile?.sortOrder ?: SortOrder.HIGHEST_DUE.name)
            put("compactCards", profile?.compactCards ?: false)
        }
        root.put("profile", profileJson)

        val ledgersArray = JSONArray()
        for (ledger in ledgers) {
            ledgersArray.put(
                JSONObject().apply {
                    put("id", ledger.id)
                    put("name", ledger.name)
                    put("category", ledger.category)
                    if (!ledger.phone.isNullOrBlank()) put("phone", ledger.phone)
                    if (!ledger.address.isNullOrBlank()) put("address", ledger.address)
                    if (!ledger.note.isNullOrBlank()) put("note", ledger.note)
                    put("openingDue", roundToCents(ledger.openingDue))
                    put("totalDueAdded", roundToCents(ledger.totalDueAdded))
                    put("totalPaid", roundToCents(ledger.totalPaid))
                    put("createdAtMillis", ledger.createdAtMillis)
                    put("updatedAtMillis", ledger.updatedAtMillis)
                }
            )
        }
        root.put("ledgers", ledgersArray)

        val entriesArray = JSONArray()
        for (entry in entries) {
            entriesArray.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("ledgerId", entry.ledgerId)
                    put("type", entry.type)
                    put("amount", roundToCents(entry.amount))
                    if (!entry.expression.isNullOrBlank()) put("expression", entry.expression)
                    if (!entry.note.isNullOrBlank()) put("note", entry.note)
                    put("entryDateMillis", entry.entryDateMillis)
                    put("createdAtMillis", entry.createdAtMillis)
                    put("updatedAtMillis", entry.updatedAtMillis)
                }
            )
        }
        root.put("entries", entriesArray)

        return root.toString()
    }

    fun deserialize(rawJson: String): BackupPayload {
        val root = JSONObject(rawJson)
        val schemaVersion = root.optInt("schemaVersion", 1)
        val updatedAtMillis = root.optLong("updatedAtMillis", 0L)

        val profileObj = root.optJSONObject("profile")
        val profile = if (profileObj != null) {
            BackupProfile(
                displayName = profileObj.optString("displayName").trim().take(50),
                bio = profileObj.optString("bio").trim().take(100),
                themeMode = ThemeMode.fromRaw(profileObj.optString("themeMode")).name,
                sortOrder = SortOrder.fromRaw(profileObj.optString("sortOrder")).name,
                compactCards = profileObj.optBoolean("compactCards", false)
            )
        } else {
            BackupProfile()
        }

        val ledgersArray = root.optJSONArray("ledgers") ?: JSONArray()
        val rawLedgers = mutableListOf<LedgerEntity>()
        val validLedgerIds = mutableSetOf<String>()
        for (i in 0 until ledgersArray.length()) {
            val obj = ledgersArray.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val name = obj.optString("name").trim()
            if (id.isEmpty() || name.isEmpty()) continue
            if (!validLedgerIds.add(id)) continue

            val now = System.currentTimeMillis()
            rawLedgers.add(
                LedgerEntity(
                    id = id,
                    name = name,
                    category = LedgerCategory.fromRaw(obj.optString("category")).name,
                    phone = obj.optStringOrNull("phone"),
                    address = obj.optStringOrNull("address"),
                    note = obj.optStringOrNull("note"),
                    openingDue = max(0.0, roundToCents(obj.optDouble("openingDue", 0.0))),
                    totalDueAdded = max(0.0, roundToCents(obj.optDouble("totalDueAdded", 0.0))),
                    totalPaid = max(0.0, roundToCents(obj.optDouble("totalPaid", 0.0))),
                    createdAtMillis = obj.optLong("createdAtMillis", now).coerceAtLeast(1L),
                    updatedAtMillis = obj.optLong("updatedAtMillis", now).coerceAtLeast(1L)
                )
            )
        }

        val entriesArray = root.optJSONArray("entries") ?: JSONArray()
        val entries = mutableListOf<LedgerEntryEntity>()
        val seenEntryIds = mutableSetOf<String>()
        for (i in 0 until entriesArray.length()) {
            val obj = entriesArray.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val ledgerId = obj.optString("ledgerId").trim()
            val amount = roundToCents(obj.optDouble("amount", 0.0))
            if (id.isEmpty() || ledgerId !in validLedgerIds || amount <= 0.0) continue
            if (!seenEntryIds.add(id)) continue

            val now = System.currentTimeMillis()
            val entryDate = obj.optLong("entryDateMillis", now).coerceAtLeast(1L)
            entries.add(
                LedgerEntryEntity(
                    id = id,
                    ledgerId = ledgerId,
                    type = EntryType.fromRaw(obj.optString("type")).name,
                    amount = amount,
                    expression = obj.optStringOrNull("expression"),
                    note = obj.optStringOrNull("note"),
                    entryDateMillis = entryDate,
                    createdAtMillis = obj.optLong("createdAtMillis", now).coerceAtLeast(1L),
                    updatedAtMillis = obj.optLong("updatedAtMillis", now).coerceAtLeast(1L)
                )
            )
        }

        // Always recompute ledger totals from the validated entries for strict consistency
        val entriesByLedger = entries.groupBy { it.ledgerId }
        val normalizedLedgers = rawLedgers.map { ledger ->
            var dueAdded = 0.0
            var paid = 0.0
            entriesByLedger[ledger.id].orEmpty().forEach { entry ->
                if (entry.type == EntryType.DUE.name) dueAdded += entry.amount else paid += entry.amount
            }
            ledger.copy(
                totalDueAdded = max(0.0, roundToCents(dueAdded)),
                totalPaid = max(0.0, roundToCents(paid))
            )
        }

        return BackupPayload(
            schemaVersion = schemaVersion,
            updatedAtMillis = updatedAtMillis,
            profile = profile,
            ledgers = normalizedLedgers,
            entries = entries
        )
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).trim().takeIf { it.isNotEmpty() }
    }
}
