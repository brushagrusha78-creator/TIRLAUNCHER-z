package com.movtery.zalithlauncher.ui.screens.content

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.movtery.zalithlauncher.game.version.installed.Version
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Номер этой сборки. Перед новым релизом увеличьте на 1 и сделайте релиз с таким же тегом */
private const val TIR_VERSION = 6
private const val TIR_REPO = "brushagrusha78-creator/TIRLAUNCHER-z"

// ---------- Обновление ----------

private fun findUpdate(): Pair<Int, String>? {
    val connection = URL("https://api.github.com/repos/$TIR_REPO/releases/latest")
        .openConnection() as HttpURLConnection
    connection.connectTimeout = 10000
    connection.readTimeout = 10000
    connection.setRequestProperty("User-Agent", "TIRlauncher")
    val release = JSONObject(connection.inputStream.use { it.readBytes().toString(Charsets.UTF_8) })
    val number = release.getString("tag_name").filter { it.isDigit() }.toIntOrNull() ?: return null
    if (number <= TIR_VERSION) return null

    val assets = release.getJSONArray("assets")
    val apks = (0 until assets.length()).map { assets.getJSONObject(it) }
        .filter { it.getString("name").endsWith(".apk") }
    val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
    val apk = apks.firstOrNull { abi == "arm64-v8a" && it.getString("name").contains("arm64") }
        ?: apks.firstOrNull { a -> listOf("arm", "x86").none { a.getString("name").contains(it) } }
        ?: return null
    return number to apk.getString("browser_download_url")
}

private fun downloadApk(context: Context, link: String, progress: (Float) -> Unit): File {
    val target = File(context.externalCacheDir, "tir_update.apk")
    val connection = URL(link).openConnection() as HttpURLConnection
    connection.connectTimeout = 15000
    connection.readTimeout = 30000
    val total = connection.contentLengthLong
    connection.inputStream.use { input ->
        target.outputStream().use { output ->
            val buffer = ByteArray(65536)
            var done = 0L
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                output.write(buffer, 0, count)
                done += count
                if (total > 0) progress(done.toFloat() / total)
            }
            check(total <= 0 || done == total) { "Incomplete download" }
        }
    }
    return target
}

private fun fileUri(context: Context, file: File) =
    FileProvider.getUriForFile(context, context.packageName + ".provider", file)

@Composable
internal fun TirUpdateScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var error by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        update = withContext(Dispatchers.IO) { runCatching { findUpdate() }.getOrNull() }
    }
    val (number, link) = update ?: return

    Dialog(
        onDismissRequest = { update = null },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Вышло новое обновление!", style = MaterialTheme.typography.headlineMedium)
                Text("TIRlauncher $number", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(24.dp))
                progress?.let { LinearProgressIndicator(progress = { it }) }
                if (error) Text("Не удалось скачать. Проверьте интернет.")
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { update = null }) { Text("Позже") }
                    Button(
                        enabled = progress == null,
                        onClick = {
                            error = false
                            progress = 0f
                            scope.launch {
                                runCatching {
                                    val apk = withContext(Dispatchers.IO) {
                                        downloadApk(context, link) { progress = it }
                                    }
                                    val intent = Intent(Intent.ACTION_VIEW)
                                        .setDataAndType(fileUri(context, apk), "application/vnd.android.package-archive")
                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    context.startActivity(intent)
                                }.onFailure { error = true }
                                progress = null
                            }
                        }
                    ) { Text("Скачать") }
                }
            }
        }
    }
}

// ---------- Друзья ----------

