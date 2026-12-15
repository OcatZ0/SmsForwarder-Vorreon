package net.filltech.smsforwarder.data

import android.content.Context
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import net.filltech.smsforwarder.core.Rule

private const val MAX_HISTORY = 200

object Store {
    private val _changes = MutableStateFlow(0L)
    val changes: StateFlow<Long> = _changes

    @Synchronized fun rules(ctx: Context): List<Rule> = read(ctx, "rules.json")?.let(JsonCodec::rulesFromJson) ?: emptyList()

    @Synchronized fun addRule(ctx: Context, rule: Rule) =
        writeRules(ctx, rules(ctx) + rule.copy(id = System.currentTimeMillis()))

    @Synchronized fun deleteRule(ctx: Context, id: Long) = writeRules(ctx, rules(ctx).filter { it.id != id })

    @Synchronized fun history(ctx: Context): List<HistoryEntry> =
        read(ctx, "history.json")?.let(JsonCodec::historyFromJson) ?: emptyList()

    @Synchronized fun addHistory(ctx: Context, entry: HistoryEntry) =
        writeHistory(ctx, (listOf(entry) + history(ctx)).take(MAX_HISTORY))

    @Synchronized fun setStatus(ctx: Context, historyId: Long, phone: String, status: DestinationStatus) =
        writeHistory(ctx, history(ctx).map { if (it.id == historyId) it.copy(statuses = it.statuses + (phone to status)) else it })

    private fun writeRules(ctx: Context, rules: List<Rule>) = write(ctx, "rules.json", JsonCodec.rulesToJson(rules))

    private fun writeHistory(ctx: Context, history: List<HistoryEntry>) = write(ctx, "history.json", JsonCodec.historyToJson(history))

    private fun read(ctx: Context, name: String): String? = File(ctx.filesDir, name).takeIf { it.exists() }?.readText()

    // Write to a temp file then rename, so a crash mid-write never leaves a half-written rules file.
    private fun write(ctx: Context, name: String, json: String) {
        val tmp = File(ctx.filesDir, "$name.tmp")
        tmp.writeText(json)
        tmp.renameTo(File(ctx.filesDir, name))
        _changes.value = _changes.value + 1
    }
}
