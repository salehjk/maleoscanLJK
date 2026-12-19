package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaleoDarkTheme
import com.example.ui.theme.MaleoBgBottom
import com.example.ui.theme.MaleoBgMid
import com.example.ui.theme.MaleoBgTop
import com.example.ui.theme.MaleoCardBottomDark
import com.example.ui.theme.MaleoCardTopDark
import com.example.ui.theme.MaleoElectricBlue
import com.example.ui.theme.MaleoGlassBorderDark
import com.example.ui.theme.MaleoGold
import com.example.ui.theme.MaleoGoldBright
import com.example.ui.theme.MaleoGoldWarm
import com.example.ui.theme.MaleoGreen
import com.example.ui.theme.MaleoGreenBright
import com.example.ui.theme.MaleoGreenDeep
import com.example.ui.theme.MaleoNavy
import com.example.ui.theme.MaleoNavyMid
import com.example.ui.theme.MaleoOffWhite
import com.example.ui.theme.MaleoSkyGlow

/**
 * Latar belakang kosmik biru navy gelap dengan cahaya diagonal elektrik (Mode Gelap)
 * atau gradien es-biru lembut elegan (Mode Terang).
 */
@Composable
fun MaleoScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (isDark) {
                    Brush.verticalGradient(
                        colors = listOf(MaleoBgTop, MaleoBgMid, Color(0xFF071535), MaleoBgBottom)
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFF6F9FF), MaleoOffWhite, Color(0xFFE7EFFC))
                    )
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (isDark) {
                // Pancaran cahaya biru elektrik di sudut kanan atas (selaras mockup)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MaleoElectricBlue.copy(alpha = 0.28f),
                            MaleoSkyGlow.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.88f, h * 0.06f),
                        radius = w * 0.82f
                    ),
                    radius = w * 0.82f,
                    center = Offset(w * 0.88f, h * 0.06f)
                )
                // Garis berkas cahaya melengkung di bagian atas kanan
                val beam = Path().apply {
                    moveTo(w * 0.42f, 0f)
                    quadraticTo(w * 0.78f, h * 0.06f, w * 1.05f, h * 0.16f)
                    lineTo(w * 1.05f, h * 0.10f)
                    quadraticTo(w * 0.82f, h * 0.03f, w * 0.56f, 0f)
                    close()
                }
                drawPath(
                    path = beam,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            MaleoSkyGlow.copy(alpha = 0.18f),
                            MaleoElectricBlue.copy(alpha = 0.06f)
                        )
                    )
                )
                // Cahaya ambien lembut di tengah kiri
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1D4ED8).copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.12f, h * 0.48f),
                        radius = w * 0.7f
                    ),
                    radius = w * 0.7f,
                    center = Offset(w * 0.12f, h * 0.48f)
                )
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MaleoElectricBlue.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.90f, h * 0.05f),
                        radius = w * 0.75f
                    ),
                    radius = w * 0.75f,
                    center = Offset(w * 0.90f, h * 0.05f)
                )
            }
        }
        content()
    }
}

/**
 * Logo resmi Maleo Scan dengan aset WebP latar transparan.
 * Otomatis memilih varian teks putih untuk mode gelap dan teks navy untuk mode terang.
 */
@Composable
fun MaleoBrandMark(
    modifier: Modifier = Modifier,
    logoHeight: Dp = 44.dp,
    forceDarkSurface: Boolean = false
) {
    val isDark = forceDarkSurface || LocalMaleoDarkTheme.current
    val logoRes = if (isDark) R.drawable.logo_maleo_scan_dark else R.drawable.logo_maleo_scan
    Image(
        painter = painterResource(id = logoRes),
        contentDescription = stringResource(id = R.string.cd_logo_maleo),
        modifier = modifier.height(logoHeight),
        contentScale = ContentScale.Fit
    )
}

/**
 * Kartu kaca premium bergaya Midnight Navy Sapphire (gelap) atau Frosted White (terang)
 * dengan bingkai bercahaya dan gelombang aksen opsional di sudut kanan bawah.
 */
