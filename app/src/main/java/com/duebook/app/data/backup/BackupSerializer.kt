package com.duebook.app.data.backup

import com.duebook.app.data.local.LedgerEntity
import com.duebook.app.data.local.LedgerEntryEntity
import com.duebook.app.data.local.ProfileEntity
import com.duebook.app.model.EntryType
import com.duebook.app.model.LedgerCategory
import com.duebook.app.model.SortOrder
import com.duebook.app.model.ThemeMode
import com.duebook.app.util.Money
import org.json.JSONArray
import org.json.JSONObject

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
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val sortOrder: SortOrder = SortOrder.HIGHEST_DUE
)

object BackupSerializer {
    const val CURRENT_SCHEMA_VERSION = 2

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
            put("themeMode", (profile?.themeMode ?: ThemeMode.SYSTEM).name)
            put("sortOrder", (profile?.sortOrder ?: SortOrder.HIGHEST_DUE).name)
        }
        root.put("profile", profileJson)

        val ledgersArray = JSONArray()
        for (ledger in ledgers) {
            ledgersArray.put(
                JSONObject().apply {
                    put("id", ledger.id)
                    put("name", ledger.name)
                    put("category", ledger.category.name)
                    if (!ledger.phone.isNullOrBlank()) put("phone", ledger.phone)
                    if (!ledger.address.isNullOrBlank()) put("address", ledger.address)
                    if (!ledger.note.isNullOrBlank()) put("note", ledger.note)
                    put("openingDuePaisa", ledger.openingDuePaisa)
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
                    put("type", entry.type.name)
                    put("amountPaisa", entry.amountPaisa)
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
        val schemaVersion = root.optInt("schemaVersion", CURRENT_SCHEMA_VERSION)
        val updatedAtMillis = root.optLong("updatedAtMillis", 0L)

        val profileObj = root.optJSONObject("profile")
        val profile = if (profileObj != null) {
            BackupProfile(
                displayName = profileObj.optString("displayName").trim().take(50),
                bio = profileObj.optString("bio").trim().take(100),
                themeMode = ThemeMode.fromRaw(profileObj.optString("themeMode")),
                sortOrder = SortOrder.fromRaw(profileObj.optString("sortOrder"))
            )
        } else {
            BackupProfile()
        }

        val ledgersArray = root.optJSONArray("ledgers") ?: JSONArray()
        val ledgers = mutableListOf<LedgerEntity>()
        val validLedgerIds = mutableSetOf<String>()
        for (i in 0 until ledgersArray.length()) {
            val obj = ledgersArray.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val name = obj.optString("name").trim()
            if (id.isEmpty() || name.isEmpty()) continue
            if (!validLedgerIds.add(id)) continue

            val now = System.currentTimeMillis()
            val openingDuePaisa = obj.optLong("openingDuePaisa", 0L)
                .coerceIn(0L, Money.MAX_SINGLE_AMOUNT_PAISA)
            ledgers.add(
                LedgerEntity(
                    id = id,
                    name = name,
                    category = LedgerCategory.fromRaw(obj.optString("category")),
                    phone = obj.optStringOrNull("phone"),
                    address = obj.optStringOrNull("address"),
                    note = obj.optStringOrNull("note"),
                    openingDuePaisa = openingDuePaisa,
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
            val amountPaisa = obj.optLong("amountPaisa", 0L)
            if (id.isEmpty() || ledgerId !in validLedgerIds || amountPaisa <= 0L) continue
            if (amountPaisa > Money.MAX_SINGLE_AMOUNT_PAISA) continue
            if (!seenEntryIds.add(id)) continue

            val now = System.currentTimeMillis()
            entries.add(
                LedgerEntryEntity(
                    id = id,
                    ledgerId = ledgerId,
                    type = EntryType.fromRaw(obj.optString("type")),
                    amountPaisa = amountPaisa,
                    expression = obj.optStringOrNull("expression"),
                    note = obj.optStringOrNull("note"),
                    entryDateMillis = obj.optLong("entryDateMillis", now).coerceAtLeast(1L),
                    createdAtMillis = obj.optLong("createdAtMillis", now).coerceAtLeast(1L),
                    updatedAtMillis = obj.optLong("updatedAtMillis", now).coerceAtLeast(1L)
                )
            )
        }

        return BackupPayload(
            schemaVersion = schemaVersion,
            updatedAtMillis = updatedAtMillis,
            profile = profile,
            ledgers = ledgers,
            entries = entries
        )
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).trim().takeIf { it.isNotEmpty() }
    }
}
