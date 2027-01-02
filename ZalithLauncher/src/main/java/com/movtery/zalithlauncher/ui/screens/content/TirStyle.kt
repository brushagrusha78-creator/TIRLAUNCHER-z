package com.movtery.zalithlauncher.ui.screens.content

import java.io.File
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.Canvas
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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

private const val NONE = "Без ничего"

/** Часть шляпы: коробка в пикселях скина. Голова занимает x -4..4, y 24..32, z -4..4 */
private class Part(val x: Float, val y: Float, val z: Float, val w: Float, val h: Float, val d: Float, val c: Int)

private class Hat(val name: String, val parts: List<Part>)
private class Wing(val name: String, val main: Int, val tip: Int, val rows: List<String>)
private class Cape(val name: String, val main: Int, val edge: Int, val mark: Int, val emblem: List<String>)

private fun p(x: Number, y: Number, z: Number, w: Number, h: Number, d: Number, c: Long) =
    Part(x.toFloat(), y.toFloat(), z.toFloat(), w.toFloat(), h.toFloat(), d.toFloat(), c.toInt())

private const val GOLD = 0xFFFFC928
private const val RED = 0xFFD32F2F
private const val WHITE = 0xFFF4F6FA
private const val BLACK = 0xFF1C1C22

private val hats = listOf(
    Hat(NONE, emptyList()),
    Hat("Корона", listOf(p(0, 32.8, 0, 9, 1.8, 9, GOLD), p(-3.6, 34.6, -3.6, 1.6, 2, 1.6, GOLD), p(3.6, 34.6, -3.6, 1.6, 2, 1.6, GOLD),
        p(-3.6, 34.6, 3.6, 1.6, 2, 1.6, GOLD), p(3.6, 34.6, 3.6, 1.6, 2, 1.6, GOLD), p(0, 35, -4, 1.6, 2.8, 1.2, GOLD), p(0, 32.8, -4.6, 1.4, 1.4, 0.6, RED))),
    Hat("Шапка Деда Мороза", listOf(p(0, 32.6, 0, 9.4, 1.8, 9.4, WHITE), p(0, 34.6, 0, 8, 2.4, 8, RED), p(1, 36.6, 0.5, 5.6, 2, 5.6, RED),
        p(2.6, 38.2, 1, 3.4, 1.6, 3.4, RED), p(4.8, 37.6, 1, 2.4, 2.4, 2.4, WHITE))),
    Hat("Цилиндр", listOf(p(0, 32.4, 0, 12, 1, 12, BLACK), p(0, 36.4, 0, 7.4, 7, 7.4, BLACK), p(0, 33.9, 0, 7.8, 1.6, 7.8, RED))),
    Hat("Кошачьи ушки", listOf(p(-2.8, 33, -0.5, 3, 2, 1.6, BLACK), p(2.8, 33, -0.5, 3, 2, 1.6, BLACK), p(-3.2, 34.6, -0.5, 1.6, 1.6, 1.6, BLACK),
        p(3.2, 34.6, -0.5, 1.6, 1.6, 1.6, BLACK), p(-2.8, 33, -1.4, 1.4, 1.4, 0.4, 0xFFF48FB1), p(2.8, 33, -1.4, 1.4, 1.4, 0.4, 0xFFF48FB1))),
    Hat("Нимб", listOf(p(0, 35.6, -3.5, 8, 0.9, 1, GOLD), p(0, 35.6, 3.5, 8, 0.9, 1, GOLD), p(-3.5, 35.6, 0, 1, 0.9, 6, GOLD), p(3.5, 35.6, 0, 1, 0.9, 6, GOLD))),
    Hat("Рога демона", listOf(p(-3.6, 32.8, -1, 2, 2, 2, 0xFF7F1D1D), p(3.6, 32.8, -1, 2, 2, 2, 0xFF7F1D1D), p(-4.8, 34.4, -1, 1.6, 2, 1.6, RED),
        p(4.8, 34.4, -1, 1.6, 2, 1.6, RED), p(-5.2, 36.2, -1, 1, 1.8, 1, 0xFFFF7043), p(5.2, 36.2, -1, 1, 1.8, 1, 0xFFFF7043))),
    Hat("Шляпа волшебника", listOf(p(0, 32.4, 0, 13, 0.8, 13, 0xFF3F2B8C), p(0, 33.6, 0, 8.6, 1.8, 8.6, GOLD), p(0, 35.8, 0, 7, 2.8, 7, 0xFF4E37AA),
        p(0.4, 38.6, 0.4, 4.8, 2.8, 4.8, 0xFF4E37AA), p(1.2, 41.2, 1.2, 2.8, 2.6, 2.8, 0xFF5E45BE), p(2.4, 43, 2.4, 1.4, 1.6, 1.4, GOLD))),
    Hat("Шлем викинга", listOf(p(0, 32.6, 0, 9.4, 2.6, 9.4, 0xFF9AA5B1), p(0, 34.4, 0, 6.6, 1.4, 6.6, 0xFFB8C2CC), p(-5.6, 33, 0, 2.4, 1.6, 1.6, WHITE),
        p(5.6, 33, 0, 2.4, 1.6, 1.6, WHITE), p(-7, 34.6, 0, 1.4, 2.4, 1.4, WHITE), p(7, 34.6, 0, 1.4, 2.4, 1.4, WHITE), p(0, 31, -4.8, 1.2, 3, 0.8, 0xFF8792A0))),
    Hat("Наушники", listOf(p(0, 32.6, 0, 10, 1.2, 2, BLACK), p(-4.9, 30, 0, 1.4, 4.4, 2, BLACK), p(4.9, 30, 0, 1.4, 4.4, 2, BLACK),
        p(-5.4, 28, 0, 2, 4.2, 4, 0xFF48CDBE), p(5.4, 28, 0, 2, 4.2, 4, 0xFF48CDBE))),
    Hat("Венок", listOf(p(0, 32.3, 0, 9, 0.8, 9, 0xFF3E8E41), p(-3.5, 33.2, -4, 1.8, 1.8, 1.4, 0xFFFF6F91), p(0, 33.4, -4.2, 2, 2, 1.4, WHITE),
        p(3.5, 33.2, -4, 1.8, 1.8, 1.4, 0xFFFFD54F), p(-4.2, 33.2, 1, 1.4, 1.8, 1.8, 0xFFBA68C8), p(4.2, 33.2, -1, 1.4, 1.8, 1.8, 0xFF64B5F6), p(0, 33.2, 4.2, 2, 1.8, 1.4, 0xFFFF6F91))),
    Hat("Праздничный колпак", listOf(p(0, 33, 0, 5.6, 2, 5.6, 0xFF29B6F6), p(0, 35, 0, 4, 2, 4, 0xFFFFD54F), p(0, 37, 0, 2.6, 2, 2.6, 0xFFEC407A), p(0, 38.8, 0, 1.8, 1.8, 1.8, WHITE)))
)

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