@Composable
fun MaleoGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    cornerRadius: Dp = 20.dp,
    showBottomWave: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    val rimAccent = accentColor ?: if (isDark) MaleoGlassBorderDark else Color(0xFFBBD0F0)

    val bgBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                MaleoCardTopDark.copy(alpha = 0.86f),
                MaleoCardBottomDark.copy(alpha = 0.94f)
            ),
            start = Offset(0f, 0f),
            end = Offset(600f, 600f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White,
                Color(0xFFF6F9FF)
            )
        )
    }

    val borderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                rimAccent.copy(alpha = 0.65f),
                MaleoGlassBorderDark.copy(alpha = 0.30f),
                rimAccent.copy(alpha = 0.55f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                rimAccent.copy(alpha = 0.45f),
                Color(0xFFD4E1F5)
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        if (showBottomWave && accentColor != null) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                // Soft glow under wave
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isDark) 0.30f else 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.90f, h * 0.92f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.90f, h * 0.92f)
                )
                // Flowing wave ribbon layer 1
                val wave1 = Path().apply {
                    moveTo(w * 0.28f, h)
                    cubicTo(w * 0.52f, h * 0.88f, w * 0.68f, h * 0.52f, w, h * 0.48f)
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = wave1,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isDark) 0.12f else 0.08f),
                            accentColor.copy(alpha = if (isDark) 0.48f else 0.24f)
                        ),
                        start = Offset(w * 0.3f, h),
                        end = Offset(w, h * 0.5f)
                    )
                )
                // Flowing wave ribbon highlight layer 2
                val wave2 = Path().apply {
                    moveTo(w * 0.45f, h)
                    cubicTo(w * 0.65f, h * 0.86f, w * 0.78f, h * 0.64f, w, h * 0.66f)
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = wave2,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isDark) 0.22f else 0.12f),
                            accentColor.copy(alpha = if (isDark) 0.62f else 0.30f)
                        )
                    )
                )
                // Crisp luminous top edge along wave
                val waveStroke = Path().apply {
                    moveTo(w * 0.35f, h)
                    cubicTo(w * 0.56f, h * 0.86f, w * 0.70f, h * 0.54f, w, h * 0.50f)
                }
                drawPath(
                    path = waveStroke,
                    color = accentColor.copy(alpha = if (isDark) 0.65f else 0.38f),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Tombol utama hijau zamrud mengilap (seperti tombol "Mulai Scan" di mockup).
 */
@Composable
fun MaleoPrimaryGreenButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(16.dp)
    val bgBrush = if (enabled) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF2FE28F),
                MaleoGreen,
                MaleoGreenDeep
            )
        )
    } else {
        Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
    }
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFA7F3D0).copy(alpha = if (enabled) 0.85f else 0.2f),
                        MaleoGreenBright.copy(alpha = if (enabled) 0.55f else 0.15f)
                    )
                ),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tombol sekunder kaca biru safir dengan bingkai menyala (seperti tombol "Kelola Ujian" di mockup).
 */
@Composable
fun MaleoSecondaryNavyButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaleoSkyGlow,
    enabled: Boolean = true
) {
    val isDark = LocalMaleoDarkTheme.current
    val shape = RoundedCornerShape(16.dp)
    val bgBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF183D84),
                Color(0xFF0D2354),
                Color(0xFF08173A)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color.White, Color(0xFFEAF1FC))
        )
    }
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        MaleoSkyGlow.copy(alpha = if (isDark) 0.72f else 0.55f),
                        MaleoElectricBlue.copy(alpha = if (isDark) 0.45f else 0.35f)
                    )
                ),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isDark) iconTint else MaleoElectricBlue,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (isDark) Color.White else MaleoNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tombol aksen emas bercahaya (untuk aksi simpan kunci / ekspor utama).
 */
@Composable
fun MaleoGoldButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(MaleoGoldBright, MaleoGoldWarm, MaleoGold)
                )
            )
            .border(
                width = 1.dp,
                color = Color(0xFFFDE68A).copy(alpha = 0.85f),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF1E1300),
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF1E1300),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Banner Hero Dashboard persis seperti mockup:
 * Badge emas "OMR PRESISI • 100% OFFLINE", judul putih tebal, gelombang biru-emas,
 * dan ilustrasi LJS miring dengan 4 sudut kuning bercahaya & garis laser pemindaian.
 */
