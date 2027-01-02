package com.movtery.zalithlauncher.ui.screens.content

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.setting.GameSettings
import kotlinx.coroutines.delay
import java.io.File

private fun memoryInfo(context: Context) = ActivityManager.MemoryInfo().also {
    (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it)
}

/** Проверка и прогрев перед игрой */
private fun launchWarnings(context: Context, version: Version): List<String> {
    val warnings = mutableListOf<String>()
    val free = version.getGameDir().apply { mkdirs() }.usableSpace
    if (free < 1024L * 1024 * 1024) warnings += "Мало места: меньше 1 ГБ. Мир может не сохраниться."
    if (memoryInfo(context).availMem < 1536L * 1024 * 1024) {
        warnings += "Мало свободной памяти. Закройте другие приложения."
    }
    val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    if (battery != null) {
        val level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, 100) * 100 /
                battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val charging = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        if (level < 20 && !charging) warnings += "Заряд $level%. Поставьте телефон на зарядку."
    }
    return warnings
}

/** Возвращает функцию запуска: если всё в порядке, игра стартует сразу */
@Composable
internal fun rememberTirLaunch(launch: (Version) -> Unit): (Version) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<Pair<Version, List<String>>?>(null) }

    pending?.let { (version, warnings) ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Перед игрой") },
            text = { Text(warnings.joinToString("\n\n")) },
            confirmButton = {
                TextButton(onClick = { pending = null; launch(version) }) { Text("Всё равно играть") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Отмена") } }
        )
    }

    return { version ->
        // перед игрой отмечаем, какие моды изменились
        runCatching { recordMods(version) }
        runCatching { dailyProgress(context, version) }
        val warnings = runCatching { launchWarnings(context, version) }.getOrDefault(emptyList())
        if (warnings.isEmpty()) {
            launch(version)
        } else {
            pending = version to warnings
        }
    }
}

/** Авто-настройка памяти и графики под телефон */
private fun autoSetup(context: Context, version: Version): String {
    val total = memoryInfo(context).totalMem / (1024 * 1024)
    // totalMem немного меньше объёма, указанного на коробке
    val memory: Int
    val distance: Int
    when {
        total < 3500 -> { memory = 1024; distance = 4 }
        total < 5500 -> { memory = 1536; distance = 5 }
        total < 7300 -> { memory = 2048; distance = 6 }
        else -> { memory = 3072; distance = 8 }
    }
    GameSettings.ramAllocation.save(memory)

    val file = File(version.getGameDir().apply { mkdirs() }, "options.txt")
    val values = mapOf(
        "renderDistance" to "$distance",
        "simulationDistance" to "5",
        "particles" to "1"
    )
    val old = if (file.exists()) {
        file.copyTo(File(file.parentFile, "options.txt.tir-backup"), overwrite = true)
        file.readLines()
    } else emptyList()
    val kept = old.filterNot { it.substringBefore(':') in values }
    file.writeText((kept + values.map { "${it.key}:${it.value}" }).joinToString("\n") + "\n")

    return "Готово. Память: $memory МБ, прорисовка: $distance чанков."
}

@Composable
internal fun TirAutoSetup(version: Version?) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }

    OutlinedButton(
        enabled = version != null,
        onClick = {
            message = runCatching { autoSetup(context, version!!) }.getOrElse { "Не удалось настроить." }
        }
    ) { Text("Авто-настройка") }

    message?.let {
        AlertDialog(
            onDismissRequest = { message = null },
            title = { Text("Авто-настройка") },
            text = { Text(it) },
            confirmButton = { TextButton(onClick = { message = null }) { Text("ОК") } }
        )
    }
}

/** Экран запуска, пока игра грузится */
@Composable
fun TirLaunchScreen(visible: Boolean, versionName: String, onHide: () -> Unit) {
    if (!visible) return
    val tips = remember {
        listOf(
            "Совет: закройте другие приложения, игре достанется больше памяти.",
            "Совет: кнопка «Оптимизация» ставит моды для FPS.",
            "Совет: не копайте прямо под собой.",
            "Совет: если игра вылетела, нажмите «Пофиксить ошибку».",
            "Совет: первый запуск бывает дольше обычного."
        )
    }
    var tip by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3500)
            tip = (tip + 1) % tips.size
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                modifier = Modifier.size(140.dp),
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null
            )
            Text("Запускаю $versionName", style = MaterialTheme.typography.titleLarge)
            LinearProgressIndicator(modifier = Modifier.padding(top = 16.dp).width(260.dp))
            Text(
                modifier = Modifier.padding(top = 16.dp),
                text = tips[tip],
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = onHide) { Text("Скрыть") }
        }
    }
}

/** Настройки игры под телефон после «Оптимизации». Старый файл сохраняется рядом */
internal fun applyPhoneOptions(gameDir: File) {
    val file = File(gameDir.apply { mkdirs() }, "options.txt")
    val values = mapOf(
        "renderDistance" to "6",
        "simulationDistance" to "5",
        "particles" to "1",
        "entityShadows" to "false",
        "entityDistanceScaling" to "0.75",
        "biomeBlendRadius" to "0",
        "mipmapLevels" to "0",
        "maxFps" to "60"
    )
    val old = if (file.exists()) {
        file.copyTo(File(file.parentFile, "options.txt.tir-backup"), overwrite = true)
        file.readLines()
    } else emptyList()
    val kept = old.filterNot { it.substringBefore(':') in values }
    file.writeText((kept + values.map { "${it.key}:${it.value}" }).joinToString("\n") + "\n")
}
