package com.movtery.zalithlauncher.ui.screens.content

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.game.account.wardrobe.skin.AccountSkinStore
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.ui.theme.ColorThemeType
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

// ---------- Темы оформления ----------

private val tirThemes = listOf(
    "Незер" to 0xFFD84315.toInt(),
    "Энд" to 0xFF7B4FD6.toInt(),
    "Океан" to 0xFF0288D1.toInt(),
    "Золото" to 0xFFE0A100.toInt(),
    "Сакура" to 0xFFE4669A.toInt(),
    "Изумруд" to 0xFF1E9E5A.toInt()
)

// ---------- Гардероб ----------

private val hats = listOf("Без шляпы", "Корона", "Шапка Деда Мороза", "Цилиндр", "Кошачьи ушки")
private val backs = listOf("Без ничего", "Крылья ангела", "Крылья дракона", "Красный плащ", "Плащ TIR")

private fun color(hex: Long) = hex.toInt()

private fun Bitmap.fill(x: Int, y: Int, w: Int, h: Int, c: Int) {
    for (j in y until y + h) for (i in x until x + w) setPixel(i, j, c)
}

/** Простой скин, если свой не выбран */
private fun plainSkin(): Bitmap {
    val skin = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
    val face = color(0xFFE8B48E)
    val hair = color(0xFF5C3824)
    val shirt = color(0xFF343844)
    val pants = color(0xFF303852)
    skin.fill(8, 0, 16, 8, face); skin.fill(0, 8, 32, 8, face)
    skin.fill(8, 0, 8, 8, hair); skin.fill(0, 8, 32, 2, hair); skin.fill(24, 10, 8, 4, hair)
    skin.fill(9, 12, 2, 1, color(0xFF1E6E64)); skin.fill(13, 12, 2, 1, color(0xFF1E6E64))
    skin.fill(11, 14, 2, 1, color(0xFF9E524A))
    skin.fill(20, 16, 16, 4, shirt); skin.fill(16, 20, 24, 12, shirt)
    for ((u, v) in listOf(40 to 16, 32 to 48)) {
        skin.fill(u + 4, v, 8, 4, shirt); skin.fill(u, v + 4, 16, 10, shirt); skin.fill(u, v + 14, 16, 2, face)
    }
    for ((u, v) in listOf(0 to 16, 16 to 48)) {
        skin.fill(u + 4, v, 8, 4, pants); skin.fill(u, v + 4, 16, 10, pants); skin.fill(u, v + 14, 16, 2, color(0xFFEDEFF2))
    }
    return skin
}

private fun addHat(skin: Bitmap, hat: Int) {
    if (hat == 0) return
    skin.fill(40, 0, 8, 8, 0)
    skin.fill(32, 8, 32, 8, 0)
    val white = color(0xFFF4F6FA)
    val red = color(0xFFD32F2F)
    val gold = color(0xFFFFC928)
    val black = color(0xFF18181C)
    when (hat) {
        1 -> { // корона
            skin.fill(32, 9, 32, 2, gold)
            for (x in 32 until 64 step 3) skin.setPixel(x, 8, gold)
            skin.fill(43, 10, 2, 1, red)
        }
        2 -> { // шапка Деда Мороза
            skin.fill(40, 0, 8, 8, red)
            skin.fill(32, 8, 32, 2, red)
            skin.fill(32, 10, 32, 1, white)
            skin.fill(43, 3, 2, 2, white)
        }
        3 -> { // цилиндр
            skin.fill(40, 0, 8, 8, black)
            skin.fill(32, 8, 32, 3, black)
            skin.fill(32, 10, 32, 1, red)
        }
        4 -> { // ушки
            val dark = color(0xFF2A2A30)
            val pink = color(0xFFF48FB1)
            for (x in listOf(40, 45)) {
                skin.fill(x, 8, 3, 2, dark); skin.setPixel(x + 1, 9, pink); skin.fill(x, 5, 3, 3, dark)
            }
        }
    }
}

private val angelWings = listOf(
    "WW............WW", "WWW..........WWW", "WWWW........WWWW", "WWWWW......WWWWW",
    "WWWWWW....WWWWWW", "WWsWWWW..WWWWsWW", "WssWWW....WWWssW", "WsWWW......WWWsW",
    "WWWW........WWWW", "WWW..........WWW", "WW............WW", "W..............W"
)

/** Крылья и плащи рисуются на верхнем слое спины и рук */
private fun addBack(skin: Bitmap, back: Int) {
    if (back == 0) return
    // слева направо, если смотреть на персонажа сзади: левая рука, спина, правая рука
    fun put(x: Int, y: Int, c: Int) {
        when {
            x < 4 -> skin.setPixel(60 + x, 52 + y, c)
            x < 12 -> skin.setPixel(32 + x - 4, 36 + y, c)
            else -> skin.setPixel(52 + x - 12, 36 + y, c)
        }
    }
    for (y in 0 until 12) for (x in 0 until 16) put(x, y, 0)
    if (back <= 2) {
        val main = if (back == 1) color(0xFFF5F7FF) else color(0xFF3A2350)
        val shade = if (back == 1) color(0xFFBFC8E0) else color(0xFF8E44AD)
        angelWings.forEachIndexed { y, row ->
            row.forEachIndexed { x, ch -> if (ch != '.') put(x, y, if (ch == 's') shade else main) }
        }
    } else {
        val main = if (back == 3) color(0xFFC62828) else color(0xFF232428)
        val edge = if (back == 3) color(0xFF8E1B1B) else color(0xFF48CDBE)
        for (y in 0 until 12) for (x in 4 until 12) {
            put(x, y, if (x == 4 || x == 11 || y == 11) edge else main)
        }
        if (back == 4) {
            for (x in 6..9) put(x, 3, edge)
            for (y in 4..7) { put(7, y, edge); put(8, y, edge) }
        }
    }
}

