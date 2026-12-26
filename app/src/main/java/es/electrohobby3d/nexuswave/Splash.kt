// NEXUSWAVE-ANDROID - the start: the mark of the owner drawn and moving (letters, orbit, network, radio waves and the name),
// in white, silver and blue. The application is already at work underneath.
// Copyright (C) 2026 JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>. GPL-3.0-or-later.

package es.electrohobby3d.nexuswave

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.electrohobby3d.nexuswave.model.*

/** The part of the drawing of the mark that is shown, in its own units. */
private const val LEFT = 180f
private const val TOP = 20f
private const val WIDE = 920f
private const val HIGH = 465f

private val GROUND = Color(0xFF020817)
private val SILVER = listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFFF8FAFC), Color(0xFF64748B))
private val BLUE = listOf(Color(0xFF7DD3FC), Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF1D4ED8))

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

private class Art {
    val letters = listOf(
        "M 520 132 L 604 132 C 652 132, 672 158, 662 208 L 652 254 C 642 302, 610 320, 560 320 L 496 320 L 526 184 L 566 184 L 546 276 L 572 276 C 596 276, 610 264, 616 238 L 622 204 C 628 178, 618 168, 596 168 L 538 168 Z",
        "M 652 132 L 826 132 L 816 172 L 752 172 L 720 320 L 676 320 L 708 172 L 642 172 Z",
    ).map(::path)
    val orbits = listOf(
        "M 482 288 C 406 266, 402 184, 516 134 C 624 86, 770 90, 818 144 C 844 172, 838 210, 812 234 C 826 200, 822 165, 790 144 C 738 110, 610 116, 516 160 C 438 196, 435 254, 494 272 Z",
        "M 490 168 C 410 222, 400 306, 498 322 C 586 336, 722 304, 792 248 C 808 234, 818 220, 822 204 C 805 225, 782 244, 750 258 C 672 294, 565 306, 508 288 C 458 273, 460 220, 510 178 Z",
    ).map(::path)
    val arcs = listOf(
        "M 814 96 C 854 122, 868 172, 842 224 C 856 176, 842 134, 808 106 Z",
        "M 858 64 C 912 102, 930 172, 892 244 C 912 178, 894 116, 850 76 Z",
        "M 902 32 C 972 82, 994 172, 942 264 C 970 180, 948 98, 892 46 Z",
    ).map(::path)
    val silverName = listOf(
        "M 206 392 L 222 392 L 266 442 L 266 392 L 281 392 L 281 464 L 266 464 L 221 413 L 221 464 L 206 464 Z",
        "M 302 392 L 368 392 L 368 405 L 318 405 L 318 421 L 362 421 L 362 434 L 318 434 L 318 451 L 369 451 L 369 464 L 302 464 Z",
        "M 382 392 L 401 392 L 422 419 L 443 392 L 462 392 L 432 428 L 464 464 L 445 464 L 422 437 L 399 464 L 380 464 L 412 428 Z",
        "M 476 392 L 492 392 L 492 435 C 492 446, 499 452, 512 452 C 525 452, 532 446, 532 435 L 532 392 L 548 392 L 548 436 C 548 455, 534 466, 512 466 C 490 466, 476 455, 476 436 Z",
        "M 578 392 L 626 392 C 631 392, 634 395, 634 399 L 634 405 L 584 405 C 579 405, 577 407, 577 411 C 577 415, 579 417, 584 417 L 616 417 C 630 417, 637 424, 637 438 L 637 444 C 637 458, 629 464, 615 464 L 566 464 L 566 451 L 614 451 C 619 451, 621 449, 621 444 L 621 439 C 621 434, 619 432, 614 432 L 582 432 C 568 432, 561 425, 561 412 L 561 408 C 561 397, 567 392, 578 392 Z",
    ).map(::path)
    val blueName = listOf(
        "M 652 392 L 669 392 L 685 444 L 703 396 L 716 396 L 734 444 L 750 392 L 767 392 L 743 464 L 728 464 L 709 417 L 690 464 L 675 464 Z",
        "M 808 392 L 826 392 L 862 464 L 844 464 L 836 448 L 797 448 L 789 464 L 772 464 Z M 817 408 L 803 435 L 830 435 Z",
        "M 868 392 L 886 392 L 912 446 L 938 392 L 956 392 L 920 464 L 904 464 Z",
        "M 970 392 L 1038 392 L 1038 405 L 986 405 L 986 421 L 1032 421 L 1032 434 L 986 434 L 986 451 L 1039 451 L 1039 464 L 970 464 Z",
    ).map(::path)
    val name = Path().apply { (silverName + blueName).forEach { addPath(it) } }
    val waves = listOf(
        "M -1280 326 C -1060 282, -880 360, -640 326 C -400 292, -220 362, 0 326 C 220 282, 400 360, 640 326 C 880 292, 1060 362, 1280 326 C 1500 282, 1680 360, 1920 326 C 2160 292, 2340 362, 2560 326",
        "M -1280 336 C -1030 368, -850 294, -640 336 C -430 378, -240 296, 0 336 C 250 368, 430 294, 640 336 C 850 378, 1040 296, 1280 336 C 1530 368, 1710 294, 1920 336 C 2130 378, 2320 296, 2560 336",
        "M -1280 330 C -1010 296, -810 364, -640 330 C -470 296, -250 362, 0 330 C 270 296, 470 364, 640 330 C 810 296, 1030 362, 1280 330 C 1550 296, 1750 364, 1920 330 C 2090 296, 2310 362, 2560 330",
    ).map(::path)
}

