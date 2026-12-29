package com.aistudio.nescoffee.kasirpos.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aistudio.nescoffee.kasirpos.BuildConfig
import com.aistudio.nescoffee.kasirpos.data.backup.AppChangelog
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.data.settings.BackgroundGradientTemplate
import com.aistudio.nescoffee.kasirpos.data.settings.ContrastMode
import com.aistudio.nescoffee.kasirpos.data.settings.CustomGradientTemplate
import com.aistudio.nescoffee.kasirpos.data.settings.CustomGradientTemplateStore
import com.aistudio.nescoffee.kasirpos.data.settings.EffectLevel
import com.aistudio.nescoffee.kasirpos.data.settings.KasirLayoutMode
import com.aistudio.nescoffee.kasirpos.data.settings.MotionLevel
import com.aistudio.nescoffee.kasirpos.data.settings.QrisVoiceEngineMode
import com.aistudio.nescoffee.kasirpos.data.settings.ThemeMode
import com.aistudio.nescoffee.kasirpos.domain.QrisPayloadProcessor
import com.aistudio.nescoffee.kasirpos.ui.components.AppDialog
import com.aistudio.nescoffee.kasirpos.ui.components.AppMoneyText
import com.aistudio.nescoffee.kasirpos.ui.components.CrimsonPillButton
import com.aistudio.nescoffee.kasirpos.ui.components.CustomGradientTemplateDialog
import com.aistudio.nescoffee.kasirpos.ui.components.QrisDisplay
import com.aistudio.nescoffee.kasirpos.ui.components.SlidingPillRow
import com.aistudio.nescoffee.kasirpos.ui.motion.DisplayRefreshRateController
import com.aistudio.nescoffee.kasirpos.ui.navigation.SettingsSubRoute
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.CustomBackgroundLayer
import com.aistudio.nescoffee.kasirpos.ui.theme.GlassSurfaceRole
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.colorToHex
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassBackdrop
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassRimLight
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.ui.theme.parseHexColor
import com.aistudio.nescoffee.kasirpos.util.CustomBackgroundStorage
import com.aistudio.nescoffee.kasirpos.util.Formatters
import com.aistudio.nescoffee.kasirpos.util.ImageDecodeHelper
import com.aistudio.nescoffee.kasirpos.util.ImageDecodeResult
import com.aistudio.nescoffee.kasirpos.work.ReminderScheduler
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class SettingsHubItem(
    val sub: SettingsSubRoute,
    val subtitle: String,
    val icon: ImageVector,
    val badge: Boolean = false
)

private val QUICK_DUAL_PRESETS = listOf(
    Triple("Crimson × Ocean", "#C4161C", "#0284C7"),
    Triple("Espresso × Amber", "#854D0E", "#D97706"),
    Triple("Matcha × Teal", "#15803D", "#0D9488"),
    Triple("Violet × Rose", "#7C3AED", "#E11D48"),
    Triple("Midnight × Cyan", "#1E3A8A", "#06B6D4")
)

private val QUICK_SWATCHES = listOf(
    "#C4161C", "#E11D48", "#D97706", "#854D0E", "#15803D",
    "#0D9488", "#0284C7", "#1E3A8A", "#7C3AED", "#9333EA"
)

@Composable
fun PengaturanHubScreen(
    settings: AppSettings,
    onOpenSub: (SettingsSubRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val items = remember(
        settings.lastIntegrityIssueCount,
        settings.qrisListenerEnabled,
        settings.qrisVoiceEngineMode,
        settings.storeName,
        settings.themeMode,
        settings.qrisStaticPayload
    ) {
        val voiceSubtitle = if (settings.qrisVoiceEngineMode == QrisVoiceEngineMode.ANDROID_TTS) {
            "Chime + TTS Lokal HP (opsional)"
        } else {
            "Chime & sound pack lokal offline"
        }
        listOf(
            SettingsHubItem(SettingsSubRoute.TOKO, settings.storeName.ifBlank { "Atur nama kedai & struk" }, Icons.Rounded.Storefront),
            SettingsHubItem(SettingsSubRoute.TAMPILAN, "Liquid Glass Doff • ${settings.themeMode.label}", Icons.Rounded.Palette),
            SettingsHubItem(SettingsSubRoute.PEMBAYARAN_QRIS, if (settings.qrisStaticPayload.isBlank()) "Belum diatur" else "QRIS statis tersimpan", Icons.Rounded.QrCode2),
            SettingsHubItem(SettingsSubRoute.SUARA_QRIS, voiceSubtitle, Icons.Rounded.GraphicEq),
            SettingsHubItem(SettingsSubRoute.BACKUP, "ZIP lokal, snapshot & Cloud Backup", Icons.Rounded.Backup),
            SettingsHubItem(SettingsSubRoute.PENGINGAT, "Tutup kasir, stok menipis & backup", Icons.Rounded.NotificationsActive),
            SettingsHubItem(SettingsSubRoute.FITUR, "Tata letak kasir, stok & catatan cepat", Icons.Rounded.Tune),
            SettingsHubItem(SettingsSubRoute.DATA, if (settings.lastIntegrityIssueCount > 0) "${settings.lastIntegrityIssueCount} isu terdeteksi" else "Pemeriksaan integritas data", Icons.Rounded.Security, badge = settings.lastIntegrityIssueCount > 0),
            SettingsHubItem(SettingsSubRoute.TENTANG, "Versi ${BuildConfig.VERSION_NAME} • Catatan rilis", Icons.Rounded.Info)
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items, key = { it.sub.name }, contentType = { "settings_hub" }) { item ->
            Surface(
                onClick = { onOpenSub(item.sub) },
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 20.dp, isActive = item.badge)
                    .testTag("settings_item_${item.sub.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(item.icon, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(24.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.sub.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                        Text(item.subtitle, style = MaterialTheme.typography.labelSmall, color = if (item.badge) BrandColors.WarningSoft else tokens.textSecondary)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.textSecondary)
                }
            }
        }
    }
}