// Одно крыло: слева край, справа основание у спины
private val feather = listOf("..##.....", ".#####...", "########.", "#########", "#########", "########.", "o######..", "oo#####..", ".oo###...", "..oo#....", "...o.....", ".........")
private val bat = listOf("o........", "ooo......", "#oooo....", "##o#oooo.", "##o##o###", "##o##o###", "#o###o##.", "#o##o##..", "o..#o....", "o...o....", ".........", ".........")
private val butterfly = listOf(".ooo.....", "o###oo...", "o#o###o..", "o#####oo.", ".oo#####o", "...ooooo#", "..o####o.", ".o##o##o.", ".o####o..", "..oooo...", ".........", ".........")
private val flame = listOf("o...o....", "oo..#o...", ".#o.##o..", ".##o###o.", "..#######", "o########", "##o######", ".##.#####", "...##o##.", "..#o..#..", "..o......", ".........")

private val wings = listOf(
    Wing(NONE, 0, 0, emptyList()),
    Wing("Ангел", 0xFFF5F7FF.toInt(), 0xFFB9C4E0.toInt(), feather),
    Wing("Тёмный ангел", 0xFF2B2B36.toInt(), 0xFF6A4C93.toInt(), feather),
    Wing("Демон", 0xFF8E1B1B.toInt(), 0xFF2A0A0A.toInt(), bat),
    Wing("Дракон Края", 0xFF3A2350.toInt(), 0xFFB04CE0.toInt(), bat),
    Wing("Бабочка", 0xFFFF9800.toInt(), 0xFF2B1B12.toInt(), butterfly),
    Wing("Фея", 0xFF9BE7FF.toInt(), 0xFFF48FB1.toInt(), butterfly),
    Wing("Феникс", 0xFFFF7A1A.toInt(), 0xFFFFE04D.toInt(), flame),
    Wing("Ледяные", 0xFFB3E5FC.toInt(), 0xFF29B6F6.toInt(), flame)
)