private val LINKS = listOf(
    Offset(768f, 158f) to Offset(818f, 212f), Offset(744f, 216f) to Offset(818f, 212f), Offset(744f, 216f) to Offset(788f, 278f),
    Offset(818f, 212f) to Offset(788f, 278f), Offset(744f, 216f) to Offset(718f, 316f), Offset(788f, 278f) to Offset(718f, 316f),
)
private val NODES = listOf(Offset(768f, 158f) to 5.5f, Offset(818f, 212f) to 7f, Offset(744f, 216f) to 7.5f, Offset(788f, 278f) to 8.5f, Offset(718f, 316f) to 5f)

private fun DrawScope.mark(art: Art, time: Long) {
    // The light behind, breathing.
    val glow = breath(time, 4_500)
    scale(1f + 0.05f * glow, 1f + 0.05f * glow, Offset(640f, 235f)) {
        scale(1f, 155f / 360f, Offset(640f, 235f)) {
            val aura = Brush.radialGradient(
                0f to Color(0xFF38BDF8).copy(alpha = 0.72f), 0.45f to Color(0xFF0284C7).copy(alpha = 0.28f), 1f to Color.Transparent,
                center = Offset(640f, 235f), radius = 360f,
            )
            drawCircle(aura, 360f, Offset(640f, 235f), alpha = 0.72f + 0.24f * glow)
        }
    }
    // Two sets of waves that run opposite ways.
    translate(-1280f * cycle(time, 15_000)) {
        drawPath(art.waves[0], Color(0xFF7DD3FC).copy(alpha = 0.78f), style = Stroke(2.4f))
        drawPath(art.waves[1], Color(0xFF38BDF8).copy(alpha = 0.6f), style = Stroke(1.6f))
    }
    translate(-1280f + 1280f * cycle(time, 19_000)) { drawPath(art.waves[2], Color(0xFFE0F2FE).copy(alpha = 0.45f), style = Stroke(1.6f)) }
    LINKS.forEach { (from, to) -> drawLine(Color(0xFF7DD3FC).copy(alpha = 0.65f), from, to, strokeWidth = 1.6f) }
    val orbit = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0369A1), Color(0xFFBAE6FD), Color(0xFF0284C7)), Offset(402f, 322f), Offset(844f, 100f))
    val shine = breath(time, 3_500)
    art.orbits.forEach {
        drawPath(it, Color(0xFF38BDF8).copy(alpha = 0.12f + 0.3f * shine), style = Stroke(6f + 6f * shine))
        drawPath(it, orbit)
    }
    translate(5f, 6f) { art.letters.forEach { drawPath(it, Brush.linearGradient(listOf(Color(0xFF475569), Color(0xFF0F172A)), Offset(496f, 132f), Offset(826f, 320f))) } }
    art.letters.forEach { drawPath(it, Brush.verticalGradient(SILVER, 132f, 320f)) }
    NODES.forEachIndexed { index, (at, radius) ->
        val beat = breath(time - (index % 3) * 700L, 2_600)
        drawCircle(Color(0xFF38BDF8).copy(alpha = 0.35f * beat), radius * (1.4f + 0.6f * beat), at)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF0C4A6E)), at, radius), radius, at)
    }
    // The radio waves leave the mark one after another.
    val beam = Brush.linearGradient(listOf(Color(0xFFBAE6FD), Color(0xFF38BDF8), Color(0xFF0369A1)), Offset(808f, 32f), Offset(994f, 264f))
    art.arcs.forEachIndexed { index, arc ->
        val since = time - index * ARC_STEP_MS
        if (since >= 0) {
            val at = cycle(since, ARC_PERIOD_MS)
            translate(-8f + 20f * at, 4f - 10f * at) {
                scale(0.96f + 0.12f * at, 0.96f + 0.12f * at, Offset(745f, 190f)) { drawPath(arc, beam, alpha = arcAlpha(at)) }
            }
        }
    }
    art.silverName.forEach { drawPath(it, Brush.verticalGradient(SILVER, 392f, 466f)) }
    art.blueName.forEach { drawPath(it, Brush.verticalGradient(BLUE, 392f, 466f)) }
    // A gleam that crosses the name.
    val gleam = -240f + 1360f * cycle(time, 2_400)
    clipPath(art.name) {
        drawRect(
            Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.72f), Color.Transparent), gleam, gleam + 220f),
            Offset(gleam, 388f), Size(220f, 82f),
        )
    }
}

