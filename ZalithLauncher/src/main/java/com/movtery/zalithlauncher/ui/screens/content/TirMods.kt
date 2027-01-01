package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.game.version.installed.Version
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------- Журнал модов ----------

private fun modsDir(version: Version) = File(version.getGameDir(), "mods")

private fun journalFile(version: Version) = File(version.getVersionPath(), "tir_mods.json")

/** Имя мода без .disabled -> включён ли он */
private fun currentMods(version: Version): Map<String, Boolean> =
    modsDir(version).listFiles()
        ?.filter { it.isFile && (it.name.endsWith(".jar") || it.name.endsWith(".jar.disabled")) }
        ?.associate { it.name.removeSuffix(".disabled") to it.name.endsWith(".jar") }
        .orEmpty()

private fun readJournal(version: Version): JSONObject =
    runCatching { JSONObject(journalFile(version).readText()) }.getOrDefault(JSONObject())

private fun JSONArray?.strings(): List<String> =
    if (this == null) emptyList() else (0 until length()).map { getString(it) }

/** Сравнивает папку модов с прошлым разом и записывает, что изменилось */
internal fun recordMods(version: Version) {
    val journal = readJournal(version)
    val now = currentMods(version)
    val old = journal.optJSONObject("state")
    val log = journal.optJSONArray("log") ?: JSONArray()
    if (old != null) {
        val before = old.keys().asSequence().associateWith { old.getBoolean(it) }
        val added = now.keys - before.keys
        val removed = before.keys - now.keys
        val off = now.keys.filter { before[it] == true && now[it] == false }
        val on = now.keys.filter { before[it] == false && now[it] == true }
        if (added.isNotEmpty() || removed.isNotEmpty() || off.isNotEmpty() || on.isNotEmpty()) {
            log.put(
                JSONObject()
                    .put("time", System.currentTimeMillis())
                    .put("added", JSONArray(added.toList()))
                    .put("removed", JSONArray(removed.toList()))
                    .put("off", JSONArray(off))
                    .put("on", JSONArray(on))
            )
        }
    }
    val state = JSONObject()
    now.forEach { (name, enabled) -> state.put(name, enabled) }
    while (log.length() > 30) log.remove(0)
    journalFile(version).writeText(JSONObject().put("state", state).put("log", log).toString())
}

/** Откат записи: добавленные моды отключаются, отключённые включаются обратно */
private fun rollback(version: Version, entry: JSONObject): String {
    val dir = modsDir(version)
    var changed = 0
    (entry.optJSONArray("added").strings() + entry.optJSONArray("on").strings()).forEach { name ->
        val file = File(dir, name)
        if (file.isFile && file.renameTo(File(dir, "$name.disabled"))) changed++
    }
    entry.optJSONArray("off").strings().forEach { name ->
        val file = File(dir, "$name.disabled")
        if (file.isFile && file.renameTo(File(dir, name))) changed++
    }
    recordMods(version)
    val lost = entry.optJSONArray("removed").strings()
    return "Изменено модов: $changed." +
            if (lost.isEmpty()) "" else "\nУдалённые файлы вернуть нельзя: ${lost.joinToString()}"
}

private fun describe(entry: JSONObject): String {
    val date = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(entry.getLong("time")))
    val parts = listOf("added" to "Добавлены", "removed" to "Удалены", "off" to "Отключены", "on" to "Включены")
        .mapNotNull { (key, title) ->
            val list = entry.optJSONArray(key).strings()
            if (list.isEmpty()) null else "$title: ${list.joinToString()}"
        }
    return "$date\n" + parts.joinToString("\n")
}

// ---------- Наборы модов ----------

private val modSets = listOf(
    "PvP" to listOf("sodium", "zoomify", "appleskin"),
    "Стройка" to listOf("worldedit", "jade", "zoomify"),
    "Выживание с картой" to listOf("xaeros-minimap", "xaeros-world-map", "jade", "appleskin")
)

@Composable
internal fun TirModTools(version: Version?) {
    val scope = rememberCoroutineScope()
    var dialog by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }

    Row(modifier = Modifier.height(36.dp)) {
        TextButton(enabled = version != null, onClick = {
            message = ""
            runCatching { recordMods(version!!) }
            refresh++
            dialog = "log"
        }) { Text("Журнал", maxLines = 1, softWrap = false) }
        TextButton(enabled = version != null, onClick = { message = ""; dialog = "sets" }) {
            Text("Наборы", maxLines = 1, softWrap = false)
        }
    }

    if (dialog.isEmpty() || version == null) return

    AlertDialog(
        onDismissRequest = { dialog = "" },
        title = { Text(if (dialog == "log") "Журнал модов" else "Наборы модов") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(message)
                if (dialog == "log") {
                    val entries = remember(refresh, version) {
                        val log = readJournal(version).optJSONArray("log") ?: JSONArray()
                        (0 until log.length()).map { log.getJSONObject(it) }.reversed()
                    }
                    if (entries.isEmpty()) Text("Пока изменений нет. Журнал начинает запись с этого момента.")
                    entries.forEach { entry ->
                        Text(describe(entry), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = {
                            message = runCatching { rollback(version, entry) }.getOrElse { "Не удалось откатить." }
                            refresh++
                        }) { Text("Откатить") }
                    }
                } else {
                    Text("Моды скачаются в выбранную версию. На серверах проверьте правила: карта и зум там могут быть запрещены.")
                    modSets.forEach { (title, mods) ->
                        Button(enabled = !busy, onClick = {
                            val info = version.getVersionInfo()
                            val loader = info?.primaryLoader?.loader?.displayName?.lowercase()
                            if (loader == null) {
                                message = "Нужна версия с Fabric, NeoForge или Forge."
                            } else {
                                busy = true
                                message = "Скачиваю…"
                                scope.launch {
                                    message = withContext(Dispatchers.IO) {
                                        runCatching {
                                            recordMods(version)
                                            val result = installOptimizationMods(
                                                modsDir(version), loader, info.minecraftVersion, mods
                                            )
                                            recordMods(version)
                                            result
                                        }.getOrElse { "Не получилось скачать. Проверьте интернет." }
                                    }
                                    busy = false
                                }
                            }
                        }) { Text(title) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { dialog = "" }) { Text("Закрыть") } }
    )
}