private val tirMark = listOf("######", "..##..", "..##..", "..##..", "..##..")
private val star = listOf("..##..", "######", ".####.", ".#..#.")
private val heart = listOf(".#..#.", "######", "######", ".####.", "..##..")
private val creeper = listOf("##..##", "##..##", "..##..", ".####.", ".#..#.")
private val sword = listOf("....##", "...##.", "#.##..", ".##...", "##.#..")
private val tree = listOf("..##..", ".####.", "..##..", ".####.", "######", "..##..")

private fun cape(name: String, main: Long, edge: Long, mark: Long, emblem: List<String>) =
    Cape(name, main.toInt(), edge.toInt(), mark.toInt(), emblem)

private val capes = listOf(
    cape(NONE, 0, 0, 0, emptyList()),
    cape("TIR", 0xFF232428, 0xFF48CDBE, WHITE, tirMark),
    cape("Красный герой", RED, 0xFF8E1B1B, GOLD, star),
    cape("Королевский", 0xFF6A1B9A, GOLD, GOLD, star),
    cape("Крипер", 0xFF4CAF50, 0xFF2E7D32, BLACK, creeper),
    cape("Рыцарь", 0xFF1565C0, 0xFFB0BEC5, WHITE, sword),
    cape("Сердце", 0xFFF48FB1, WHITE, 0xFFC2185B, heart),
    cape("Новогодний", 0xFF1B5E20, WHITE, GOLD, tree),
    cape("Ночь", BLACK, 0xFF3F51B5, 0xFFFFF0BE, star),
    cape("Огонь", 0xFFE64A19, 0xFFFFC107, 0xFFFFF176, tree),
    cape("Океан", 0xFF00838F, 0xFF4DD0E1, WHITE, heart)
)

/** Цвет клетки плаща 10 на 16 */
private fun capeColor(c: Cape, x: Int, y: Int): Int {
    if (c.emblem.getOrNull(y - 4)?.getOrNull(x - 2) == '#') return c.mark
    return if (x == 0 || x == 9 || y >= 14) c.edge else c.main
}

// ---------- Перенос на скин ----------

private fun addHat(skin: Bitmap, hat: Hat) {
    if (hat.parts.isEmpty()) return
    skin.fill(40, 0, 8, 8, 0)
    skin.fill(32, 8, 32, 8, 0)
    val main = hat.parts.maxByOrNull { it.w * it.d }?.c ?: return
    val top = hat.parts.maxByOrNull { it.y }?.c ?: main
    when (hat.name) {
        "Кошачьи ушки" -> for (x in listOf(40, 45)) { skin.fill(x, 8, 3, 2, main); skin.fill(x, 5, 3, 3, main) }
        "Наушники" -> { skin.fill(40, 3, 8, 2, main); skin.fill(34, 10, 4, 5, top); skin.fill(50, 10, 4, 5, top) }
        "Корона", "Нимб", "Венок", "Рога демона" -> {
            skin.fill(32, 9, 32, 1, main)
            for (x in 33 until 64 step 3) skin.setPixel(x, 8, top)
        }
        else -> {
            skin.fill(40, 0, 8, 8, main)
            skin.fill(32, 8, 32, 2, main)
            skin.fill(32, 10, 32, 1, hat.parts.minByOrNull { it.y }?.c ?: main)
        }
    }
}

/** Крылья и плащ на верхнем слое спины и рук */
private fun addBack(skin: Bitmap, wing: Wing, cape: Cape) {
    if (wing.rows.isEmpty() && cape.emblem.isEmpty()) return
    fun put(x: Int, y: Int, c: Int) {
        when {
            x < 4 -> skin.setPixel(60 + x, 52 + y, c)
            x < 12 -> skin.setPixel(32 + x - 4, 36 + y, c)
            else -> skin.setPixel(52 + x - 12, 36 + y, c)
        }
    }
    for (y in 0 until 12) for (x in 0 until 16) put(x, y, 0)
    if (wing.rows.isNotEmpty()) {
        for (y in 0 until 12) for (x in 0 until 8) {
            val ch = wing.rows[y][x]
            if (ch != '.') {
                val c = if (ch == 'o') wing.tip else wing.main
                put(x, y, c)
                put(15 - x, y, c)
            }
        }
    }
    if (cape.emblem.isNotEmpty()) {
        for (y in 0 until 12) for (x in 0 until 8) put(x + 4, y, capeColor(cape, x * 10 / 8 + if (x > 3) 1 else 0, y * 16 / 12))
    }
}

