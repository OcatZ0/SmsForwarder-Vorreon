package net.filltech.smsforwarder.data

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import net.filltech.smsforwarder.core.Rule

private const val MAX_HISTORY = 200

object Store {
    private val _changes = MutableStateFlow(0L)
    val changes: StateFlow<Long> = _changes

    @Synchronized fun rules(ctx: Context): List<Rule> = read(ctx, "rules.json", JsonCodec::rulesFromJson)

    @Synchronized fun saveRule(ctx: Context, rule: Rule) =
        if (rule.id == 0L) writeRules(ctx, rules(ctx) + rule.copy(id = System.currentTimeMillis()))
        else writeRules(ctx, rules(ctx).map { if (it.id == rule.id) rule else it })

    @Synchronized fun deleteRule(ctx: Context, id: Long) = writeRules(ctx, rules(ctx).filter { it.id != id })

    @Synchronized fun history(ctx: Context): List<HistoryEntry> =
        read(ctx, "history.json", JsonCodec::historyFromJson)

    @Synchronized fun addHistory(ctx: Context, entry: HistoryEntry) =
        writeHistory(ctx, (listOf(entry) + history(ctx)).take(MAX_HISTORY))

    @Synchronized fun setStatus(ctx: Context, historyId: Long, phone: String, status: DestinationStatus) =
        writeHistory(ctx, history(ctx).map { if (it.id == historyId) it.copy(statuses = it.statuses + (phone to status)) else it })

    private fun writeRules(ctx: Context, rules: List<Rule>) = write(ctx, "rules.json", JsonCodec.rulesToJson(rules))

    private fun writeHistory(ctx: Context, history: List<HistoryEntry>) = write(ctx, "history.json", JsonCodec.historyToJson(history))

    // Only a missing file means "empty". A file that fails to parse (for example after a format change) throws,
    // so add/delete never overwrite it with a near-empty list and wipe the user's data.
    private fun <T> read(ctx: Context, name: String, parse: (String) -> List<T>): List<T> {
        val bytes = try {
            AtomicFile(File(ctx.filesDir, name)).readFully()
        } catch (e: FileNotFoundException) {
            return emptyList()
        }
        return parse(String(bytes))
    }

    // AtomicFile syncs to disk before replacing, so a power cut never leaves an empty file.
    private fun write(ctx: Context, name: String, json: String) {
        val file = AtomicFile(File(ctx.filesDir, name))
        val out = file.startWrite()
        try {
            out.write(json.toByteArray())
            file.finishWrite(out)
        } catch (e: IOException) {
            file.failWrite(out)
            throw e
        }
        _changes.value = _changes.value + 1
    }
}
