package com.movtery.zalithlauncher.ui.screens.content

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.game.version.installed.Version
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

// ---------- Задание дня и серия ----------

/** Задание проверяется по статистике Minecraft */
private class DailyTask(
    val text: String,
    val category: String,
    val keys: List<String>,
    val need: Long,
    val unit: Long = 1
)

private fun ids(vararg names: String) = names.map { "minecraft:$it" }

private val dailyTasks = listOf(
    DailyTask("Добудь 10 железной руды.", "mined", ids("iron_ore", "deepslate_iron_ore"), 10),
    DailyTask("Поймай 5 рыб.", "custom", ids("fish_caught"), 5),
    DailyTask("Скрафти щит.", "crafted", ids("shield"), 1),
    DailyTask("Добудь 30 брёвен.", "mined", ids("oak_log", "birch_log", "spruce_log", "jungle_log", "acacia_log", "dark_oak_log", "mangrove_log", "cherry_log"), 30),
    DailyTask("Скрафти торт.", "crafted", ids("cake"), 1),
    DailyTask("Проплыви на лодке 300 блоков.", "custom", ids("boat_one_cm"), 300, 100),
    DailyTask("Найди и подбери алмаз.", "picked_up", ids("diamond"), 1),
    DailyTask("Скрести двух животных.", "custom", ids("animals_bred"), 1),
    DailyTask("Победи 5 зомби.", "killed", ids("zombie"), 5),
    DailyTask("Испеки 10 хлеба.", "crafted", ids("bread"), 10),
    DailyTask("Пробеги 500 блоков.", "custom", ids("sprint_one_cm"), 500, 100),
    DailyTask("Добудь 64 камня.", "mined", ids("stone", "deepslate"), 64)
)

/** Сумма значения по всем мирам выбранной версии */
private fun statTotal(version: Version, task: DailyTask): Long {
    var total = 0L
    File(version.getGameDir(), "saves").listFiles()?.forEach { world ->
        File(world, "stats").listFiles()?.forEach { file ->
            runCatching {
                val category = org.json.JSONObject(file.readText())
                    .optJSONObject("stats")?.optJSONObject("minecraft:${task.category}")
                task.keys.forEach { total += category?.optLong(it) ?: 0L }
            }
        }
    }
    return total
}

/** Запоминает, сколько было до задания, и возвращает прогресс за сегодня */
internal fun dailyProgress(context: Context, version: Version): Long {
    val day = today()
    val task = taskOfDay(day)
    val store = context.getSharedPreferences("tir", Context.MODE_PRIVATE)
    val key = "daily_base_${version.getVersionName()}"
    val saved = store.getString(key, null)?.split(":")
    val total = statTotal(version, task)
    if (saved == null || saved[0].toLong() != day) {
        store.edit().putString(key, "$day:$total").apply()
        return 0
    }
    return (total - saved[1].toLong()).coerceAtLeast(0) / task.unit
}

private fun today(): Long {
    val now = System.currentTimeMillis()
    return (now + TimeZone.getDefault().getOffset(now)) / 86_400_000L
}

private fun taskOfDay(day: Long) = dailyTasks[(day % dailyTasks.size).toInt()]

private fun badge(streak: Int) = when {
    streak >= 30 -> "🏆 Легенда TIR"
    streak >= 7 -> "🥇 Неделя подряд"
    streak >= 3 -> "🥉 Три дня подряд"
    else -> "Значок откроется на 3-й день"
}

// ---------- Бэкап миров ----------

private fun backupsDir(context: Context) =
    File(context.getExternalFilesDir(null), "tir_backups").apply { mkdirs() }

private fun backupWorld(context: Context, world: File): String {
    val date = SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.US).format(Date())
    val target = File(backupsDir(context), "${world.name} $date.zip")
    val part = File(target.path + ".part")
    try {
        ZipOutputStream(part.outputStream().buffered()).use { zip ->
            world.walkTopDown()
                .filter { it.isFile && it.name != "session.lock" }
                .forEach { file ->
                    zip.putNextEntry(ZipEntry(file.relativeTo(world).invariantSeparatorsPath))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
        }
        check(part.renameTo(target))
    } finally {
        part.delete()
    }
    return "Сохранено: ${target.nameWithoutExtension}"
}