// ---------- 3D-примерка ----------

private class Quad(val points: List<Offset>, val depth: Float, val color: Color)

private class Scene3D(private val yaw: Float, private val cx: Float, private val cy: Float, private val zoom: Float) {
    val quads = ArrayList<Quad>(3000)
    private val cs = kotlin.math.cos(yaw)
    private val sn = kotlin.math.sin(yaw)

    fun quad(a: FloatArray, b: FloatArray, c: FloatArray, d: FloatArray, nx: Float, ny: Float, nz: Float, color: Int) {
        if (color ushr 24 == 0) return
        val rnx = nx * cs - nz * sn
        val rnz = nx * sn + nz * cs
        var depth = 0f
        val screen = ArrayList<Offset>(4)
        var mx = 0f
        var my = 0f
        var mz = 0f
        for (v in arrayOf(a, b, c, d)) {
            val x = v[0] * cs - v[2] * sn
            val z = v[0] * sn + v[2] * cs + 110f
            val y = v[1] - 19f
            mx += x; my += y; mz += z
            depth += z
            screen.add(Offset(cx + zoom * x / z, cy - zoom * y / z))
        }
        // грань смотрит от нас: не рисуем
        if (rnx * mx + ny * my + rnz * mz >= 0f) return
        val light = (0.72f + 0.34f * maxOf(0f, -rnx * 0.4f + ny * 0.6f - rnz * 0.7f)).coerceAtMost(1.15f)
        val shaded = Color(
            red = (((color shr 16) and 255) * light / 255f).coerceIn(0f, 1f),
            green = (((color shr 8) and 255) * light / 255f).coerceIn(0f, 1f),
            blue = ((color and 255) * light / 255f).coerceIn(0f, 1f)
        )
        quads.add(Quad(screen, depth / 4f, shaded))
    }

    fun box(x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, color: Int) {
        val x0 = x - w / 2; val x1 = x + w / 2
        val y0 = y - h / 2; val y1 = y + h / 2
        val z0 = z - d / 2; val z1 = z + d / 2
        fun v(a: Float, b: Float, c: Float) = floatArrayOf(a, b, c)
        quad(v(x0, y1, z0), v(x1, y1, z0), v(x1, y0, z0), v(x0, y0, z0), 0f, 0f, -1f, color)
        quad(v(x1, y1, z1), v(x0, y1, z1), v(x0, y0, z1), v(x1, y0, z1), 0f, 0f, 1f, color)
        quad(v(x0, y1, z1), v(x0, y1, z0), v(x0, y0, z0), v(x0, y0, z1), -1f, 0f, 0f, color)
        quad(v(x1, y1, z0), v(x1, y1, z1), v(x1, y0, z1), v(x1, y0, z0), 1f, 0f, 0f, color)
        quad(v(x0, y1, z1), v(x1, y1, z1), v(x1, y1, z0), v(x0, y1, z0), 0f, 1f, 0f, color)
        quad(v(x0, y0, z0), v(x1, y0, z0), v(x1, y0, z1), v(x0, y0, z1), 0f, -1f, 0f, color)
    }

