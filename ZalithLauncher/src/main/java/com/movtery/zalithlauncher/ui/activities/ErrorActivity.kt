/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import com.jakewharton.processphoenix.ProcessPhoenix
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.context.COPY_LABEL_LINK
import com.movtery.zalithlauncher.game.version.installed.VersionConfig
import com.movtery.zalithlauncher.game.version.installed.utils.parseJsonToVersionInfo
import com.movtery.zalithlauncher.ui.screens.content.installOptimizationMods
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.ui.base.BaseAppCompatActivity
import com.movtery.zalithlauncher.ui.screens.main.ErrorScreen
import com.movtery.zalithlauncher.ui.screens.main.crashlogs.ShareLinkOperation
import com.movtery.zalithlauncher.ui.theme.ZalithLauncherTheme
import com.movtery.zalithlauncher.ui.theme.backgroundColor
import com.movtery.zalithlauncher.ui.theme.onBackgroundColor
import com.movtery.zalithlauncher.utils.copyText
import com.movtery.zalithlauncher.utils.file.shareFile
import com.movtery.zalithlauncher.utils.getParcelableSafely
import com.movtery.zalithlauncher.utils.getSerializableSafely
import com.movtery.zalithlauncher.utils.network.openLink
import com.movtery.zalithlauncher.utils.string.throwableToString
import com.movtery.zalithlauncher.viewmodel.LogsUploadViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.parcelize.Parcelize
import java.io.File

private const val BUNDLE_EXIT_TYPE = "BUNDLE_EXIT_TYPE"
private const val BUNDLE_THROWABLE = "BUNDLE_THROWABLE"
private const val BUNDLE_JVM_CRASH = "BUNDLE_JVM_CRASH"
private const val BUNDLE_CAN_RESTART = "BUNDLE_CAN_RESTART"
private const val EXIT_JVM = "EXIT_JVM"
private const val EXIT_LAUNCHER = "EXIT_LAUNCHER"

fun showExitMessage(
    context: Context,
    code: Int,
    isSignal: Boolean,
    logPath: String
) {
    val intent = Intent(context, ErrorActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        putExtra(BUNDLE_EXIT_TYPE, EXIT_JVM)
        putExtra(BUNDLE_JVM_CRASH, JvmCrash(code, isSignal, logPath))
    }
    context.startActivity(intent)
}

@Parcelize
private data class JvmCrash(
    val code: Int,
    val isSignal: Boolean,
    val logPath: String
): Parcelable

@AndroidEntryPoint
class ErrorActivity : BaseAppCompatActivity() {

    /**
     * 游戏崩溃日志上传逻辑管理 ViewModel
     */
    private val viewModel: LogsUploadViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val extras = intent.extras ?: return runFinish()
        extras.classLoader = javaClass.classLoader

        val exitType = extras.getString(BUNDLE_EXIT_TYPE, EXIT_LAUNCHER)

        val errorMessage = when (exitType) {
            EXIT_JVM -> {
                val jvmCrash = extras.getParcelableSafely(BUNDLE_JVM_CRASH, JvmCrash::class.java) ?: return runFinish()
                val messageResId = if (jvmCrash.isSignal) R.string.crash_singnal_message else R.string.crash_exit_message
                val message = getString(messageResId, jvmCrash.code)
                val messageBody = analyzeCrash(File(jvmCrash.logPath), jvmCrash.isSignal) +
                        "\n\n" + getString(R.string.crash_exit_note)
                ErrorMessage(
                    message = message,
                    messageBody = messageBody,
                    crashType = CrashType.GAME_CRASH,
                    logFile = File(jvmCrash.logPath).also { file ->
                        //检查日志文件是否适合上传
                        viewModel.check(file)
                    }
                )
            }
            else -> {
                val throwable = extras.getSerializableSafely(BUNDLE_THROWABLE, Throwable::class.java) ?: return runFinish()
                val message = getString(R.string.crash_launcher_message)
                val messageBody = throwableToString(throwable)
                ErrorMessage(
                    message = message,
                    messageBody = messageBody,
                    crashType = CrashType.LAUNCHER_CRASH,
                    logFile = PathManager.getLauncherCrashFile(this)
                )
            }
        }

