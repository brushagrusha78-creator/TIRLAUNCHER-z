package com.movtery.zalithlauncher.ui.screens.content

import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.game.account.wardrobe.skin.AccountSkinStore
import com.movtery.zalithlauncher.game.version.installed.Version
import java.io.File

/** Фирменный скин и новогодний квест TIRlauncher */
@Composable
internal fun TirNewYearExtras(version: Version?) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    // Фирменный скин сразу появляется в списке скинов
    LaunchedEffect(Unit) {
        runCatching { AccountSkinStore.importSkin(Base64.decode(skinData, Base64.DEFAULT)) }
    }

    QuestBanner(onClick = { message = ""; open = true })

    if (!open) return
    val worlds = File(version?.getGameDir() ?: return, "saves").listFiles()?.filter { it.isDirectory }.orEmpty()
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text("Новогодний квест") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Нужна версия 1.21.4. Создайте НОВЫЙ мир с читами, выйдите из него и выберите здесь.")
                worlds.forEach { world ->
                    TextButton(onClick = {
                        message = runCatching {
                            val dir = File(world, "datapacks").apply { mkdirs() }
                            File(dir, "TIR_NewYear_quest.zip").writeBytes(Base64.decode(questData, Base64.DEFAULT))
                            "Готово. Откройте мир «${world.name}»."
                        }.getOrElse { "Не удалось установить." }
                    }) { Text(world.name) }
                }
                if (worlds.isEmpty()) Text("Миров пока нет.")
                Text(message)
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text("Закрыть") } }
    )
}