    /** Часть тела с текстурой из скина: (u, v) это начало развёртки */
    fun limb(skin: Bitmap, u: Int, v: Int, x: Float, y: Float, w: Int, h: Int, d: Int) {
        val x0 = x - w / 2f
        val y1 = y + h
        val z0 = -d / 2f
        for (j in 0 until h) for (i in 0 until w) {
            fun front(a: Int, b: Int, z: Float) = floatArrayOf(x0 + a, y1 - b, z)
            quad(front(i, j, z0), front(i + 1, j, z0), front(i + 1, j + 1, z0), front(i, j + 1, z0), 0f, 0f, -1f, skin.getPixel(u + d + i, v + d + j))
            quad(front(w - i, j, -z0), front(w - i - 1, j, -z0), front(w - i - 1, j + 1, -z0), front(w - i, j + 1, -z0), 0f, 0f, 1f, skin.getPixel(u + 2 * d + w + i, v + d + j))
        }
        for (j in 0 until h) for (i in 0 until d) {
            fun side(sx: Float, z: Float, b: Int) = floatArrayOf(sx, y1 - b, z)
            quad(side(x0, -z0 - i, j), side(x0, -z0 - i - 1, j), side(x0, -z0 - i - 1, j + 1), side(x0, -z0 - i, j + 1), -1f, 0f, 0f, skin.getPixel(u + i, v + d + j))
            quad(side(x0 + w, z0 + i, j), side(x0 + w, z0 + i + 1, j), side(x0 + w, z0 + i + 1, j + 1), side(x0 + w, z0 + i, j + 1), 1f, 0f, 0f, skin.getPixel(u + d + w + i, v + d + j))
        }
        for (j in 0 until d) for (i in 0 until w) {
            fun top(a: Int, b: Int) = floatArrayOf(x0 + a, y1, -z0 - b)
            quad(top(i, j), top(i + 1, j), top(i + 1, j + 1), top(i, j + 1), 0f, 1f, 0f, skin.getPixel(u + d + i, v + j))
        }
    }
}

private fun DrawScope.drawModel(skin: Bitmap, hat: Hat, wing: Wing, cape: Cape, yaw: Float, time: Float) {
    val scene = Scene3D(yaw, size.width / 2, size.height / 2, size.height * 1.95f)
    scene.limb(skin, 0, 0, 0f, 24f, 8, 8, 8)
    scene.limb(skin, 16, 16, 0f, 12f, 8, 12, 4)
    scene.limb(skin, 40, 16, -6f, 12f, 4, 12, 4)
    scene.limb(skin, 32, 48, 6f, 12f, 4, 12, 4)
    scene.limb(skin, 0, 16, -2f, 0f, 4, 12, 4)
    scene.limb(skin, 16, 48, 2f, 0f, 4, 12, 4)
    hat.parts.forEach { scene.box(it.x, it.y, it.z, it.w, it.h, it.d, it.c) }

    if (wing.rows.isNotEmpty()) {
        val angle = 0.45f + 0.28f * kotlin.math.sin(time * 3f)
        wing.rows.forEachIndexed { row, line ->
            line.forEachIndexed { col, ch ->
                if (ch != '.') {
                    val out = (line.length - col) * 1.6f
                    val x = 1f + out * kotlin.math.cos(angle)
                    val z = 3f + out * kotlin.math.sin(angle)
                    val c = if (ch == 'o') wing.tip else wing.main
                    scene.box(x, 27f - row * 1.7f, z, 1.6f, 1.7f, 0.8f, c)
                    scene.box(-x, 27f - row * 1.7f, z, 1.6f, 1.7f, 0.8f, c)
                }
            }
        }
    }
    if (cape.emblem.isNotEmpty()) {
        for (row in 0 until 16) {
            val wave = 2.8f + row * 0.22f + kotlin.math.sin(time * 3.5f - row * 0.35f) * row * 0.08f
            for (col in 0 until 10) {
                // col считается слева, если смотреть сзади
                scene.box(-4.5f + col, 23.4f - row * 1.25f, wave, 1.02f, 1.27f, 0.5f, capeColor(cape, col, row))
            }
        }
    }

    scene.quads.sortByDescending { it.depth }
    val path = Path()
    scene.quads.forEach { q ->
        path.reset()
        path.moveTo(q.points[0].x, q.points[0].y)
        for (i in 1..3) path.lineTo(q.points[i].x, q.points[i].y)
        path.close()
        drawPath(path, q.color)
    }
}