        val logFile = errorMessage.logFile
        val canRestart: Boolean = extras.getBoolean(BUNDLE_CAN_RESTART, true)
        val logExists = logFile.exists() && logFile.isFile

        setContent {
            ZalithLauncherTheme {
                ShareLinkOperation(
                    operation = viewModel.operation,
                    onChange = { viewModel.operation = it },
                    onUploadChancel = { viewModel.cancel() },
                    onUpload = {
                        viewModel.upload(logFile) { link ->
                            openLink(link)
                            copyText(COPY_LABEL_LINK, link, this@ErrorActivity)
                        }
                    }
                )

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = backgroundColor(),
                    contentColor = onBackgroundColor()
                ) {
                    ErrorScreen(
                        crashType = errorMessage.crashType,
                        shareLogs = logExists,
                        canUpload = viewModel.canUpload,
                        canRestart = canRestart,
                        onShareLogsClick = {
                            if (logExists) {
                                shareFile(this@ErrorActivity, logFile)
                            }
                        },
                        onUploadClick = {
                            viewModel.operation = ShareLinkOperation.Tip
                        },
                        onRestartClick = {
                            ProcessPhoenix.triggerRebirth(this@ErrorActivity)
                        },
                        onExitClick = { finish() },
                        onOrientationChanged = {
                            this@ErrorActivity.requestedOrientation = it
                        },
                    ) {
                        Text(
                            text = errorMessage.message,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = errorMessage.messageBody,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (errorMessage.crashType == CrashType.GAME_CRASH) {
                            FixCrashButton(logFile)
                        }
                    }
                }
            }
        }
    }

    private data class ErrorMessage(
        val message: String,
        val messageBody: String,
        val crashType: CrashType,
        val logFile: File
    )
}

/**
 * TIRlauncher: кнопка «Пофиксить ошибку».
 * Докачивает недостающие моды, а если таких нет, отключает мод, вызвавший вылет.
 */
@androidx.compose.runtime.Composable
private fun FixCrashButton(logFile: File) {
    val (missing, culprits) = remember(logFile) {
        val log = readLogTail(logFile)
        findMissingMods(log) to findCulpritMods(log)
    }

    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }

    Button(
        enabled = !busy && result == null,
        onClick = {
            busy = true
            scope.launch {
                result = withContext(Dispatchers.IO) {
                    runCatching { fixCrash(logFile, missing, culprits) }
                        .getOrElse { "Не получилось исправить. Проверьте интернет и попробуйте вручную." }
                }
                busy = false
            }
        }
    ) {
        Text(if (busy) "Исправляю…" else "Пофиксить ошибку")
    }
    result?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
}

private fun findMissingMods(log: String): List<String> {
    val patterns = listOf(
        // Fabric и Quilt
        Regex("of (?:mod '[^'\\n]*' \\()?([a-z0-9_\\-]+)\\)?, which is missing"),
        // Forge и NeoForge
        Regex("Mod ID: '([a-z0-9_\\-]+)'.*MISSING"),
        Regex("Currently, ([a-z0-9_\\-]+) is not installed")
    )
    val system = setOf("minecraft", "java", "fabricloader", "quilt_loader", "forge", "neoforge")
    return patterns
        .flatMap { regex -> regex.findAll(log).map { it.groupValues[1] }.toList() }
        .filterNot { it in system }
        .map { id ->
            when {
                id == "fabric" || id.startsWith("fabric-") && id != "fabric-language-kotlin" -> "fabric-api"
                id == "cloth_config" -> "cloth-config"
                else -> id
            }
        }
        .distinct()
}

private fun findCulpritMods(log: String): List<String> {
    val regex = Regex("(?:Mixin apply for mod |from mod |provided by ')([a-z0-9_\\-]+)")
    return log.lineSequence()
        .filter { line ->
            line.contains("Mixin apply for mod") && line.contains("failed") ||
                line.contains("InvalidMixinException") || line.contains("MixinApplyError") ||
                line.contains("Could not execute entrypoint")
        }
        .flatMap { line -> regex.findAll(line).map { it.groupValues[1] } }
        .filterNot { it == "fabric-api" || it == "fabric" || it == "minecraft" }
        .distinct()
        .take(3)
        .toList()
}