@Composable
fun TokoSettingsScreen(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember(settings.storeName) { mutableStateOf(settings.storeName) }
    var address by remember(settings.storeAddress) { mutableStateOf(settings.storeAddress) }
    var phone by remember(settings.storePhone) { mutableStateOf(settings.storePhone) }
    var footer by remember(settings.receiptFooter) { mutableStateOf(settings.receiptFooter) }
    var openingCash by remember(settings.defaultOpeningCash) { mutableStateOf(settings.defaultOpeningCash.toString()) }
    var notice by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Kedai") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Alamat (Opsional)") }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telepon / WA Kedai") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = openingCash, onValueChange = { openingCash = it.filter(Char::isDigit) }, label = { Text("Modal Awal Default (Rp)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = footer, onValueChange = { footer = it }, label = { Text("Catatan Bawah Struk") }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
        CrimsonPillButton(
            text = "Simpan Profil Toko",
            onClick = {
                onUpdate {
                    it.copy(
                        storeName = name.trim().ifBlank { "Nescaffee Kasir" },
                        storeAddress = address.trim(),
                        storePhone = phone.trim(),
                        receiptFooter = footer.trim(),
                        defaultOpeningCash = Formatters.parseRupiahInput(openingCash)
                    )
                }
                notice = "Profil toko berhasil disimpan."
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (notice.isNotBlank()) Text(notice, style = MaterialTheme.typography.bodySmall, color = BrandColors.SuccessSoft)
    }
}

