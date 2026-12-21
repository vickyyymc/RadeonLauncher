package com.israadev.nuxlauncher.ui.dialogs

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.israadev.nuxlauncher.ui.components.AmberActionButton
import com.israadev.nuxlauncher.ui.components.AmberOverlay
import com.israadev.nuxlauncher.ui.i18n.Text
import kotlin.math.floor

private val ProgressCardShape = RoundedCornerShape(30.dp)
private val ProgressCardFill = Color(0xFF18171C)
private val TrackColor = Color(0xFF2A2528)
private val RingInnerFill = Color(0xFF101014)
private val BrandLabel = Color(0xFFFFB02E)
private val BrandText = Color(0xFFD6C8C2)

// Palet RadeonLauncher: kuning, oranye, merah, lalu kembali ke kuning (berputar tanpa sambungan).
private val BrandPalette = listOf(
    Color(0xFFFFE14D),
    Color(0xFFFF8A1F),
    Color(0xFFE0161F),
    Color(0xFFFF8A1F),
    Color(0xFFFFE14D)
)

/** Warna palet pada posisi [t]; nilai di luar 0..1 diulang. */
private fun brandAt(t: Float): Color {
    val x = t - floor(t)
    val s = x * 4f
    val i = s.toInt().coerceIn(0, 3)
    return lerp(BrandPalette[i], BrandPalette[i + 1], s - i)
}

/** [count] warna palet yang digeser sejauh [phase] (0..1) supaya gradasinya terlihat mengalir. */
private fun brandColors(phase: Float, count: Int = 9): List<Color> =
    List(count) { brandAt(it / (count - 1f) + phase) }

/**
 * Pop up proses unduh game, tema RadeonLauncher: kartu di tengah layar dengan banner gambar di atas
 * (res/drawable-nodpi/banner_unduh.jpg, ditampilkan utuh tanpa dipotong) dan satu baris isi di
 * bawahnya: cincin kemajuan dengan persen, nama instance, bar kemajuan, keterangan tahap, dan tombol Batal.
 *
 * Ukuran kartu di layar lebar sama seperti sebelumnya (lebar maksimal 560 dp, perbandingan 908:380).
 * Warna cincin dan bar bergradasi kuning-oranye-merah yang mengalir pelan; satu-satunya animasi yang
 * berjalan terus adalah fase warna itu, dan nilainya hanya dibaca saat menggambar.
 *
 * [onCancel] bila diisi memunculkan tombol Batal. Pop up tetap tidak bisa ditutup dengan ketukan di
 * luar atau tombol kembali, jadi unduhan tidak terhenti tanpa sengaja.
 */
@Composable
fun NuxDownloadProgressDialog(
    instanceName: String,
    progress: Float,
    message: String,
    onDismissRequest: () -> Unit = {},
    onCancel: (() -> Unit)? = null
) {
    val fraction = progress.coerceIn(0f, 1f)
    val percent = (fraction * 100f).toInt()

    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val enter = animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "downloadEnter"
    )

    val shownFraction = animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "downloadFraction"
    )
    val phase = rememberInfiniteTransition(label = "downloadColor").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 3200, easing = LinearEasing)),
        label = "downloadPhase"
    )

    AmberOverlay(
        onDismiss = onDismissRequest,
        dismissOnScrimTap = false,
        scrimAlpha = 0.72f
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val stacked = maxWidth < 440.dp && maxHeight >= 330.dp
            // Layar lebar: tinggi kartu mengikuti perbandingan 908:380 seperti tampilan sebelumnya.
            val fixedRatio = !stacked

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = if (stacked) 380.dp else 560.dp)
                    .fillMaxWidth(if (stacked) 0.9f else 0.92f)
                    .graphicsLayer {
                        val e = enter.value
                        alpha = e
                        scaleX = 0.94f + 0.06f * e
                        scaleY = 0.94f + 0.06f * e
                    }
                    .clip(ProgressCardShape)
                    .background(ProgressCardFill, ProgressCardShape)
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                Color(0xFFFF8A1F).copy(alpha = 0.6f),
                                Color(0xFFE0161F).copy(alpha = 0.6f)
                            )
                        ),
                        ProgressCardShape
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (fixedRatio) Modifier.aspectRatio(908f / 380f) else Modifier)
                ) {
                    // Banner: rasio asli gambar (734:224), tidak dipotong dan tidak ditarik.
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(734f / 224f)) {
                        // Dicari lewat nama supaya build tidak gagal bila gambar banner_unduh.jpg belum diunggah.
                        val bannerContext = LocalContext.current
                        val bannerId = remember {
                            bannerContext.resources.getIdentifier("banner_unduh", "drawable", bannerContext.packageName)
                        }
                        if (bannerId != 0) {
                            Image(
                                painter = painterResource(id = bannerId),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.matchParentSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(Brush.linearGradient(listOf(Color(0xFF4A0A10), Color(0xFF8A2A10))))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.78f to Color.Transparent,
                                        1f to ProgressCardFill
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .drawBehind {
                                    drawRect(Brush.horizontalGradient(brandColors(phase.value, 5)))
                                }
                        )
                    }

                    val rowModifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                    Row(
                        modifier = if (fixedRatio) rowModifier.weight(1f) else rowModifier,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProgressRing(
                            fraction = shownFraction,
                            phase = phase,
                            percent = percent
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = instanceName,
                                    color = Color.White,
                                    fontSize = 21.sp,
                                    lineHeight = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Mengunduh game",
                                    color = BrandLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    maxLines = 1
                                )
                            }
                            ProgressBar(
                                fraction = shownFraction,
                                phase = phase,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                            Text(
                                text = message.ifBlank { "Menyiapkan file game..." },
                                color = BrandText,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                        if (onCancel != null) {
                            Spacer(modifier = Modifier.width(12.dp))
                            AmberActionButton(
                                text = "Batal",
                                onClick = onCancel,
                                filled = false,
                                height = 38.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Cincin kemajuan bergradasi warna RadeonLauncher; persen ditulis di tengahnya. */
@Composable
private fun ProgressRing(
    fraction: androidx.compose.runtime.State<Float>,
    phase: androidx.compose.runtime.State<Float>,
    percent: Int
) {
    Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
            val inset = stroke / 2f
            val arc = Size(size.width - stroke, size.height - stroke)
            drawCircle(color = RingInnerFill, radius = size.minDimension / 2f - stroke)
            drawArc(
                color = TrackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arc,
                style = Stroke(width = stroke)
            )
            val sweep = 360f * fraction.value
            if (sweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = brandColors(phase.value),
                        center = center
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arc,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = "$percent%",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
    }
}

/** Bar kemajuan tipis dengan gradasi yang mengalir. */
@Composable
private fun ProgressBar(
    fraction: androidx.compose.runtime.State<Float>,
    phase: androidx.compose.runtime.State<Float>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(CircleShape)
            .background(TrackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.value.coerceIn(0f, 1f))
                .clip(CircleShape)
                .drawBehind {
                    drawRect(
                        Brush.horizontalGradient(
                            colors = brandColors(phase.value),
                            startX = 0f,
                            endX = size.width
                        )
                    )
                }
        )
    }
}