@Composable
internal fun TirFriendsButton(onPlayTogether: () -> Unit) {
    val context = LocalContext.current
    val store = remember { context.getSharedPreferences("tir", Context.MODE_PRIVATE) }
    var open by remember { mutableStateOf(false) }
    var friends by remember { mutableStateOf(store.getStringSet("friends", emptySet()).orEmpty().toSet()) }
    var nick by remember { mutableStateOf("") }

    fun save(list: Set<String>) {
        friends = list
        store.edit().putStringSet("friends", list).apply()
    }

    TextButton(onClick = { open = true }) { Text("Друзья") }
    if (!open) return
    TirDialog("Друзья", onClose = { open = false }) {
        OutlinedTextField(value = nick, onValueChange = { nick = it.take(16) }, label = { Text("Ник друга") }, singleLine = true)
        Button(enabled = nick.isNotBlank(), onClick = { save(friends + nick.trim()); nick = "" }) { Text("Добавить") }
        friends.sorted().forEach { name ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, modifier = Modifier.weight(1f))
                TextButton(onClick = { save(friends - name) }) { Text("Удалить") }
            }
        }
        Button(onClick = { open = false; onPlayTogether() }) { Text("Играть вдвоём") }
    }
}

@Composable
private fun TirDialog(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content
            )
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Закрыть") } }
    )
}

// ---------- Мои сборки, профиль FPS, время в игре ----------

private fun packsDir(context: Context) = File(context.getExternalFilesDir(null), "tir_packs").apply { mkdirs() }

private fun savePack(context: Context, version: Version, name: String): String {
    val mods = File(version.getGameDir(), "mods").listFiles()
        ?.filter { it.isFile && it.name.endsWith(".jar") }.orEmpty()
    if (mods.isEmpty()) return "В этой версии нет модов."
    val safe = name.replace(Regex("[^\\p{L}\\p{N} _.-]"), "").trim().ifEmpty { "Сборка" }
    val minecraft = version.getVersionInfo()?.minecraftVersion.orEmpty()
    ZipOutputStream(File(packsDir(context), "$safe $minecraft.zip").outputStream()).use { zip ->
        mods.forEach { mod ->
            zip.putNextEntry(ZipEntry(mod.name))
            mod.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
    }
    return "Сборка сохранена: модов ${mods.size}."
}

private fun installPack(pack: File, version: Version): String {
    val dir = File(version.getGameDir(), "mods").apply { mkdirs() }
    var added = 0
    ZipInputStream(pack.inputStream()).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            val name = File(entry.name).name
            val target = File(dir, name)
            if (!entry.isDirectory && name.endsWith(".jar") && !target.exists()) {
                target.outputStream().use { zip.copyTo(it) }
                added++
            }
        }
    }
    return "Добавлено модов: $added."
}

private fun applyFpsProfile(version: Version, values: Map<String, String>): String {
    val file = File(version.getGameDir().apply { mkdirs() }, "options.txt")
    val lines = if (file.exists()) {
        file.copyTo(File(file.parentFile, "options.txt.tir-backup"), overwrite = true)
        file.readLines()
    } else emptyList()
    val kept = lines.filterNot { it.substringBefore(':') in values }
    file.writeText((kept + values.map { "${it.key}:${it.value}" }).joinToString("\n") + "\n")
    return "Настройки применены."
}

private fun fps(distance: Int, simulation: Int, particles: Int, shadows: Boolean) = mapOf(
    "renderDistance" to "$distance",
    "simulationDistance" to "$simulation",
    "particles" to "$particles",
    "entityShadows" to "$shadows",
    "maxFps" to "120"
)

private fun playtime(version: Version): String {
    val minutes = runCatching { File(version.getVersionPath(), "tir_playtime.txt").readText().trim().toLong() }
        .getOrDefault(0L)
    return "Время в игре: ${minutes / 60} ч ${minutes % 60} мин"
}