@Composable
fun TampilanSettingsScreen(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var bgNotice by remember { mutableStateOf("") }
    var bgNoticeIsError by remember { mutableStateOf(false) }
    var blurSlider by remember(settings.glassBlurIntensity) { mutableFloatStateOf(settings.glassBlurIntensity) }
    var cardBlurSlider by remember(settings.cardGlassBlurIntensity) { mutableFloatStateOf(settings.cardGlassBlurIntensity) }
    var sidebarBlurSlider by remember(settings.sidebarGlassBlurIntensity) { mutableFloatStateOf(settings.sidebarGlassBlurIntensity) }
    var sidebarCardBlurSlider by remember(settings.sidebarCardBlurIntensity) { mutableFloatStateOf(settings.sidebarCardBlurIntensity) }
    var gradSlider by remember(settings.gradientIntensity) { mutableFloatStateOf(settings.gradientIntensity) }
    var blendSlider by remember(settings.gradientBlendIntensity) { mutableFloatStateOf(settings.gradientBlendIntensity) }
    var scrimSlider by remember(settings.customBgScrim) { mutableFloatStateOf(settings.customBgScrim) }
    var bgBlurSlider by remember(settings.customBgBlur) { mutableFloatStateOf(settings.customBgBlur) }
    var bgOpacitySlider by remember(settings.customBgOpacity) { mutableFloatStateOf(settings.customBgOpacity) }

    var startHourText by remember(settings.darkScheduleStartHour) { mutableStateOf(settings.darkScheduleStartHour.toString()) }
    var endHourText by remember(settings.darkScheduleEndHour) { mutableStateOf(settings.darkScheduleEndHour.toString()) }
    var leftHexText by remember(settings.gradientColorLeftHex) { mutableStateOf(settings.gradientColorLeftHex) }
    var rightHexText by remember(settings.gradientColorRightHex) { mutableStateOf(settings.gradientColorRightHex) }
    var pickingColorSide by remember { mutableStateOf<String?>(null) }
    val customTemplates = remember(settings.customGradientTemplatesJson) {
        CustomGradientTemplateStore.fromJson(settings.customGradientTemplatesJson)
    }
    var showTemplateDialog by remember { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<CustomGradientTemplate?>(null) }
    var deletingTemplate by remember { mutableStateOf<CustomGradientTemplate?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = runCatching {
                    CustomBackgroundStorage.saveFromUri(context, uri, settings.customBgBlur)
                }
                res.onSuccess { saved ->
                    onUpdate { it.copy(customBgPath = saved.originalPath, customBgBlurredPath = saved.blurredPath) }
                    bgNoticeIsError = false
                    bgNotice = "Latar foto lokal disimpan (RGB_565)."
                }.onFailure { err ->
                    bgNoticeIsError = true
                    bgNotice = "Gagal memproses foto: ${err.message}"
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Pratinjau Liquid Glass Doff: blur hanya pada backdrop child agar teks 100% tajam
        val previewShape = remember { RoundedCornerShape(24.dp) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(previewShape)
                .liquidGlassRimLight(
                    cornerRadius = 24.dp,
                    isDark = tokens.isDark,
                    enabled = tokens.rimLightEnabled,
                    strokeWidthDp = tokens.rimWidthDp
                )
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .liquidGlassBackdrop(
                        cornerRadius = 24.dp,
                        elevated = true,
                        clipShape = previewShape,
                        role = GlassSurfaceRole.CARD
                    )
            )
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pratinjau Liquid Glass Doff", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                    Box(
                        modifier = Modifier
                            .liquidGlassSurface(cornerRadius = 999.dp, role = GlassSurfaceRole.PILL)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "Pill ${(blurSlider * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.textPrimary
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(settings.storeName.ifBlank { "Nescaffee Kasir" }, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                    AppMoneyText(amount = 28_000L, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.accentPrimary)
                }
                Text(
                    "Pill: ${(blurSlider * 100).toInt()}% (${tokens.discreteBlurDp}dp) • Kartu: ${(cardBlurSlider * 100).toInt()}% (${tokens.cardDiscreteBlurDp}dp) • Sidebar BG: ${(sidebarBlurSlider * 100).toInt()}% (${String.format(Locale.US, "%.1f", tokens.sidebarMaxBlurDp)}dp) • Kartu SB: ${(sidebarCardBlurSlider * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
            }
        }

        SectionLabel("Mode Tema")
        SlidingPillRow(
            items = ThemeMode.entries,
            selectedItem = settings.themeMode,
            labelProvider = { it.label },
            onSelect = { m -> onUpdate { it.copy(themeMode = m) } },
            scrollable = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (settings.themeMode == ThemeMode.JADWAL) {
            Row(
                modifier = Modifier.fillMaxWidth().liquidGlassSurface(cornerRadius = 18.dp).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = startHourText,
                    onValueChange = { startHourText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Mulai Gelap (0-23)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endHourText,
                    onValueChange = { endHourText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Selesai (0-23)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val s = (startHourText.toIntOrNull() ?: 18).coerceIn(0, 23)
                        val e = (endHourText.toIntOrNull() ?: 6).coerceIn(0, 23)
                        startHourText = s.toString()
                        endHourText = e.toString()
                        onUpdate { it.copy(darkScheduleStartHour = s, darkScheduleEndHour = e) }
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Atur") }
            }
        }

        SectionLabel("12 Gradasi Latar Atas")
        SlidingPillRow(
            items = BackgroundGradientTemplate.entries,
            selectedItem = settings.gradientTemplate,
            labelProvider = { it.label },
            onSelect = { t -> onUpdate { it.copy(gradientTemplate = t, gradientDualEnabled = false, activeCustomGradientId = "") } },
            scrollable = true,
            modifier = Modifier.fillMaxWidth()
        )

        SectionLabel("Template Gradasi Kustom (${customTemplates.size})")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    editingTemplate = null
                    showTemplateDialog = true
                },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_add_custom_gradient")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Template Gradasi Baru")
            }
        }
        if (customTemplates.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(customTemplates, key = { it.id }) { tpl ->
                    val isActive = settings.activeCustomGradientId == tpl.id
                    val cLeft = parseHexColor(tpl.colorLeftHex, BrandColors.CrimsonMain)
                    val cRight = if (tpl.isDualColor) parseHexColor(tpl.colorRightHex, Color(0xFF0284C7)) else cLeft
                    Surface(
                        onClick = {
                            leftHexText = tpl.colorLeftHex
                            rightHexText = tpl.colorRightHex
                            gradSlider = tpl.intensity
                            blendSlider = tpl.blendIntensity
                            onUpdate {
                                it.copy(
                                    activeCustomGradientId = tpl.id,
                                    gradientDualEnabled = tpl.isDualColor,
                                    gradientColorLeftHex = tpl.colorLeftHex,
                                    gradientColorRightHex = tpl.colorRightHex,
                                    gradientBlendIntensity = tpl.blendIntensity,
                                    gradientIntensity = tpl.intensity
                                )
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        modifier = Modifier.heightIn(min = 48.dp).liquidGlassSurface(cornerRadius = 16.dp, isActive = isActive)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(cLeft, cRight)))
                                    .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                            )
                            Text(
                                text = tpl.name,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium),
                                color = tokens.textPrimary
                            )
                            IconButton(onClick = {
                                editingTemplate = tpl
                                showTemplateDialog = true
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit template ${tpl.name}", tint = tokens.textSecondary, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { deletingTemplate = tpl }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus template ${tpl.name}", tint = BrandColors.Danger, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        SwitchSettingRow(
            title = "Gradasi 2 Warna Kustom",
            subtitle = "Padukan warna kiri atas & kanan atas secara halus",
            checked = settings.gradientDualEnabled
        ) { on ->
            onUpdate { it.copy(gradientDualEnabled = on, activeCustomGradientId = "") }
        }

        if (settings.gradientDualEnabled) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QUICK_DUAL_PRESETS, key = { it.first }) { (label, leftHex, rightHex) ->
                    Surface(
                        onClick = {
                            leftHexText = leftHex
                            rightHexText = rightHex
                            onUpdate {
                                it.copy(
                                    gradientDualEnabled = true,
                                    gradientColorLeftHex = leftHex,
                                    gradientColorRightHex = rightHex
                                )
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Transparent,
                        modifier = Modifier.heightIn(min = 48.dp).liquidGlassSurface(cornerRadius = 999.dp, role = GlassSurfaceRole.PILL)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(parseHexColor(leftHex), parseHexColor(rightHex))
                                        )
                                    )
                            )
                            Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.textPrimary)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = leftHexText,
                        onValueChange = { raw ->
                            val v = raw.take(7)
                            leftHexText = v
                            if (v.length == 7 && v.startsWith("#")) {
                                onUpdate { it.copy(gradientColorLeftHex = v.uppercase(), activeCustomGradientId = "") }
                            }
                        },
                        label = { Text("Warna Kiri") },
                        singleLine = true,
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(leftHexText, BrandColors.CrimsonMain))
                                    .border(1.dp, tokens.dividerColor, CircleShape)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { pickingColorSide = "LEFT" },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pilih Kiri", style = MaterialTheme.typography.labelMedium)
                    }
                }
                IconButton(
                    onClick = {
                        val oldLeft = leftHexText
                        val oldRight = rightHexText
                        leftHexText = oldRight
                        rightHexText = oldLeft
                        onUpdate {
                            it.copy(
                                gradientColorLeftHex = oldRight,
                                gradientColorRightHex = oldLeft,
                                activeCustomGradientId = ""
                            )
                        }
                    },
                    modifier = Modifier.padding(top = 8.dp).testTag("btn_swap_gradient_colors")
                ) {
                    Icon(
                        Icons.Rounded.SwapHoriz,
                        contentDescription = "Tukar warna kiri dan kanan",
                        tint = tokens.accentPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = rightHexText,
                        onValueChange = { raw ->
                            val v = raw.take(7)
                            rightHexText = v
                            if (v.length == 7 && v.startsWith("#")) {
                                onUpdate { it.copy(gradientColorRightHex = v.uppercase(), activeCustomGradientId = "") }
                            }
                        },
                        label = { Text("Warna Kanan") },
                        singleLine = true,
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(rightHexText, Color(0xFF0284C7)))
                                    .border(1.dp, tokens.dividerColor, CircleShape)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { pickingColorSide = "RIGHT" },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pilih Kanan", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            SliderSettingRow("Blending 2 Warna", blendSlider, onValueChange = { blendSlider = it }) {
                onUpdate { it.copy(gradientBlendIntensity = blendSlider, activeCustomGradientId = "") }
            }
        }

        SliderSettingRow("Intensitas Gradasi", gradSlider, onValueChange = { gradSlider = it }) {
            onUpdate { it.copy(gradientIntensity = gradSlider) }
        }
        SectionLabel("4 Kontrol Blur Independen")
        SliderSettingRow(
            label = "Blur Pill",
            value = blurSlider,
            valueText = "${(blurSlider * 100).toInt()}% • ${tokens.discreteBlurDp} dp",
            onValueChange = { blurSlider = it }
        ) {
            onUpdate { it.copy(glassBlurIntensity = blurSlider) }
        }
        SliderSettingRow(
            label = "Blur Kartu Utama",
            value = cardBlurSlider,
            valueText = "${(cardBlurSlider * 100).toInt()}% • ${tokens.cardDiscreteBlurDp} dp",
            onValueChange = { cardBlurSlider = it }
        ) {
            onUpdate { it.copy(cardGlassBlurIntensity = cardBlurSlider) }
        }
        SliderSettingRow(
            label = "Blur Backdrop Sidebar",
            value = sidebarBlurSlider,
            valueText = "${(sidebarBlurSlider * 100).toInt()}% • ${String.format(Locale.US, "%.1f", tokens.sidebarMaxBlurDp)} dp",
            onValueChange = { sidebarBlurSlider = it }
        ) {
            onUpdate { it.copy(sidebarGlassBlurIntensity = sidebarBlurSlider) }
        }
        SliderSettingRow(
            label = "Blur Kartu Sidebar",
            value = sidebarCardBlurSlider,
            valueText = "${(sidebarCardBlurSlider * 100).toInt()}%",
            onValueChange = { sidebarCardBlurSlider = it }
        ) {
            onUpdate { it.copy(sidebarCardBlurIntensity = sidebarCardBlurSlider) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            OutlinedButton(
                onClick = {
                    blurSlider = 0.65f
                    cardBlurSlider = 0.65f
                    sidebarBlurSlider = 0.65f
                    sidebarCardBlurSlider = 0.65f
                    onUpdate {
                        it.copy(
                            glassBlurIntensity = 0.65f,
                            cardGlassBlurIntensity = 0.65f,
                            sidebarGlassBlurIntensity = 0.65f,
                            sidebarCardBlurIntensity = 0.65f
                        )
                    }
                },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_reset_glass_blur")
            ) {
                Text("Reset Kaca & Blur")
            }
        }
        Text(
            text = if (tokens.sidebarRenderEffectAllowed && tokens.sidebarMaxBlurDp > 0f) {
                "Blur backdrop sidebar realtime aktif (maks ${String.format(Locale.US, "%.1f", tokens.sidebarMaxBlurDp)} dp) mengikuti gestur geser. Teks & ikon tetap 100% tajam."
            } else {
                "Blur backdrop sidebar hanya dimatikan pada mode Mati, Kontras Tinggi Hidup, RAM rendah, Android < 12, atau nilai 0%."
            },
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary
        )
        SwitchSettingRow("Rim Light Tipis", "Garis tepi kaca halus via drawWithCache", settings.rimLightEnabled) { on ->
            onUpdate { it.copy(rimLightEnabled = on) }
        }

        SectionLabel("Foto Latar Lokal (Galeri)")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pilih Foto")
            }
            if (settings.customBgPath.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            CustomBackgroundStorage.clear(context)
                            onUpdate { it.copy(customBgPath = "", customBgBlurredPath = "") }
                            bgNoticeIsError = false
                            bgNotice = "Foto latar dihapus."
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Hapus")
                }
            }
        }
        if (settings.customBgPath.isNotBlank()) {
            SliderSettingRow(
                label = "Opasitas Foto Latar",
                value = bgOpacitySlider,
                valueRange = 0f..1f,
                valueText = "${(bgOpacitySlider * 100).toInt()}%",
                onValueChange = { bgOpacitySlider = it }
            ) {
                onUpdate { it.copy(customBgOpacity = bgOpacitySlider.coerceIn(0f, 1f)) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(
                    onClick = {
                        bgOpacitySlider = 1f
                        onUpdate { it.copy(customBgOpacity = 1f) }
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Reset Opasitas (100%)") }
            }
            SliderSettingRow("Gelap Scrim Foto", scrimSlider, valueRange = 0f..0.85f, onValueChange = { scrimSlider = it }) {
                onUpdate { it.copy(customBgScrim = scrimSlider) }
            }
            val blurDpPreview = CustomBackgroundStorage.computeBackgroundBlurRadiusDp(bgBlurSlider)
            val blurPxPreview = with(density) { blurDpPreview.dp.toPx() }
            val blurKeyPreview = CustomBackgroundStorage.computeBackgroundBlurQuantizedKey(blurPxPreview)
            val stackRadiusPreview = CustomBackgroundStorage.computeStackBlurRadius(bgBlurSlider)
            val isGpuBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            val bgPreviewShape = remember { RoundedCornerShape(18.dp) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(bgPreviewShape)
                    .border(1.dp, tokens.dividerColor, bgPreviewShape)
                    .background(tokens.baseBackground)
            ) {
                CustomBackgroundLayer(
                    originalPath = settings.customBgPath,
                    blurredPath = settings.customBgBlurredPath,
                    blurNormalized = bgBlurSlider,
                    opacity = bgOpacitySlider,
                    scrim = scrimSlider,
                    isDark = tokens.isDark,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .liquidGlassSurface(cornerRadius = 999.dp, role = GlassSurfaceRole.PILL)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Pratinjau Latar Langsung",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.textPrimary
                    )
                }
            }

            val blurValueText = if (bgBlurSlider <= 0.0001f) {
                "0% (Tajam)"
            } else {
                "${(bgBlurSlider * 100).toInt()}% • ${String.format(Locale.US, "%.1f dp", blurDpPreview)}"
            }
            SliderSettingRow(
                label = "Blur Foto Latar",
                value = bgBlurSlider,
                valueText = blurValueText,
                onValueChange = { v ->
                    bgBlurSlider = v
                    if (isGpuBlur) {
                        onUpdate { it.copy(customBgBlur = v) }
                    }
                }
            ) {
                if (isGpuBlur) {
                    onUpdate { it.copy(customBgBlur = bgBlurSlider) }
                } else {
                    scope.launch {
                        val path = CustomBackgroundStorage.regenerateBlurCache(context, settings.customBgPath, bgBlurSlider)
                        onUpdate { it.copy(customBgBlur = bgBlurSlider, customBgBlurredPath = path) }
                    }
                }
            }
            val bgDiagnosticText = if (isGpuBlur) {
                if (blurKeyPreview <= 0) {
                    "GPU • Tanpa blur • custom_bg.jpg"
                } else {
                    "GPU • ${String.format(Locale.US, "%.1f", blurDpPreview)} dp (${String.format(Locale.US, "%.1f", blurKeyPreview / 2f)} px) • custom_bg.jpg"
                }
            } else {
                val fileName = File(settings.customBgBlurredPath).name.ifBlank { "custom_bg.jpg" }
                "CPU pre-blur • r=$stackRadiusPreview • $fileName"
            }
            Text(
                text = bgDiagnosticText,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
        }
        if (bgNotice.isNotBlank()) {
            Text(
                bgNotice,
                style = MaterialTheme.typography.bodySmall,
                color = if (bgNoticeIsError) BrandColors.Danger else BrandColors.SuccessSoft
            )
        }

        SectionLabel("Kontras & Performa Gerak")
        SlidingPillRow(
            items = ContrastMode.entries,
            selectedItem = settings.contrastMode,
            labelProvider = { it.label },
            onSelect = { c -> onUpdate { it.copy(contrastMode = c) } },
            scrollable = true,
            modifier = Modifier.fillMaxWidth()
        )
        SlidingPillRow(
            items = MotionLevel.entries,
            selectedItem = settings.motionLevel,
            labelProvider = { it.label },
            onSelect = { ml -> onUpdate { it.copy(motionLevel = ml) } },
            scrollable = true,
            modifier = Modifier.fillMaxWidth()
        )
        val refreshStatus = remember(settings.motionLevel, context) {
            DisplayRefreshRateController.inspectStatus(context, settings.motionLevel)
        }
        Text(
            text = refreshStatus.statusText,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary
        )
        SlidingPillRow(
            items = EffectLevel.entries,
            selectedItem = settings.effectLevel,
            labelProvider = { it.label },
            onSelect = { el -> onUpdate { it.copy(effectLevel = el) } },
            modifier = Modifier.fillMaxWidth()
        )
        SwitchSettingRow("Getar Haptik", "Umpan balik sentuhan halus di tombol & tab", settings.hapticsEnabled) { on ->
            onUpdate { it.copy(hapticsEnabled = on) }
        }
        Spacer(Modifier.height(12.dp))
    }

    pickingColorSide?.let { side ->
        val currentHex = if (side == "LEFT") leftHexText else rightHexText
        RgbColorPickerDialog(
            title = if (side == "LEFT") "Pilih Warna Kiri Atas" else "Pilih Warna Kanan Atas",
            initialColor = parseHexColor(currentHex, if (side == "LEFT") BrandColors.CrimsonMain else Color(0xFF0284C7)),
            onDismiss = { pickingColorSide = null },
            onConfirm = { chosen ->
                val hex = colorToHex(chosen)
                if (side == "LEFT") {
                    leftHexText = hex
                    onUpdate { it.copy(gradientColorLeftHex = hex) }
                } else {
                    rightHexText = hex
                    onUpdate { it.copy(gradientColorRightHex = hex) }
                }
                pickingColorSide = null
            }
        )
    }

    if (showTemplateDialog) {
        CustomGradientTemplateDialog(
            existingTemplates = customTemplates,
            editing = editingTemplate,
            defaultLeftHex = leftHexText,
            defaultRightHex = rightHexText,
            defaultDual = settings.gradientDualEnabled,
            defaultBlend = blendSlider,
            defaultIntensity = gradSlider,
            onDismiss = {
                showTemplateDialog = false
                editingTemplate = null
            },
            onSave = { saved ->
                val updated = if (customTemplates.any { it.id == saved.id }) {
                    customTemplates.map { if (it.id == saved.id) saved else it }
                } else {
                    customTemplates + saved
                }
                leftHexText = saved.colorLeftHex
                rightHexText = saved.colorRightHex
                blendSlider = saved.blendIntensity
                gradSlider = saved.intensity
                onUpdate {
                    it.copy(
                        customGradientTemplatesJson = CustomGradientTemplateStore.toJson(updated),
                        activeCustomGradientId = saved.id,
                        gradientDualEnabled = saved.isDualColor,
                        gradientColorLeftHex = saved.colorLeftHex,
                        gradientColorRightHex = saved.colorRightHex,
                        gradientBlendIntensity = saved.blendIntensity,
                        gradientIntensity = saved.intensity
                    )
                }
                showTemplateDialog = false
                editingTemplate = null
                bgNoticeIsError = false
                bgNotice = "Template gradasi \"${saved.name}\" disimpan & diaktifkan."
            }
        )
    }

    deletingTemplate?.let { target ->
        AppDialog(
            visible = true,
            onDismiss = { deletingTemplate = null },
            title = "Hapus Template Gradasi?"
        ) {
            Text(
                text = "Template \"${target.name}\" akan dihapus permanen.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { deletingTemplate = null },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text("Batal") }
                CrimsonPillButton(
                    text = "Hapus",
                    onClick = {
                        val updated = customTemplates.filterNot { it.id == target.id }
                        onUpdate {
                            it.copy(
                                customGradientTemplatesJson = CustomGradientTemplateStore.toJson(updated),
                                activeCustomGradientId = if (it.activeCustomGradientId == target.id) "" else it.activeCustomGradientId
                            )
                        }
                        deletingTemplate = null
                        bgNoticeIsError = false
                        bgNotice = "Template \"${target.name}\" dihapus."
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RgbColorPickerDialog(
    title: String,
    initialColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    var r by remember { mutableFloatStateOf(initialColor.red) }
    var g by remember { mutableFloatStateOf(initialColor.green) }
    var b by remember { mutableFloatStateOf(initialColor.blue) }
    val preview = Color(r, g, b)

    AppDialog(visible = true, onDismiss = onDismiss, title = title) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(preview)
                        .border(1.dp, tokens.dividerColor, RoundedCornerShape(14.dp))
                )
                Text(colorToHex(preview), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QUICK_SWATCHES, key = { it }) { hex ->
                    val sw = parseHexColor(hex)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(sw)
                            .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                            .clickable {
                                r = sw.red; g = sw.green; b = sw.blue
                            }
                    )
                }
            }
            Text("Merah (${(r * 255).toInt()})", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            Slider(value = r, onValueChange = { r = it })
            Text("Hijau (${(g * 255).toInt()})", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            Slider(value = g, onValueChange = { g = it })
            Text("Biru (${(b * 255).toInt()})", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            Slider(value = b, onValueChange = { b = it })
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Batal")
                }
                CrimsonPillButton(text = "Pakai", onClick = { onConfirm(preview) }, modifier = Modifier.weight(1f))
            }
        }
    }
}

private fun addWhiteQuietZone(source: Bitmap, padPx: Int = 40): Bitmap {
    val safePad = padPx.coerceIn(16, 80)
    val padded = Bitmap.createBitmap(
        source.width + safePad * 2,
        source.height + safePad * 2,
        Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(padded)
    canvas.drawColor(AndroidColor.WHITE)
    canvas.drawBitmap(source, safePad.toFloat(), safePad.toFloat(), null)
    return padded
}

private fun tryDecodeQrBitmap(bitmap: Bitmap): String? {
    val w = bitmap.width
    val h = bitmap.height
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    val source = RGBLuminanceSource(w, h, pixels)
    val hints = mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        DecodeHintType.CHARACTER_SET to "UTF-8"
    )
    val reader = MultiFormatReader().apply { setHints(hints) }
    val candidates = listOf(
        BinaryBitmap(HybridBinarizer(source)),
        BinaryBitmap(GlobalHistogramBinarizer(source)),
        BinaryBitmap(HybridBinarizer(source.invert()))
    )
    for (candidate in candidates) {
        val res = runCatching { reader.decodeWithState(candidate) }.getOrNull()
        reader.reset()
        if (res != null && res.text.isNotBlank()) {
            return res.text.trim()
        }
    }
    return null
}

private suspend fun decodeQrisFromImageUri(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.Default) {
    runCatching {
        val decodedResult = ImageDecodeHelper.decodeFromUri(context, uri, maxDimension = 1600)
        val baseBitmap = when (decodedResult) {
            is ImageDecodeResult.Success -> decodedResult.bitmap
            is ImageDecodeResult.Failure -> error(decodedResult.userMessage)
        }
        try {
            val targetSizes = listOf(1600, 1000, 640)
            for (maxSide in targetSizes) {
                val longest = maxOf(baseBitmap.width, baseBitmap.height).coerceAtLeast(1)
                val scaled = if (longest > maxSide) {
                    val ratio = maxSide.toFloat() / longest.toFloat()
                    val tw = (baseBitmap.width * ratio).toInt().coerceAtLeast(1)
                    val th = (baseBitmap.height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(baseBitmap, tw, th, true)
                } else {
                    baseBitmap
                }
                val padded = addWhiteQuietZone(scaled, 40)
                try {
                    val found = tryDecodeQrBitmap(padded)
                    if (!found.isNullOrBlank()) return@runCatching found
                } finally {
                    if (!padded.isRecycled) padded.recycle()
                    if (scaled !== baseBitmap && !scaled.isRecycled) scaled.recycle()
                }
            }
            error("Kode QR tidak terdeteksi di gambar. Pastikan gambar QRIS tajam, terang, dan tidak terpotong.")
        } finally {
            if (!baseBitmap.isRecycled) baseBitmap.recycle()
        }
    }
}

@Composable
fun PembayaranQrisSettingsScreen(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var payload by remember(settings.qrisStaticPayload) { mutableStateOf(settings.qrisStaticPayload) }
    var merchant by remember(settings.qrisMerchantLabel) { mutableStateOf(settings.qrisMerchantLabel) }
    var notice by remember { mutableStateOf("") }
    var noticeIsError by remember { mutableStateOf(false) }

    val isValid = remember(payload) { payload.isNotBlank() && QrisPayloadProcessor.isValidQris(payload) }

    fun handleQrUri(uri: Uri) {
        scope.launch {
            val decoded = decodeQrisFromImageUri(context, uri)
            decoded.onSuccess { text ->
                payload = text
                val extractedMerchant = QrisPayloadProcessor.extractMerchantName(text)
                if (!extractedMerchant.isNullOrBlank()) {
                    merchant = extractedMerchant
                }
                if (QrisPayloadProcessor.isValidQris(text)) {
                    noticeIsError = false
                    notice = if (!extractedMerchant.isNullOrBlank()) {
                        "QRIS berhasil dipindai ($extractedMerchant). Tekan Simpan QRIS."
                    } else {
                        "QRIS valid berhasil dipindai. Tekan Simpan QRIS."
                    }
                } else {
                    noticeIsError = true
                    notice = "QR terbaca, namun bukan format QRIS standar (CRC16 tidak cocok)."
                }
            }.onFailure { err ->
                noticeIsError = true
                notice = err.message ?: "Gagal memindai gambar QRIS."
            }
        }
    }

    val scanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) handleQrUri(uri)
    }
    val documentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) handleQrUri(uri)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = { scanLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_scan_qris_image")
        ) {
            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Pindai dari Gambar QRIS")
        }
        OutlinedButton(
            onClick = { documentLauncher.launch(arrayOf("image/*")) },
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_scan_qris_document")
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Pilih lewat File (Alternatif)")
        }

        OutlinedTextField(
            value = merchant,
            onValueChange = { merchant = it },
            label = { Text("Nama Merchant di QRIS") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = payload,
            onValueChange = { payload = it.trim() },
            label = { Text("String Payload QRIS Statis (000201...)") },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = when {
                payload.isBlank() -> "Belum ada payload QRIS dimasukkan."
                isValid -> "Payload QRIS valid (CRC16 cocok)."
                else -> "Peringatan: Checksum CRC16 QRIS tidak valid. Periksa kembali teks yang ditempel."
            },
            style = MaterialTheme.typography.labelSmall,
            color = when {
                payload.isBlank() -> tokens.textSecondary
                isValid -> BrandColors.SuccessSoft
                else -> BrandColors.WarningSoft
            }
        )
        CrimsonPillButton(
            text = "Simpan QRIS",
            onClick = {
                onUpdate { it.copy(qrisStaticPayload = payload.trim(), qrisMerchantLabel = merchant.trim()) }
                noticeIsError = false
                notice = "Pengaturan QRIS tersimpan."
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (notice.isNotBlank()) {
            Text(
                notice,
                style = MaterialTheme.typography.bodySmall,
                color = if (noticeIsError) BrandColors.Danger else BrandColors.SuccessSoft
            )
        }

        if (payload.isNotBlank()) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                QrisDisplay(
                    payload = payload,
                    size = 200.dp,
                    merchantLabel = merchant.ifBlank { settings.storeName }
                )
            }
        }
    }
}

@Composable
fun PengingatSettingsScreen(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalLiquidGlassTokens.current
    var hasNotifPerm by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPerm = granted
    }
    var hourText by remember(settings.closingReminderHour) { mutableStateOf(settings.closingReminderHour.toString()) }
    var minuteText by remember(settings.closingReminderMinute) { mutableStateOf(settings.closingReminderMinute.toString().padStart(2, '0')) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!hasNotifPerm) {
            CrimsonPillButton(
                text = "Izinkan Notifikasi Pengingat",
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        SwitchSettingRow("Pengingat Tutup Kasir Harian", "Dijadwalkan lewat WorkManager", settings.closingReminderEnabled) { on ->
            val next = settings.copy(closingReminderEnabled = on)
            onUpdate { next }
            ReminderScheduler.sync(context, next)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = hourText,
                onValueChange = { hourText = it.filter(Char::isDigit).take(2) },
                label = { Text("Jam (0-23)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = minuteText,
                onValueChange = { minuteText = it.filter(Char::isDigit).take(2) },
                label = { Text("Menit (0-59)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    val h = (hourText.toIntOrNull() ?: 22).coerceIn(0, 23)
                    val m = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
                    val next = settings.copy(closingReminderHour = h, closingReminderMinute = m)
                    onUpdate { next }
                    ReminderScheduler.sync(context, next)
                },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Atur")
            }
        }
        SwitchSettingRow("Pengingat Stok Menipis", "Cek setiap 12 jam jika ada bahan di bawah batas", settings.lowStockReminderEnabled) { on ->
            val next = settings.copy(lowStockReminderEnabled = on)
            onUpdate { next }
            ReminderScheduler.sync(context, next)
        }
        SwitchSettingRow("Pengingat Backup Mingguan", "Ingatkan jika belum backup > 7 hari", settings.backupReminderEnabled) { on ->
            val next = settings.copy(backupReminderEnabled = on)
            onUpdate { next }
            ReminderScheduler.sync(context, next)
        }
        Text(
            text = "Jadwal tutup kasir aktif: ${settings.closingReminderHour.toString().padStart(2, '0')}:${settings.closingReminderMinute.toString().padStart(2, '0')}",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary
        )
    }
}

@Composable
fun FiturSettingsScreen(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var notesCsv by remember(settings.quickNotesCsv) { mutableStateOf(settings.quickNotesCsv) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionLabel("Tata Letak Menu Kasir")
        SlidingPillRow(
            items = KasirLayoutMode.entries,
            selectedItem = settings.kasirLayoutMode,
            labelProvider = { it.label },
            onSelect = { m -> onUpdate { it.copy(kasirLayoutMode = m) } },
            modifier = Modifier.fillMaxWidth()
        )
        SwitchSettingRow("Potong Stok Otomatis", "Kurangi stok bahan sesuai resep saat checkout", settings.autoDeductStock) { on ->
            onUpdate { it.copy(autoDeductStock = on) }
        }
        SwitchSettingRow("Catatan Cepat Pesanan", "Tampilkan saran catatan seperti Less Sugar", settings.enableQuickNotes) { on ->
            onUpdate { it.copy(enableQuickNotes = on) }
        }
        OutlinedTextField(
            value = notesCsv,
            onValueChange = { notesCsv = it },
            label = { Text("Daftar catatan cepat (pisahkan koma)") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        CrimsonPillButton(
            text = "Simpan Fitur Kasir",
            onClick = { onUpdate { it.copy(quickNotesCsv = notesCsv.trim()) } },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun TentangSettingsScreen(modifier: Modifier = Modifier) {
    val tokens = LocalLiquidGlassTokens.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(cornerRadius = 22.dp, elevated = true)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Nescaffee Kasir", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
            Text("Versi ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.labelLarge, color = tokens.accentPrimary)
            Text("Paket: ${BuildConfig.APPLICATION_ID}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        }
        AppChangelog.ENTRIES.forEach { entry ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("v${entry.versionName} • ${entry.dateLabel}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                HorizontalDivider(color = tokens.dividerColor)
                entry.notes.forEach { note ->
                    Text("• $note", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }
            }
        }
    }
}

@Composable
internal fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = LocalLiquidGlassTokens.current.textPrimary
    )
}

@Composable
internal fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(cornerRadius = 18.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = tokens.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun SliderSettingRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    valueText: String? = null,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(cornerRadius = 18.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
            Text(valueText ?: "${(value * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = tokens.accentPrimary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            onValueChangeFinished = onValueChangeFinished
        )
    }
}
