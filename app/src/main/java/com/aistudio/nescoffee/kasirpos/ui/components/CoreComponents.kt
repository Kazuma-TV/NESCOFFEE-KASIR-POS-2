package com.aistudio.nescoffee.kasirpos.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aistudio.nescoffee.kasirpos.data.settings.MotionLevel
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalAppSettings
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.ui.theme.tabular
import com.aistudio.nescoffee.kasirpos.util.Formatters
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object OdometerDigitDiff {
    data class DigitSlot(val index: Int, val oldChar: Char?, val newChar: Char, val changed: Boolean)
    fun diff(oldFormatted: String, newFormatted: String): List<DigitSlot> {
        val oldPad = oldFormatted.padStart(newFormatted.length, ' ')
        return newFormatted.indices.map { i ->
            val o = oldPad[i].takeIf { it != ' ' }
            DigitSlot(i, o, newFormatted[i], o != newFormatted[i])
        }
    }
    fun direction(oldAmount: Long, newAmount: Long): Int = when { newAmount > oldAmount -> 1; newAmount < oldAmount -> -1; else -> 0 }
}

@Composable
fun AppMoneyText(
    amount: Long, modifier: Modifier = Modifier, style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified, prefix: String = "Rp ", rolling: Boolean = false, maxLines: Int = 1
) {
    val settings = LocalAppSettings.current
    val tabularStyle = remember(style) { style.tabular() }
    val allowRolling = rolling && settings.motionLevel == MotionLevel.PENUH
    val formattedNumber = remember(amount) { Formatters.formatRupiahNumber(amount) }
    val signPrefix = if (amount < 0L) "-$prefix" else prefix
    if (!allowRolling) {
        Text("$signPrefix$formattedNumber", modifier, style = tabularStyle, color = color, maxLines = maxLines, softWrap = false, overflow = TextOverflow.Ellipsis)
    } else {
        var previousAmount by remember { mutableLongStateOf(amount) }
        val isIncreasing = amount >= previousAmount
        LaunchedEffect(amount) { previousAmount = amount }
        Row(modifier = modifier.clipToBounds(), verticalAlignment = Alignment.CenterVertically) {
            Text(signPrefix, style = tabularStyle, color = color, maxLines = 1, softWrap = false)
            formattedNumber.forEachIndexed { idx, char ->
                if (!char.isDigit()) {
                    Text(char.toString(), style = tabularStyle, color = color, maxLines = 1, softWrap = false)
                } else {
                    AnimatedContent(
                        targetState = char,
                        transitionSpec = {
                            val dir = if (isIncreasing) 1 else -1
                            (slideInVertically(tween(180)) { dir * it / 2 } + fadeIn(tween(140))) togetherWith
                                (slideOutVertically(tween(180)) { -dir * it / 2 } + fadeOut(tween(120)))
                        },
                        label = "odometer_digit_$idx"
                    ) { digit ->
                        Text(digit.toString(), style = tabularStyle, color = color, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

object QrBitmapCache {
    private val cache = object : LruCache<String, Bitmap>(4) {}
    fun getOrCreate(payload: String, sizePx: Int): Bitmap? {
        val key = "$sizePx:$payload"
        cache.get(key)?.let { if (!it.isRecycled) return it }
        return runCatching {
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, mapOf(EncodeHintType.MARGIN to 1, EncodeHintType.CHARACTER_SET to "UTF-8"))
            val w = matrix.width; val h = matrix.height; val pixels = IntArray(w * h)
            for (y in 0 until h) for (x in 0 until w) pixels[y * w + x] = if (matrix[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
            Bitmap.createBitmap(pixels, w, h, Bitmap.Config.RGB_565).also { cache.put(key, it) }
        }.getOrNull()
    }
}

@Composable
fun QrisDisplay(payload: String, modifier: Modifier = Modifier, size: Dp = 228.dp, merchantLabel: String = "") {
    val bitmapState = remember(payload) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(payload) { bitmapState.value = withContext(Dispatchers.Default) { if (payload.isBlank()) null else QrBitmapCache.getOrCreate(payload, 640) } }
    Column(
        modifier = modifier.clip(RoundedCornerShape(20.dp)).background(BrandColors.QrisWhite).padding(18.dp).testTag("qris_display"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (merchantLabel.isNotBlank()) {
            Text(merchantLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = BrandColors.QrisBlack, textAlign = TextAlign.Center, maxLines = 2)
            Spacer(Modifier.height(10.dp))
        }
        val bmp = bitmapState.value
        if (bmp != null) {
            Image(bmp.asImageBitmap(), "Kode QRIS Pembayaran", Modifier.size(size).background(BrandColors.QrisWhite))
        } else {
            Box(Modifier.size(size).background(BrandColors.QrisWhite), contentAlignment = Alignment.Center) {
                Text(if (payload.isBlank()) "QRIS belum diatur" else "Membuat QR...", color = BrandColors.QrisBlack, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Scan dengan e-wallet atau mobile banking", style = MaterialTheme.typography.labelSmall, color = BrandColors.QrisBlack, textAlign = TextAlign.Center)
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector, message: String, ctaLabel: String? = null, onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier, ctaTestTag: String = "empty_state_cta"
) {
    val tokens = LocalLiquidGlassTokens.current
    Column(
        modifier = modifier.fillMaxWidth().liquidGlassSurface(24.dp).padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(tokens.accentPrimary.copy(alpha = if (tokens.isDark) 0.20f else 0.12f)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = tokens.accentPrimary, modifier = Modifier.size(28.dp)) }
        Text(message, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary, textAlign = TextAlign.Center)
        if (ctaLabel != null && onCtaClick != null) {
            Button(
                onClick = onCtaClick, shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandColors.CrimsonMain, contentColor = BrandColors.OnCrimson),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag(ctaTestTag)
            ) { Text(ctaLabel, style = MaterialTheme.typography.labelLarge) }
        }
    }
}

@Composable
fun CrimsonPillButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    icon: ImageVector? = null, testTag: String? = null
) {
    Button(
        onClick = onClick, enabled = enabled, shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent, disabledContainerColor = Color.Gray.copy(alpha = 0.28f),
            contentColor = BrandColors.OnCrimson, disabledContentColor = Color.White.copy(alpha = 0.55f)
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = (if (testTag != null) modifier.testTag(testTag) else modifier).heightIn(min = 48.dp)
    ) {
        Box(
            Modifier.let { if (enabled) it.background(BrandColors.CrimsonBrush, RoundedCornerShape(999.dp)) else it }.padding(horizontal = 22.dp, vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (icon != null) Icon(icon, null, Modifier.size(18.dp))
                Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}