@Composable
fun MaleoHeroBanner(
    title: String,
    subtitle: String,
    badgeText: String,
    modifier: Modifier = Modifier,
    showSheetIllustration: Boolean = true,
    trailing: @Composable (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0C2A6B),
                        Color(0xFF1547A8),
                        Color(0xFF0A2460)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 450f)
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        MaleoSkyGlow.copy(alpha = 0.72f),
                        Color(0xFF2563EB).copy(alpha = 0.45f),
                        MaleoGoldBright.copy(alpha = 0.50f)
                    )
                ),
                shape = shape
            )
    ) {
        // Gelombang biru & emas bercahaya di bagian bawah banner (persis mockup)
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // Glow biru kanan atas
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(w * 0.72f, h * 0.20f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.72f, h * 0.20f)
            )
            // Gelombang biru bawah kiri-tengah
            val blueWave = Path().apply {
                moveTo(0f, h * 0.84f)
                cubicTo(w * 0.22f, h * 0.72f, w * 0.38f, h * 0.94f, w * 0.60f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = blueWave,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF22D3EE).copy(alpha = 0.52f),
                        Color(0xFF2563EB).copy(alpha = 0.65f),
                        Color(0xFF1D4ED8).copy(alpha = 0.25f)
                    )
                )
            )
            // Gelombang emas bawah tengah-kanan
            val goldWave = Path().apply {
                moveTo(w * 0.36f, h)
                cubicTo(w * 0.52f, h * 0.80f, w * 0.66f, h * 0.86f, w * 0.84f, h)
                close()
            }
            drawPath(
                path = goldWave,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        MaleoGoldWarm.copy(alpha = 0.65f),
                        MaleoGoldBright.copy(alpha = 0.90f),
                        Color(0xFFFEF08A).copy(alpha = 0.45f)
                    )
                )
            )
            // Garis cahaya halus mengikuti lengkung gelombang
            val waveLine = Path().apply {
                moveTo(0f, h * 0.85f)
                cubicTo(w * 0.24f, h * 0.72f, w * 0.42f, h * 0.92f, w * 0.68f, h * 0.88f)
            }
            drawPath(
                path = waveLine,
                color = Color(0xFF7DD3FC).copy(alpha = 0.65f),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    color = Color(0xFF0A1E4D).copy(alpha = 0.65f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.2.dp, MaleoGoldBright.copy(alpha = 0.85f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp
                        ),
                        color = MaleoGoldBright,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    ),
                    color = Color(0xFFD6E6FF)
                )
            }

            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            } else if (showSheetIllustration) {
                Spacer(Modifier.width(10.dp))
                OmrHeroSheetIllustration(modifier = Modifier.size(width = 104.dp, height = 112.dp))
            }
        }
    }
}

/**
 * Ilustrasi LJS miring dengan 4 sudut kuning bercahaya & sinar laser scan emas (persis mockup).
 */
@Composable
private fun OmrHeroSheetIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Ambient golden glow behind sheet
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(MaleoGoldBright.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(w * 0.52f, h * 0.52f),
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = Offset(w * 0.52f, h * 0.52f)
        )

        // Tilted LJS sheet card
        rotate(degrees = 7f, pivot = Offset(w * 0.5f, h * 0.5f)) {
            val left = w * 0.14f
            val top = h * 0.11f
            val cardW = w * 0.72f
            val cardH = h * 0.78f

            // Sheet shadow
            drawRoundRect(
                color = Color(0xFF040D24).copy(alpha = 0.45f),
                topLeft = Offset(left + 3.dp.toPx(), top + 4.dp.toPx()),
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            // Sheet surface
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFDCEBFF), Color(0xFF9AC5FF))
                ),
                topLeft = Offset(left, top),
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            // Header bar on sheet
            drawRoundRect(
                color = Color(0xFF1E3A8A).copy(alpha = 0.80f),
                topLeft = Offset(left + cardW * 0.22f, top + cardH * 0.10f),
                size = Size(cardW * 0.56f, cardH * 0.06f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )

            // 5 rows × 4 bubbles
            val filledPairs = setOf(0 to 0, 1 to 2, 2 to 1, 3 to 3, 4 to 1)
            val rows = 5
            val cols = 4
            val startX = left + cardW * 0.20f
            val startY = top + cardH * 0.26f
            val stepX = (cardW * 0.64f) / (cols - 1)
            val stepY = (cardH * 0.58f) / (rows - 1)
            val bubbleR = cardW * 0.065f

            for (r in 0 until rows) {
                val cy = startY + r * stepY
                for (c in 0 until cols) {
                    val cx = startX + c * stepX
                    if ((r to c) in filledPairs) {
                        drawCircle(
                            color = Color(0xFF1D4ED8),
                            radius = bubbleR,
                            center = Offset(cx, cy)
                        )
                    } else {
                        drawCircle(
                            color = Color(0xFF1E3A8A).copy(alpha = 0.65f),
                            radius = bubbleR,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }
            }
        }

        // 4 Glowing golden corner scan brackets
        val bLen = w * 0.19f
        val padX = w * 0.06f
        val padY = h * 0.08f
        val bracketStroke = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
        val glowStroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)

        fun drawCornerBracket(p1: Offset, corner: Offset, p2: Offset) {
            val path = Path().apply {
                moveTo(p1.x, p1.y)
                lineTo(corner.x, corner.y)
                lineTo(p2.x, p2.y)
            }
            drawPath(path, MaleoGoldWarm.copy(alpha = 0.35f), style = glowStroke)
            drawPath(path, MaleoGoldBright, style = bracketStroke)
        }

        // Top-Left
        drawCornerBracket(
            Offset(padX + bLen, padY),
            Offset(padX, padY),
            Offset(padX, padY + bLen)
        )
        // Top-Right
        drawCornerBracket(
            Offset(w - padX - bLen, padY),
            Offset(w - padX, padY),
            Offset(w - padX, padY + bLen)
        )
        // Bottom-Left
        drawCornerBracket(
            Offset(padX, h - padY - bLen),
            Offset(padX, h - padY),
            Offset(padX + bLen, h - padY)
        )
        // Bottom-Right
        drawCornerBracket(
            Offset(w - padX, h - padY - bLen),
            Offset(w - padX, h - padY),
            Offset(w - padX - bLen, h - padY)
        )

        // Glowing horizontal laser scan line across sheet
        val laserY = h * 0.52f
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    MaleoGoldBright.copy(alpha = 0.42f),
                    Color.Transparent
                ),
                startY = laserY - 12.dp.toPx(),
                endY = laserY + 12.dp.toPx()
            ),
            topLeft = Offset(0f, laserY - 12.dp.toPx()),
            size = Size(w, 24.dp.toPx())
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFFEF08A),
                    Color.White,
                    Color(0xFFFEF08A),
                    Color.Transparent
                )
            ),
            start = Offset(2.dp.toPx(), laserY),
            end = Offset(w - 2.dp.toPx(), laserY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Kartu Metrik 2×2 persis seperti mockup dengan ikon lingkaran bercahaya & gelombang aksen bawah kanan.
 */
@Composable
fun MetricStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val isDark = LocalMaleoDarkTheme.current
    MaleoGlassCard(
        modifier = modifier,
        accentColor = accentColor,
        cornerRadius = 18.dp,
        showBottomWave = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isDark) 0.34f else 0.20f),
                            accentColor.copy(alpha = if (isDark) 0.14f else 0.08f)
                        )
                    )
                )
                .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isDark) accentColor else accentColor,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Tile Menu Cepat bergaya kaca dengan ikon lingkaran bercahaya di tengah (persis mockup).
 */