private fun fixCrash(logFile: File, missing: List<String>, culprits: List<String>): String {
    // Лог лежит в <версия>/<папка лаунчера>/, по нему находим саму версию
    val versionDir = logFile.parentFile?.parentFile ?: return "Не удалось найти версию."
    val gameHome = versionDir.parentFile?.parentFile ?: return "Не удалось найти папку игры."
    val config = VersionConfig.parseConfig(versionDir)
    val gameDir = when {
        config.isIsolation() -> versionDir
        config.customPath.isNotEmpty() -> File(config.customPath)
        else -> gameHome
    }
    val modsDir = File(gameDir, "mods")

    // Причина неизвестна: отключаем последние добавленные моды, а если их нет, то все
    if (missing.isEmpty() && culprits.isEmpty()) {
        val recent = runCatching {
            val log = org.json.JSONObject(File(versionDir, "tir_mods.json").readText()).getJSONArray("log")
            (log.length() - 1 downTo 0).asSequence()
                .map { log.getJSONObject(it).getJSONArray("added") }
                .firstOrNull { it.length() > 0 }
                ?.let { added -> (0 until added.length()).map { added.getString(it) } }
        }.getOrNull().orEmpty()
        val jars = modsDir.listFiles()?.filter { it.isFile && it.name.endsWith(".jar") }.orEmpty()
        val targets = jars.filter { it.name in recent }.ifEmpty { jars }
        var count = 0
        targets.forEach { if (it.renameTo(File(modsDir, it.name + ".disabled"))) count++ }
        return if (count == 0) {
            "Модов для отключения нет. Попробуйте другой рендер или измените память в настройках."
        } else {
            "Отключено модов: $count. Запустите игру. Вернуть их можно в настройках версии."
        }
    }

    if (missing.isNotEmpty()) {
        val info = parseJsonToVersionInfo(File(versionDir, versionDir.name + ".json"))
            ?: return "Не удалось определить версию игры."
        val loader = info.primaryLoader?.loader?.displayName?.lowercase()
            ?: return "У этой версии нет загрузчика модов."
        return installOptimizationMods(modsDir, loader, info.minecraftVersion, missing) +
                "\n\nПерезапустите игру."
    }

    val disabled = mutableListOf<String>()
    modsDir.listFiles()
        ?.filter { it.isFile && it.name.endsWith(".jar") }
        ?.forEach { jar ->
            if (modIdsOf(jar).any { it in culprits }) {
                if (jar.renameTo(File(modsDir, jar.name + ".disabled"))) disabled += jar.name
            }
        }
    return if (disabled.isEmpty()) {
        "Не нашёл файл проблемного мода. Отключите его вручную."
    } else {
        "Отключены моды:\n" + disabled.joinToString("\n") +
                "\n\nИх можно снова включить в настройках версии. Перезапустите игру."
    }
}

/** ID модов внутри jar-файла */
private fun modIdsOf(jar: File): List<String> = runCatching {
    java.util.zip.ZipFile(jar).use { zip ->
        fun read(name: String): String? = zip.getEntry(name)?.let { entry ->
            zip.getInputStream(entry).use { it.readBytes().toString(Charsets.UTF_8) }
        }

        val ids = mutableListOf<String>()
        read("fabric.mod.json")?.let { ids += org.json.JSONObject(it).getString("id") }
        val toml = read("META-INF/neoforge.mods.toml") ?: read("META-INF/mods.toml")
        toml?.substringBefore("[[dependencies")?.let { text ->
            ids += Regex("modId\\s*=\\s*[\"']([a-z0-9_\\-]+)").findAll(text).map { it.groupValues[1] }
        }
        ids
    }
}.getOrDefault(emptyList())

/**
 * TIRlauncher: поиск вероятной причины вылета по логу игры
 */
