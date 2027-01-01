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

private val dailyTasks = listOf(
    "Построй мост длиной 30 блоков.",
    "Приручи волка или кошку.",
    "Добудь 10 железных слитков.",
    "Построй дом только из дерева.",
    "Поймай 5 рыб.",
    "Вырасти и собери 20 пшеницы.",
    "Найди деревню.",
    "Сделай себе щит и отбей стрелу.",
    "Построй башню высотой 25 блоков.",
    "Добудь алмаз.",
    "Приготовь торт.",
    "Проплыви на лодке 500 блоков.",
    "Построй маяк из камня и факелов.",
    "Заведи ферму из двух коров."
)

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
        TextButton(onClick = { dialog = "task" }) { Text("Задание 🔥$streak", maxLines = 1, softWrap = false) }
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
                    Text(taskOfDay(day), style = MaterialTheme.typography.titleMedium)
                    Text("Серия дней: $streak. ${badge(streak)}")
                    Button(enabled = lastDone != day, onClick = {
                        val next = streak + 1
                        store.edit().putLong("daily_day", day).putInt("daily_streak", next).apply()
                        lastDone = day
                        savedStreak = next
                    }) { Text(if (lastDone == day) "Выполнено ✓" else "Я выполнил") }
                    OutlinedButton(onClick = {
                        val text = "Вызываю тебя в TIRlauncher! Задание дня: ${taskOfDay(day)} " +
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