/** Вид спереди и сзади */
private fun preview(skin: Bitmap): Bitmap {
    val out = Bitmap.createBitmap(36, 32, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    fun part(x: Int, y: Int, w: Int, h: Int, dx: Int, dy: Int) =
        canvas.drawBitmap(skin, Rect(x, y, x + w, y + h), Rect(dx, dy, dx + w, dy + h), null)

    part(8, 8, 8, 8, 4, 0); part(40, 8, 8, 8, 4, 0)
    part(20, 20, 8, 12, 4, 8); part(20, 36, 8, 12, 4, 8)
    part(44, 20, 4, 12, 0, 8); part(36, 52, 4, 12, 12, 8)
    part(4, 20, 4, 12, 4, 20); part(20, 52, 4, 12, 8, 20)

    part(24, 8, 8, 8, 24, 0); part(56, 8, 8, 8, 24, 0)
    part(32, 20, 8, 12, 24, 8); part(44, 52, 4, 12, 20, 8); part(52, 20, 4, 12, 32, 8)
    part(32, 36, 8, 12, 24, 8); part(60, 52, 4, 12, 20, 8); part(52, 36, 4, 12, 32, 8)
    part(12, 20, 4, 12, 28, 20); part(28, 52, 4, 12, 24, 20)
    return out
}

@Composable
internal fun TirStyle() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dialog by remember { mutableStateOf("") }
    var hat by remember { mutableStateOf(0) }
    var back by remember { mutableStateOf(0) }
    var base by remember { mutableStateOf<Bitmap?>(null) }
    var message by remember { mutableStateOf("") }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val picked = runCatching {
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inScaled = false })
                }
            }.getOrNull()
            if (picked != null && picked.width == 64 && picked.height == 64) {
                base = picked
                message = "Скин загружен."
            } else {
                message = "Нужен скин PNG размером 64×64."
            }
        }
    }

    OutlinedButton(
        modifier = Modifier.height(40.dp),
        shape = MaterialTheme.shapes.large,
        onClick = { message = ""; dialog = "wardrobe" }
    ) { Text("Гардероб", maxLines = 1, softWrap = false) }
    OutlinedButton(
        modifier = Modifier.height(40.dp),
        shape = MaterialTheme.shapes.large,
        onClick = { dialog = "themes" }
    ) { Text("Темы", maxLines = 1, softWrap = false) }

    if (dialog.isEmpty()) return

    AlertDialog(
        onDismissRequest = { dialog = "" },
        title = { Text(if (dialog == "themes") "Темы TIRlauncher" else "Гардероб") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (dialog == "themes") {
                    tirThemes.forEach { (name, value) ->
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = androidx.compose.ui.graphics.Color(value),
                                contentColor = androidx.compose.ui.graphics.Color.White
                            ),
                            onClick = {
                                LauncherSettings.launcherCustomColor.save(value)
                                LauncherSettings.launcherColorTheme.save(ColorThemeType.CUSTOM)
                            }
                        ) { Text(name) }
                    }
                    Text("Обычные цвета можно вернуть в настройках лаунчера.")
                } else {
                    val result = remember(base, hat, back) {
                        val skin = (base ?: plainSkin()).copy(Bitmap.Config.ARGB_8888, true)
                        addHat(skin, hat)
                        addBack(skin, back)
                        skin
                    }
                    Image(
                        modifier = Modifier.width(180.dp).height(160.dp),
                        bitmap = remember(result) { preview(result).asImageBitmap() },
                        filterQuality = FilterQuality.None,
                        contentDescription = "Скин спереди и сзади"
                    )
                    OutlinedButton(onClick = { hat = (hat + 1) % hats.size }) { Text("Голова: ${hats[hat]}") }
                    OutlinedButton(onClick = { back = (back + 1) % backs.size }) { Text("Спина: ${backs[back]}") }
                    TextButton(onClick = { pick.launch("image/png") }) { Text("Взять мой скин") }
                    Button(onClick = {
                        scope.launch {
                            message = runCatching {
                                val bytes = ByteArrayOutputStream().also {
                                    result.compress(Bitmap.CompressFormat.PNG, 100, it)
                                }.toByteArray()
                                AccountSkinStore.importSkin(bytes)
                                "Добавлено. Выберите в «Скины» → «Сменить скин»."
                            }.getOrElse { "Не удалось сохранить скин." }
                        }
                    }) { Text("Добавить в скины") }
                    Text(message)
                }
            }
        },
        confirmButton = { TextButton(onClick = { dialog = "" }) { Text("Закрыть") } }
    )
}