@Composable
private fun Wardrobe(onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var hat by remember { mutableStateOf(0) }
    var wing by remember { mutableStateOf(0) }
    var cape by remember { mutableStateOf(0) }
    var base by remember { mutableStateOf(plainSkin()) }
    var message by remember { mutableStateOf("") }
    var installing by remember { mutableStateOf(false) }
    var yaw by remember { mutableStateOf(2.6f) }
    var spin by remember { mutableStateOf(true) }
    var time by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (last != 0L) {
                    val step = (now - last) / 1_000_000_000f
                    time += step
                    if (spin) yaw += step * 0.7f
                }
                last = now
            }
        }
    }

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
                message = "Нужен скин PNG 64×64."
            }
        }
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .pointerInput(Unit) {
                                detectDragGestures(onDragStart = { spin = false }) { change, drag ->
                                    change.consume()
                                    yaw += drag.x * 0.012f
                                }
                            }
                    ) {
                        drawModel(base, hats[hat], wings[wing], capes[cape], yaw, time)
                    }
                    Text("Крутите пальцем", style = MaterialTheme.typography.labelSmall)
                }
                Column(modifier = Modifier.weight(1.2f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Головные уборы", "Крылья", "Плащи").forEachIndexed { index, title ->
                            FilterChip(selected = tab == index, onClick = { tab = index }, label = { Text(title, maxLines = 1) })
                        }
                    }
                    val names = when (tab) {
                        0 -> hats.map { it.name }
                        1 -> wings.map { it.name }
                        else -> capes.map { it.name }
                    }
                    val selected = when (tab) { 0 -> hat; 1 -> wing; else -> cape }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(names.indices.toList()) { index ->
                            val choose = {
                                when (tab) {
                                    0 -> { hat = index }
                                    1 -> { wing = index; cape = 0 }
                                    else -> { cape = index; wing = 0 }
                                }
                                Unit
                            }
                            if (index == selected) {
                                Button(onClick = choose) { Text(names[index], maxLines = 1) }
                            } else {
                                OutlinedButton(onClick = choose) { Text(names[index], maxLines = 1) }
                            }
                        }
                    }
                    if (message.isNotEmpty()) Text(message, style = MaterialTheme.typography.labelMedium)
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !installing,
                        onClick = {
                            val version = VersionsManager.currentVersion.value
                            val info = version?.getVersionInfo()
                            val loader = info?.primaryLoader?.loader?.displayName?.lowercase()
                            if (version == null || loader == null) {
                                message = "Выберите версию с Fabric, NeoForge или Forge."
                            } else {
                                installing = true
                                message = "Скачиваю мод…"
                                scope.launch {
                                    message = withContext(Dispatchers.IO) {
                                        runCatching {
                                            recordMods(version)
                                            val result = installOptimizationMods(
                                                File(version.getGameDir(), "mods"), loader,
                                                info.minecraftVersion, listOf("3dskinlayers")
                                            )
                                            recordMods(version)
                                            result + "\nСохраните вещи и выберите этот скин."
                                        }.getOrElse { "Не получилось скачать. Проверьте интернет." }
                                    }
                                    installing = false
                                }
                            }
                        }
                    ) { Text("Сделать вещи объёмными в игре") }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = {
                            scope.launch {
                                message = runCatching {
                                    val skin = base.copy(Bitmap.Config.ARGB_8888, true)
                                    addHat(skin, hats[hat])
                                    addBack(skin, wings[wing], capes[cape])
                                    val bytes = ByteArrayOutputStream().also {
                                        skin.compress(Bitmap.CompressFormat.PNG, 100, it)
                                    }.toByteArray()
                                    AccountSkinStore.importSkin(bytes)
                                    "Добавлено в «Скины»."
                                }.getOrElse { "Не удалось сохранить." }
                            }
                        }) { Text("Сохранить") }
                        OutlinedButton(onClick = { pick.launch("image/png") }) { Text("Мой скин") }
                        TextButton(onClick = onClose) { Text("Закрыть") }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TirStyle() {
    var dialog by remember { mutableStateOf("") }

    OutlinedButton(
        modifier = Modifier.height(40.dp),
        shape = MaterialTheme.shapes.large,
        onClick = { dialog = "wardrobe" }
    ) { Text("Гардероб", maxLines = 1, softWrap = false) }
    OutlinedButton(
        modifier = Modifier.height(40.dp),
        shape = MaterialTheme.shapes.large,
        onClick = { dialog = "themes" }
    ) { Text("Темы", maxLines = 1, softWrap = false) }

    if (dialog == "wardrobe") Wardrobe(onClose = { dialog = "" })
    if (dialog != "themes") return

    AlertDialog(
        onDismissRequest = { dialog = "" },
        title = { Text("Темы TIRlauncher") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tirThemes.forEach { (name, value) ->
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(value), contentColor = Color.White),
                        onClick = {
                            LauncherSettings.launcherCustomColor.save(value)
                            LauncherSettings.launcherColorTheme.save(ColorThemeType.CUSTOM)
                        }
                    ) { Text(name) }
                }
                Text("Обычные цвета можно вернуть в настройках лаунчера.")
            }
        },
        confirmButton = { TextButton(onClick = { dialog = "" }) { Text("Закрыть") } }
    )
}