/**
 * The first seconds: the mark over the application, which is already at work underneath. A touch ends it. With the animations
 * of the phone switched off the picture stands still and leaves sooner. [frozenAt] draws one instant, for the pictures.
 */
@Composable
fun NexuswaveSplash(frozenAt: Long? = null, onDone: () -> Unit) {
    val context = LocalContext.current
    val still = remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    val art = remember { Art() }
    var time by remember { mutableLongStateOf(frozenAt ?: if (still) 1_200L else 0L) }
    if (frozenAt == null) {
        LaunchedEffect(Unit) {
            if (still) {
                kotlinx.coroutines.delay(700)
            } else {
                val start = withFrameMillis { it }
                while (time < SPLASH_MS + SPLASH_LEAVE_MS) time = withFrameMillis { it - start }
            }
            onDone()
        }
    }
    val words = stringResource(R.string.app_name) + ", " + stringResource(R.string.tagline)
    val appear = (time / 500f).coerceIn(0f, 1f)
    Box(
        Modifier.fillMaxSize().alpha(if (still) 1f else splashAlpha(time)).background(GROUND)
            .background(Brush.radialGradient(listOf(Color(0xFF0A2A5E), Color(0xFF05132E), GROUND)))
            .clickable(remember { MutableInteractionSource() }, indication = null) { onDone() }
            .clearAndSetSemantics { contentDescription = words },
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Canvas(Modifier.widthIn(max = 560.dp).fillMaxWidth().aspectRatio(WIDE / HIGH).alpha(appear)) {
                val unit = size.width / WIDE
                scale(unit * (0.9f + 0.1f * appear), unit * (0.9f + 0.1f * appear), Offset.Zero) {
                    translate(-LEFT + WIDE * (0.1f - 0.1f * appear) / 2, -TOP + HIGH * (0.1f - 0.1f * appear) / 2) { mark(art, time) }
                }
            }
            Text(stringResource(R.string.tagline), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 4.sp, color = Color(0xFFE2E8F0))
        }
    }
}