@Composable
internal fun TirTools(version: Version?, onSkins: () -> Unit, onControls: () -> Unit) {
    val context = LocalContext.current
    var dialog by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var refresh by remember { mutableStateOf(0) }

    val import = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)!!.use { input ->
                File(packsDir(context), "Импорт ${System.currentTimeMillis()}.zip")
                    .outputStream().use { input.copyTo(it) }
            }
            refresh++
        }.onFailure { message = "Не удалось открыть файл." }
    }

    TextButton(onClick = { message = ""; dialog = "packs" }) { Text("Мои сборки", maxLines = 1, softWrap = false) }
    TextButton(onClick = { message = ""; dialog = "fps" }) { Text("Профиль FPS", maxLines = 1, softWrap = false) }

    if (dialog == "packs") TirDialog("Мои сборки", onClose = { dialog = "" }) {
        OutlinedTextField(value = name, onValueChange = { name = it.take(30) }, label = { Text("Название") }, singleLine = true)
        Button(enabled = version != null, onClick = {
            message = runCatching { savePack(context, version!!, name) }.getOrElse { "Не удалось сохранить." }
            refresh++
        }) { Text("Сохранить моды этой версии") }
        OutlinedButton(onClick = { import.launch("application/zip") }) { Text("Открыть файл сборки") }
        Text(message)
        val packs = remember(refresh) { packsDir(context).listFiles()?.sortedBy { it.name }.orEmpty() }
        packs.forEach { pack ->
            Text(pack.nameWithoutExtension)
            Row {
                TextButton(enabled = version != null, onClick = {
                    message = runCatching { installPack(pack, version!!) }.getOrElse { "Не удалось поставить." }
                }) { Text("Поставить") }
                TextButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("application/zip")
                        .putExtra(Intent.EXTRA_STREAM, fileUri(context, pack))
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    context.startActivity(Intent.createChooser(send, "Поделиться"))
                }) { Text("Поделиться") }
                TextButton(onClick = { pack.delete(); refresh++ }) { Text("Удалить") }
            }
        }
    }

    if (dialog == "fps") TirDialog("Профиль FPS", onClose = { dialog = "" }) {
        listOf(
            "Слабый телефон" to fps(4, 5, 2, false),
            "Баланс" to fps(8, 6, 1, true),
            "Красиво" to fps(12, 8, 0, true)
        ).forEach { (title, values) ->
            Button(enabled = version != null, onClick = {
                message = runCatching { applyFpsProfile(version!!, values) }.getOrElse { "Не удалось применить." }
            }) { Text(title) }
        }
        Text(message)
    }
}

@Composable
internal fun TirPlaytime(version: Version?) {
    version?.let { Text(playtime(it), style = MaterialTheme.typography.labelMedium) }
}

// ---------- Сообщить о баге ----------

private fun bugReport(context: Context, version: Version?, description: String): File {
    val memory = android.app.ActivityManager.MemoryInfo()
    (context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).getMemoryInfo(memory)
    val log = version?.getLatestLog()?.takeIf { it.isFile }?.let { file ->
        java.io.RandomAccessFile(file, "r").use { input ->
            val start = (input.length() - 200 * 1024).coerceAtLeast(0)
            input.seek(start)
            val bytes = ByteArray((input.length() - start).toInt())
            input.readFully(bytes)
            String(bytes, Charsets.UTF_8)
        }
    }.orEmpty()
        // ключи входа в отчёт не должны попасть
        .replace(Regex("(--accessToken[ ,=]+)[^\\s,\\]]+"), "$1***")
        .replace(Regex("eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+"), "***")

    val report = File(context.externalCacheDir, "TIR_bug_report.txt")
    report.writeText(
        "TIRlauncher $TIR_VERSION\n" +
                "Телефон: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\n" +
                "Android: ${android.os.Build.VERSION.RELEASE}\n" +
                "Память: ${memory.totalMem / 1048576} МБ\n" +
                "Версия игры: ${version?.getVersionName() ?: "нет"}\n" +
                "Что случилось: $description\n\n--- Лог игры ---\n$log"
    )
    return report
}

@Composable
internal fun TirBugReport(version: Version?) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }

    OutlinedButton(onClick = { failed = false; open = true }) { Text("Сообщить о баге") }
    if (!open) return
    TirDialog("Сообщить о баге", onClose = { open = false }) {
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Что случилось?") })
        Text("Отчёт с моделью телефона и логом игры. Отправьте его разработчику.")
        if (failed) Text("Не удалось создать отчёт.")
        Button(onClick = {
            failed = runCatching {
                val file = bugReport(context, version, description)
                val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_STREAM, fileUri(context, file))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(send, "Отправить отчёт"))
            }.isFailure
        }) { Text("Отправить") }
    }
}