/** Восстанавливает в новый мир, старый не трогает */
private fun restoreWorld(backup: File, saves: File): String {
    var folder = File(saves, backup.nameWithoutExtension)
    var number = 2
    while (folder.exists()) folder = File(saves, "${backup.nameWithoutExtension} ($number)").also { number++ }
    folder.mkdirs()
    val root = folder.canonicalPath + File.separator
    ZipInputStream(backup.inputStream().buffered()).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            val file = File(folder, entry.name)
            if (entry.isDirectory || !file.canonicalPath.startsWith(root)) continue
            file.parentFile?.mkdirs()
            file.outputStream().use { zip.copyTo(it) }
        }
    }
    return "Восстановлено в мир «${folder.name}»."
}

@Composable
internal fun TirDaily(version: Version?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { context.getSharedPreferences("tir", Context.MODE_PRIVATE) }
    var dialog by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var lastDone by remember { mutableStateOf(store.getLong("daily_day", -10L)) }
    var savedStreak by remember { mutableStateOf(store.getInt("daily_streak", 0)) }

    val day = today()
    val streak = if (lastDone >= day - 1) savedStreak else 0

    Row(modifier = Modifier.height(36.dp)) {
        TextButton(onClick = {
            version?.let { runCatching { dailyProgress(context, it) } }
            message = ""
            dialog = "task"
        }) { Text("Задание 🔥$streak", maxLines = 1, softWrap = false) }
        TextButton(onClick = { message = ""; dialog = "backup" }) { Text("Бэкап", maxLines = 1, softWrap = false) }
    }

    if (dialog.isEmpty()) return

    AlertDialog(
        onDismissRequest = { dialog = "" },
        title = { Text(if (dialog == "task") "Задание дня" else "Бэкап миров") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (dialog == "task") {
                    val task = taskOfDay(day)
                    Text(task.text, style = MaterialTheme.typography.titleMedium)
                    Text("Серия дней: $streak. ${badge(streak)}")
                    Text("Поиграйте, выйдите из мира и нажмите «Проверить».")
                    Text(message)
                    Button(enabled = lastDone != day && version != null, onClick = {
                        val done = runCatching { dailyProgress(context, version!!) }.getOrDefault(0L)
                        if (done >= task.need) {
                            val next = streak + 1
                            store.edit().putLong("daily_day", day).putInt("daily_streak", next).apply()
                            lastDone = day
                            savedStreak = next
                            message = "Задание засчитано!"
                        } else {
                            message = "Пока $done из ${task.need}."
                        }
                    }) { Text(if (lastDone == day) "Выполнено ✓" else "Проверить") }
                    OutlinedButton(onClick = {
                        val text = "Вызываю тебя в TIRlauncher! Задание дня: ${taskOfDay(day).text} " +
                                "Моя серия: $streak 🔥 Кто сделает быстрее?"
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, text)
                        context.startActivity(Intent.createChooser(send, "Вызов другу"))
                    }) { Text("Вызов другу") }
                } else {
                    Text("Перед бэкапом выйдите из игры.")
                    Text(message)
                    val saves = version?.let { File(it.getGameDir(), "saves") }
                    val worlds = saves?.listFiles()?.filter { it.isDirectory }.orEmpty()
                    val backups = backupsDir(context).listFiles()
                        ?.filter { it.name.endsWith(".zip") }?.sortedByDescending { it.lastModified() }.orEmpty()

                    fun run(action: () -> String) {
                        busy = true
                        message = "Подождите…"
                        scope.launch {
                            message = withContext(Dispatchers.IO) {
                                runCatching(action).getOrElse { "Не получилось. Проверьте свободное место." }
                            }
                            busy = false
                        }
                    }

                    if (worlds.isEmpty()) Text("В этой версии пока нет миров.")
                    worlds.forEach { world ->
                        Button(enabled = !busy, onClick = { run { backupWorld(context, world) } }) {
                            Text("Сохранить «${world.name}»")
                        }
                    }
                    backups.forEach { backup ->
                        Text(backup.nameWithoutExtension, style = MaterialTheme.typography.bodySmall)
                        Row {
                            TextButton(enabled = !busy && saves != null, onClick = {
                                run { restoreWorld(backup, saves!!) }
                            }) { Text("Восстановить") }
                            TextButton(enabled = !busy, onClick = {
                                backup.delete()
                                message = "Бэкап удалён."
                            }) { Text("Удалить") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { dialog = "" }) { Text("Закрыть") } }
    )
}