private fun analyzeCrash(logFile: File, isSignal: Boolean): String {
    val log = readLogTail(logFile)
    val lines = log.lines()
    val reasons = mutableListOf<String>()

    fun has(vararg keys: String) = keys.any { log.contains(it, ignoreCase = true) }

    fun details(vararg keys: String): String = lines
        .filter { line -> keys.any { line.contains(it, ignoreCase = true) } }
        .map { it.trim().take(200) }
        .distinct()
        .take(5)
        .joinToString("\n")

    if (has("java.lang.OutOfMemoryError", "Could not reserve enough space")) {
        reasons += "Проблема с памятью. Измените выделенную память в настройках: если её мало, добавьте, если игра не запускается совсем, убавьте."
    }
    if (has("UnsupportedClassVersionError")) {
        reasons += "Не та версия Java. Выберите в настройках версии более новую Java."
    }
    if (has("DuplicateModsFoundException", "Found duplicate mods", "Duplicate mods found")) {
        reasons += "Один и тот же мод установлен дважды. Удалите лишнюю копию.\n" + details("duplicate")
    }
    if (has("Incompatible mods found", "Mod resolution failed", "Missing or unsupported mandatory dependencies", "Missing mandatory dependencies")) {
        reasons += "Не хватает нужного мода, или версии модов не подходят друг к другу.\n" +
            details("which is missing", "requires version", "wrong version", "is incompatible", "Requested by")
    }

    val badMods = Regex("(?:Mixin apply for mod |from mod |provided by ')([A-Za-z0-9_\\-]+)")
    val mods = lines
        .filter { line ->
            line.contains("Mixin apply for mod") && line.contains("failed") ||
                line.contains("InvalidMixinException") || line.contains("MixinApplyError") ||
                line.contains("Could not execute entrypoint")
        }
        .flatMap { line -> badMods.findAll(line).map { it.groupValues[1] }.toList() }
        .distinct()
        .take(5)
    if (mods.isNotEmpty()) {
        reasons += "Скорее всего, вылет из-за мода: " + mods.joinToString() + ". Обновите или отключите его."
    }
    if (has("Suspected Mods:", "Suspected Mod:")) {
        reasons += "Игра подозревает эти моды:\n" + details("Suspected Mod")
    }
    if (has("Failed to create the GLFW window", "Failed to create window", "eglMakeCurrent() failed", "Pixel format not accelerated")) {
        reasons += "Ошибка графики. Попробуйте другой рендер в настройках."
    }

    if (reasons.isEmpty()) {
        reasons += if (isSignal) {
            "Игра аварийно завершилась. Часто помогает другой рендер или драйвер, а также отключение графических модов."
        } else {
            "Точную причину определить не удалось. Отправьте лог тому, кто сможет его прочитать."
        }
    }
    return reasons.joinToString("\n\n") { it.trim() }
}

/** Читает конец лога, чтобы не загружать в память огромный файл */
private fun readLogTail(file: File, limit: Long = 512 * 1024): String = runCatching {
    java.io.RandomAccessFile(file, "r").use { input ->
        val size = input.length()
        val start = (size - limit).coerceAtLeast(0)
        input.seek(start)
        val bytes = ByteArray((size - start).toInt())
        input.readFully(bytes)
        String(bytes, Charsets.UTF_8)
    }
}.getOrDefault("")

/**
 * 崩溃类型
 */
enum class CrashType(val textRes: Int) {
    /**
     * 启动器崩溃
     */
    LAUNCHER_CRASH(R.string.crash_type_launcher),

    /**
     * 游戏运行崩溃
     */
    GAME_CRASH(R.string.crash_type_game)
}

/**
 * 启动软件崩溃信息页面
 */
fun showLauncherCrash(context: Context, throwable: Throwable, canRestart: Boolean = true) {
    val intent = Intent(context, ErrorActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        putExtra(BUNDLE_EXIT_TYPE, EXIT_LAUNCHER)
        putExtra(BUNDLE_THROWABLE, throwable)
        putExtra(BUNDLE_CAN_RESTART, canRestart)
    }
    context.startActivity(intent)
}