/** Большая кнопка квеста с рисунком: ночь, ёлка, Дед Мороз, Снегурочка и волшебный блок */
@Composable
private fun QuestBanner(onClick: () -> Unit) {
    Surface(
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().height(90.dp),
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = Color(0xFF111A3A)
    ) {
        Box {
            Canvas(Modifier.matchParentSize()) {
                val u = size.height / 100f
                val w = size.width
                fun circle(x: Float, y: Float, r: Float, c: Color) = drawCircle(c, r * u, Offset(x, y * u))
                fun rect(x: Float, y: Float, rw: Float, rh: Float, c: Color) =
                    drawRoundRect(c, Offset(x, y * u), Size(rw * u, rh * u), CornerRadius(3 * u))
                fun triangle(x: Float, top: Float, half: Float, bottom: Float, c: Color) {
                    val path = Path().apply {
                        moveTo(x, top * u)
                        lineTo(x - half * u, bottom * u)
                        lineTo(x + half * u, bottom * u)
                        close()
                    }
                    drawPath(path, c)
                }

                // луна и снег
                circle(w - 24 * u, 20f, 11f, Color(0xFFFFF0BE))
                circle(w - 19 * u, 16f, 10f, Color(0xFF111A3A))
                for (i in 0 until 40) {
                    circle((i * 97 % 100) / 100f * w, (i * 53 % 90).toFloat(), 0.6f + i % 3 * 0.5f, Color.White)
                }
                circle(w * 0.25f, 150f, 65f, Color(0xFFDCE6F8))
                circle(w * 0.78f, 156f, 70f, Color(0xFFC9D8F2))

                // ёлка
                val tree = w - 38 * u
                triangle(tree, 26f, 17f, 52f, Color(0xFF2E8B57))
                triangle(tree, 42f, 23f, 72f, Color(0xFF277A4C))
                triangle(tree, 58f, 29f, 90f, Color(0xFF206B42))
                rect(tree - 4 * u, 90f, 8f, 8f, Color(0xFF795548))
                circle(tree, 26f, 4f, Color(0xFFFFD54F))
                circle(tree - 7 * u, 48f, 3f, Color(0xFFFF5A5A))
                circle(tree + 8 * u, 67f, 3f, Color(0xFF84D5C9))
                circle(tree - 12 * u, 83f, 3f, Color(0xFFFFD54F))

                // Дед Мороз
                val ded = w - 112 * u
                triangle(ded, 46f, 18f, 94f, Color(0xFFD32F2F))
                circle(ded, 48f, 10f, Color(0xFFFFCDA0))
                triangle(ded, 54f, 11f, 74f, Color.White)
                triangle(ded, 22f, 12f, 43f, Color(0xFFD32F2F))
                rect(ded - 12 * u, 39f, 24f, 6f, Color.White)
                circle(ded - 4 * u, 49f, 1.4f, Color.Black)
                circle(ded + 4 * u, 49f, 1.4f, Color.Black)
                rect(ded + 17 * u, 34f, 3f, 60f, Color(0xFFB0BEC5))
                circle(ded + 18.5f * u, 32f, 5f, Color(0xFF9BE7FF))

                // Снегурочка
                val girl = w - 76 * u
                triangle(girl, 52f, 14f, 94f, Color(0xFF4FC3F7))
                circle(girl, 56f, 8f, Color(0xFFFFCDA0))
                triangle(girl, 36f, 11f, 51f, Color(0xFFB3E5FC))
                rect(girl + 6 * u, 54f, 4f, 24f, Color(0xFFFFD54F))
                circle(girl - 3 * u, 56f, 1.2f, Color.Black)
                circle(girl + 3 * u, 56f, 1.2f, Color.Black)

                // волшебный блок
                val block = w - 148 * u
                rect(block - 9 * u, 76f, 18f, 18f, Color(0xFF825F45))
                rect(block - 9 * u, 76f, 18f, 6f, Color(0xFF50AA50))
            }
            Column(
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 14.dp)
            ) {
                Text("Новогодний", color = Color.White, style = MaterialTheme.typography.titleSmall)
                Text("квест", color = Color(0xFFFFD646), style = MaterialTheme.typography.titleLarge)
                Text("Один блок", color = Color.White, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private val skinData = listOf(
    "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"
).joinToString("")

private val questData = listOf(
    "UEsDBBQAAAAIAFMSnl3VZ7unYQAAAG8AAAALAAAAcGFjay5tY21ldGGrVipITM5WslKoBjPi0/KLchNLgHwzQx0FpZTU4uSizIKS",
    "zPw8oJBSiGeQlcKFvRf2XdgExJuBeAuQt+PCToULu4BCWy82XmwCyW9QgErtu7BH4cLGC7uBjF0XtirV1gIAUEsDBBQAAAAIAFMS",
    "nl0kjr+yGQAAABcAAAAmAAAAZGF0YS9taW5lY3JhZnQvdGFncy9mdW5jdGlvbi9sb2FkLmpzb26rVipLzClNLVayilYqySyyyslP",
    "TFGKrQUAUEsDBBQAAAAIAFMSnl2m/HQSGQAAABcAAAAmAAAAZGF0YS9taW5lY3JhZnQvdGFncy9mdW5jdGlvbi90aWNrLmpzb26r",
    "VipLzClNLVayilYqySyyKslMzlaKrQUAUEsDBBQAAAAIAFMSnl1J2K1NbwAAAKoAAAAhAAAAZGF0YS90aXIvZnVuY3Rpb24vbG9h",
    "ZC5tY2Z1bmN0aW9ufY07DsIwEER7n2IleiTaXAbZ64lw8AftBwGnJ3FDRzkzT2+UhyCNKJlG2sBWnlCKOZMVoeytvYP+Y673Uiu1",
    "0sESVzsfEXn5FZ/RUkHAC+wG8l6hStNJJ4X5Y161aHzbtRcS77R6329GP6ZlQuELUEsDBBQAAAAIAFMSnl0d/lUfnwAAACMBAAAi",
    "AAAAZGF0YS90aXIvZnVuY3Rpb24vc2V0dXAubWNmdW5jdGlvbnWO0QrCMAxF3/sVAZ8L68Z88A/8CunabI7VpiStsr93KwqCDJLL",
    "JTncZCR2GMh6sN6DNufatZQ4YhzIsocU7IosIJjhtElJkGcGc8gMgdwiFWqOg7Kd8BM02QdyCQgLYrrGJ8ZMvELmgmqDax400PbN",
    "phNbkVudqXEOAXRfN9qA7qozIJFev0j3Jfp/QNwd/X58LNHlmeL+1CUmB62oN1BLAwQUAAAACABTEp5dF48lySoBAAAABAAAIAAA",
    "AGRhdGEvdGlyL2Z1bmN0aW9uL25wYy5tY2Z1bmN0aW9uvZLNSsNAFEb3PkWYTTdROrZRmV1xId10o7gpJUyTazIwP2XmplpCQHDh",
    "C7h04xsIKkLBPsPkjUxAVBAplOrqm7nMHC58xxVKGR1wq4yNHXKdBru9vSjYj2jQbbIc6nkhNVg+lcDoNByZE8vnAhft5TQ3lwOr",
    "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",
    "GvPCv2XNb7yEG/I7j93QPfC6BB5tlE9NOIe78cMmPC/tjOieJpZEv/En4sj3nvPU3RaE7o6XPP5BKc8z+S/mzvIr+5Wj3R/4jeYD",
    "UEsBAhQDFAAAAAgAUxKeXdVnu6dhAAAAbwAAAAsAAAAAAAAAAAAAAIABAAAAAHBhY2subWNtZXRhUEsBAhQDFAAAAAgAUxKeXSSO",
    "v7IZAAAAFwAAACYAAAAAAAAAAAAAAIABigAAAGRhdGEvbWluZWNyYWZ0L3RhZ3MvZnVuY3Rpb24vbG9hZC5qc29uUEsBAhQDFAAA",
    "AAgAUxKeXab8dBIZAAAAFwAAACYAAAAAAAAAAAAAAIAB5wAAAGRhdGEvbWluZWNyYWZ0L3RhZ3MvZnVuY3Rpb24vdGljay5qc29u",
    "UEsBAhQDFAAAAAgAUxKeXUnYrU1vAAAAqgAAACEAAAAAAAAAAAAAAIABRAEAAGRhdGEvdGlyL2Z1bmN0aW9uL2xvYWQubWNmdW5j",
    "dGlvblBLAQIUAxQAAAAIAFMSnl0d/lUfnwAAACMBAAAiAAAAAAAAAAAAAACAAfIBAABkYXRhL3Rpci9mdW5jdGlvbi9zZXR1cC5t",
    "Y2Z1bmN0aW9uUEsBAhQDFAAAAAgAUxKeXRePJckqAQAAAAQAACAAAAAAAAAAAAAAAIAB0QIAAGRhdGEvdGlyL2Z1bmN0aW9uL25w",
    "Yy5tY2Z1bmN0aW9uUEsBAhQDFAAAAAgAUxKeXf4ypvhOAQAAMwIAACEAAAAAAAAAAAAAAIABOQQAAGRhdGEvdGlyL2Z1bmN0aW9u",
    "L2pvaW4ubWNmdW5jdGlvblBLAQIUAxQAAAAIAFMSnl32tMYgFAEAAFMDAAAhAAAAAAAAAAAAAACAAcYFAABkYXRhL3Rpci9mdW5j",
    "dGlvbi90aWNrLm1jZnVuY3Rpb25QSwECFAMUAAAACABTEp5dJ84AbVUBAAA0BgAAIwAAAAAAAAAAAAAAgAEZBwAAZGF0YS90aXIv",
    "ZnVuY3Rpb24vYnJva2VuLm1jZnVuY3Rpb25QSwECFAMUAAAACABTEp5doQT6rCUBAABnAgAAIwAAAAAAAAAAAAAAgAGvCAAAZGF0",
    "YS90aXIvZnVuY3Rpb24vZ3J1bXB5Lm1jZnVuY3Rpb25QSwECFAMUAAAACABTEp5dtS0FUh8BAADHAQAAIgAAAAAAAAAAAAAAgAEV",
    "CgAAZGF0YS90aXIvZnVuY3Rpb24vZG9uZTEubWNmdW5jdGlvblBLAQIUAxQAAAAIAFMSnl32b7xeRQEAABUCAAAiAAAAAAAAAAAA",
    "AACAAXQLAABkYXRhL3Rpci9mdW5jdGlvbi9kb25lMi5tY2Z1bmN0aW9uUEsBAhQDFAAAAAgAUxKeXeWtSsggAQAAwgEAACIAAAAA",
    "AAAAAAAAAIAB+QwAAGRhdGEvdGlyL2Z1bmN0aW9uL2RvbmUzLm1jZnVuY3Rpb25QSwECFAMUAAAACABTEp5dt7Y1UDcBAAD0AQAA",
    "IgAAAAAAAAAAAAAAgAFZDgAAZGF0YS90aXIvZnVuY3Rpb24vZG9uZTQubWNmdW5jdGlvblBLAQIUAxQAAAAIAFMSnl0hcfVcYgAA",
    "AHYAAAAiAAAAAAAAAAAAAACAAdAPAABkYXRhL3Rpci9mdW5jdGlvbi9kb25lNS5tY2Z1bmN0aW9uUEsBAhQDFAAAAAgAUxKeXcwD",
    "4T0sAQAA7QEAACMAAAAAAAAAAAAAAIABchAAAGRhdGEvdGlyL2Z1bmN0aW9uL2ZpbmFsZS5tY2Z1bmN0aW9uUEsFBgAAAAAQABAA",
    "7wQAAN8RAAAAAA=="
).joinToString("")