@Composable
fun QuickMenuTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalMaleoDarkTheme.current
    MaleoGlassCard(
        modifier = modifier,
        accentColor = MaleoSkyGlow,
        cornerRadius = 16.dp,
        showBottomWave = false,
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 6.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isDark) 0.36f else 0.22f),
                                accentColor.copy(alpha = if (isDark) 0.12f else 0.08f)
                            )
                        )
                    )
                    .border(1.dp, accentColor.copy(alpha = 0.50f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Badge status pill dengan bingkai menyala dan titik indikator opsional (seperti "OpenCV Offline" di mockup).
 */
@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = false
) {
    val isDark = LocalMaleoDarkTheme.current
    Surface(
        modifier = modifier,
        color = color.copy(alpha = if (isDark) 0.16f else 0.12f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = if (isDark) 0.55f else 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (isDark) color else color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val isDark = LocalMaleoDarkTheme.current
    MaleoGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColor = MaleoSkyGlow,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                MaleoElectricBlue.copy(alpha = if (isDark) 0.42f else 0.18f),
                                MaleoElectricBlue.copy(alpha = if (isDark) 0.14f else 0.06f)
                            )
                        )
                    )
                    .border(1.dp, MaleoSkyGlow.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isDark) MaleoSkyGlow else MaleoElectricBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (action != null) {
                Spacer(Modifier.height(14.dp))
                action()
            }
        }
    }
}

/**
 * Grafik batang distribusi nilai siswa menggunakan Compose Canvas responsif.
 */
@Composable
fun ScoreDistributionBarChart(
    buckets: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val isDark = LocalMaleoDarkTheme.current
    val maxCount = (buckets.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    val barColors = listOf(
        Color(0xFFEF4444),
        Color(0xFFF97316),
        MaleoGoldBright,
        MaleoSkyGlow,
        MaleoGreenBright
    )
    val trackColor = if (isDark) Color(0xFF0E234E) else MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
        ) {
            val count = buckets.size.coerceAtLeast(1)
            val gap = 14.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(12f)
            val chartHeight = size.height - 8.dp.toPx()

            buckets.forEachIndexed { idx, (_, value) ->
                val x = idx * (barWidth + gap)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )
                val ratio = value.toFloat() / maxCount.toFloat()
                val h = (chartHeight * ratio).coerceAtLeast(if (value > 0) 10.dp.toPx() else 0f)
                if (h > 0f) {
                    val col = barColors[idx % barColors.size]
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(col, col.copy(alpha = 0.65f)),
                            startY = chartHeight - h,
                            endY = chartHeight
                        ),
                        topLeft = Offset(x, chartHeight - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            buckets.forEach { (range, count) ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = range,
                        style = MaterialTheme.typography.labelMedium,
                        color = labelColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
