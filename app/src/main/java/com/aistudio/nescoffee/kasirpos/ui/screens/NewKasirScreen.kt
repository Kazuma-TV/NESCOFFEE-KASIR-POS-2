package com.aistudio.nescoffee.kasirpos.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewComfy
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PaymentMethod
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.data.settings.KasirLayoutMode
import com.aistudio.nescoffee.kasirpos.data.settings.MotionLevel
import com.aistudio.nescoffee.kasirpos.domain.CalcEvalResult
import com.aistudio.nescoffee.kasirpos.domain.EffectiveRecipeCalculator
import com.aistudio.nescoffee.kasirpos.domain.QrisPayloadProcessor
import com.aistudio.nescoffee.kasirpos.domain.QuickCashChipsCalculator
import com.aistudio.nescoffee.kasirpos.domain.ReceiptFormatter
import com.aistudio.nescoffee.kasirpos.domain.SafeArithmeticCalculator
import com.aistudio.nescoffee.kasirpos.ui.components.AppMoneyText
import com.aistudio.nescoffee.kasirpos.ui.components.AppSheet
import com.aistudio.nescoffee.kasirpos.ui.components.BukaKasirDialog
import com.aistudio.nescoffee.kasirpos.ui.components.CrimsonPillButton
import com.aistudio.nescoffee.kasirpos.ui.components.EmptyStateCard
import com.aistudio.nescoffee.kasirpos.ui.components.FieldErrorText
import com.aistudio.nescoffee.kasirpos.ui.components.QrisDisplay
import com.aistudio.nescoffee.kasirpos.ui.components.SlidingPillRow
import com.aistudio.nescoffee.kasirpos.ui.model.PromoFreeEntitlementUi
import com.aistudio.nescoffee.kasirpos.ui.motion.AppMotionEngine
import com.aistudio.nescoffee.kasirpos.ui.motion.rememberAppHaptics
import com.aistudio.nescoffee.kasirpos.ui.motion.rememberEffectiveMotionLevel
import com.aistudio.nescoffee.kasirpos.ui.motion.rimCatchlightSweep
import com.aistudio.nescoffee.kasirpos.ui.motion.sharedContainerBounds
import com.aistudio.nescoffee.kasirpos.ui.motion.tactilePressScale
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.GlassSurfaceRole
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.KasirViewModel
import com.aistudio.nescoffee.kasirpos.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

fun shareTextIntent(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan"))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewKasirScreen(
    viewModel: KasirViewModel,
    settings: AppSettings,
    onChangeLayoutMode: (KasirLayoutMode) -> Unit,
    onOpenMenuResep: () -> Unit,
    onRegisterOverlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val motion = rememberEffectiveMotionLevel()
    val scope = rememberCoroutineScope()

    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val menus by viewModel.filteredMenus.collectAsStateWithLifecycle()
    val allMenus by viewModel.menuItems.collectAsStateWithLifecycle()
    val selectedCat by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val cart by viewModel.cartSummary.collectAsStateWithLifecycle()
    val receipt by viewModel.lastReceipt.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()
    val noticeMsg by viewModel.noticeMessage.collectAsStateWithLifecycle()
    val variantGroups by viewModel.variantGroups.collectAsStateWithLifecycle()
    val variantOptions by viewModel.variantOptions.collectAsStateWithLifecycle()
    val ingredients by viewModel.ingredients.collectAsStateWithLifecycle()
    val recipeItems by viewModel.recipeItems.collectAsStateWithLifecycle()
    val defaultRecipeItems by viewModel.defaultRecipeItems.collectAsStateWithLifecycle()
    val menuDefaultRecipeExclusions by viewModel.menuDefaultRecipeExclusions.collectAsStateWithLifecycle()
    val menuPromoGroups by viewModel.menuPromoGroups.collectAsStateWithLifecycle()
    val todaySession by viewModel.todaySession.collectAsStateWithLifecycle()
    val editingOrderState by viewModel.editingOrderState.collectAsStateWithLifecycle()

    var showCartSheet by remember { mutableStateOf(false) }
    var showPaymentSheet by remember { mutableStateOf(false) }
    var showBukaKasir by remember { mutableStateOf(false) }
    var selectedMenuForSheet by remember { mutableStateOf<MenuItemEntity?>(null) }
    var activeFreePicker by remember { mutableStateOf<PromoFreeEntitlementUi?>(null) }

    val quickNotesList = remember(settings.enableQuickNotes, settings.quickNotesCsv) {
        if (!settings.enableQuickNotes) emptyList()
        else settings.quickNotesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    val catchlightProgress = remember { Animatable(0f) }
    LaunchedEffect(cart.totalCups) {
        if (cart.totalCups > 0) {
            catchlightProgress.snapTo(0.05f)
            catchlightProgress.animateTo(1f, tween(durationMillis = 650, easing = AppMotionEngine.EffectsEasing))
            catchlightProgress.snapTo(0f)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Banner Mode Edit Pesanan jika sedang mengubah transaksi yang sudah ada
                editingOrderState?.let { editState ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 16.dp, isActive = true)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (editState.isDayClosed) Icons.Rounded.WarningAmber else Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = BrandColors.WarningSoft,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mode Edit Pesanan #${editState.originalOrder.queueNumber} (${editState.originalOrder.dayKey})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.textPrimary
                                )
                                Text(
                                    text = if (editState.isDayClosed) {
                                        "Tanggal sudah Tutup Kasir • Perbarui setoran setelah simpan."
                                    } else {
                                        "Total awal: ${Formatters.formatRupiah(editState.originalOrder.total)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandColors.WarningSoft
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.cancelEditingOrder() },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Batal Edit", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Banner Buka Kasir jika modal laci hari ini belum dicatat
                if (todaySession == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 16.dp, isActive = true)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.PointOfSale, contentDescription = null, tint = BrandColors.WarningSoft, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Modal laci hari ini belum diisi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { showBukaKasir = true },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Buka Kasir", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                errorMsg?.let { message ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 16.dp, isActive = true)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(message, style = MaterialTheme.typography.bodySmall, color = BrandColors.Danger, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.clearError() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Tutup pesan error", tint = tokens.textSecondary)
                        }
                    }
                }

                noticeMsg?.let { message ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 16.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(message, style = MaterialTheme.typography.bodySmall, color = BrandColors.SuccessSoft, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.clearNotice() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Tutup notifikasi", tint = tokens.textSecondary)
                        }
                    }
                }

                // Search bar + switch layout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        placeholder = { Text("Cari kopi, teh, atau camilan...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kasir_search_input")
                    )
                    IconButton(
                        onClick = {
                            haptics.tick()
                            val next = when (settings.kasirLayoutMode) {
                                KasirLayoutMode.GRID_2 -> KasirLayoutMode.GRID_3
                                KasirLayoutMode.GRID_3 -> KasirLayoutMode.LIST
                                KasirLayoutMode.LIST -> KasirLayoutMode.GRID_2
                            }
                            onChangeLayoutMode(next)
                        },
                        modifier = Modifier
                            .liquidGlassSurface(cornerRadius = 999.dp, role = GlassSurfaceRole.PILL)
                            .testTag("btn_switch_kasir_layout")
                    ) {
                        Icon(
                            imageVector = when (settings.kasirLayoutMode) {
                                KasirLayoutMode.GRID_2 -> Icons.Rounded.GridView
                                KasirLayoutMode.GRID_3 -> Icons.Rounded.ViewComfy
                                KasirLayoutMode.LIST -> Icons.Rounded.ViewAgenda
                            },
                            contentDescription = "Ubah tata letak menu",
                            tint = tokens.textPrimary
                        )
                    }
                }

                if (categories.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        item(key = "cat_all", contentType = "cat_chip") {
                            FilterChip(
                                selected = selectedCat == null,
                                onClick = { haptics.tick(); viewModel.selectCategory(null) },
                                label = { Text("Semua") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        items(categories, key = { it.id }, contentType = { "cat_chip" }) { cat ->
                            FilterChip(
                                selected = selectedCat == cat.id,
                                onClick = { haptics.tick(); viewModel.selectCategory(cat.id) },
                                label = { Text(cat.name) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                if (allMenus.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Coffee,
                        message = "Belum ada menu tersedia di kasir. Tambahkan menu pertama untuk mulai berjualan.",
                        ctaLabel = "+ Tambah Menu Pertama",
                        onCtaClick = onOpenMenuResep,
                        ctaTestTag = "kasir_empty_add_menu"
                    )
                } else if (menus.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Search,
                        message = "Menu yang dicari tidak ditemukan.",
                        ctaLabel = "Reset Pencarian",
                        onCtaClick = {
                            viewModel.updateSearchQuery("")
                            viewModel.selectCategory(null)
                        }
                    )
                } else {
                    val bottomPad = if (cart.totalCups > 0) 96.dp else 16.dp
                    when (settings.kasirLayoutMode) {
                        KasirLayoutMode.LIST -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = bottomPad),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(menus, key = { it.id }, contentType = { "menu_list" }) { item ->
                                    MenuListCard(
                                        item = item,
                                        onClick = {
                                            haptics.tick()
                                            val hasVar = variantGroups.any { it.menuItemId == item.id }
                                            if (hasVar) selectedMenuForSheet = item else viewModel.addToCart(item)
                                        }
                                    )
                                }
                            }
                        }
                        KasirLayoutMode.GRID_2, KasirLayoutMode.GRID_3 -> {
                            val cols = if (settings.kasirLayoutMode == KasirLayoutMode.GRID_3) 3 else 2
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(cols),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = bottomPad),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(menus, key = { it.id }, contentType = { "menu_grid" }) { item ->
                                    MenuGridCard(
                                        item = item,
                                        compact = cols == 3,
                                        onClick = {
                                            haptics.tick()
                                            val hasVar = variantGroups.any { it.menuItemId == item.id }
                                            if (hasVar) selectedMenuForSheet = item else viewModel.addToCart(item)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // CartDock melayang dengan tactilePressScale + rimCatchlightSweep
            val pendingFreeCount = cart.freeItemEntitlements.sumOf { it.remainingQty }
            val dockInteraction = remember { MutableInteractionSource() }
            val dockPressed by dockInteraction.collectIsPressedAsState()
            AnimatedVisibility(
                visible = cart.totalCups > 0 && !showCartSheet && !showPaymentSheet,
                enter = slideInVertically(
                    animationSpec = AppMotionEngine.spatialIntOffsetSpring()
                ) { it } + fadeIn(tween(150, easing = AppMotionEngine.EffectsEasing)),
                exit = slideOutVertically(
                    animationSpec = tween(150, easing = AppMotionEngine.EffectsEasing)
                ) { it } + fadeOut(tween(120, easing = AppMotionEngine.EffectsEasing)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Surface(
                    onClick = { haptics.tick(); showCartSheet = true },
                    interactionSource = dockInteraction,
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .sharedContainerBounds(
                            key = "cart_dock_morph",
                            animatedVisibilityScope = this@AnimatedVisibility
                        )
                        .tactilePressScale(dockPressed, pressedScale = 0.97f)
                        .liquidGlassSurface(cornerRadius = 999.dp, elevated = true, isActive = true, role = GlassSurfaceRole.PILL)
                        .rimCatchlightSweep(
                            progress = catchlightProgress.value,
                            cornerRadius = 999.dp,
                            enabled = settings.rimLightEnabled
                        )
                        .testTag("kasir_cart_dock")
                ) {
                    Row(
                        modifier = Modifier
                            .background(BrandColors.CrimsonBrush, RoundedCornerShape(999.dp))
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.24f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cart.totalCups.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lihat Keranjang",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            val subtitleText = when {
                                pendingFreeCount > 0 -> "Berhak $pendingFreeCount item GRATIS promo!"
                                cart.promoName.isNotBlank() -> "Promo: ${cart.promoName}"
                                else -> ""
                            }
                            if (subtitleText.isNotBlank()) {
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (pendingFreeCount > 0) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = Color.White.copy(alpha = 0.95f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        AppMoneyText(
                            amount = cart.total,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            rolling = true
                        )
                    }
                }
            }

            // Sheet pilih varian + chip catatan cepat (akumulasi HPP kombinasi multi-grup reaktif)
            val activeSheetMenu = selectedMenuForSheet
            val activeMenuGroups = remember(activeSheetMenu?.id, variantGroups) {
                if (activeSheetMenu == null) emptyList()
                else variantGroups
                    .filter { it.menuItemId == activeSheetMenu.id }
                    .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            }
            val activeMenuGroupIds = remember(activeMenuGroups) { activeMenuGroups.map { it.id }.toSet() }
            val activeMenuOptions = remember(activeMenuGroupIds, variantOptions) {
                if (activeMenuGroupIds.isEmpty()) emptyList()
                else variantOptions
                    .filter { it.groupId in activeMenuGroupIds }
                    .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            }
            val activeGroupsById = remember(activeMenuGroups) { activeMenuGroups.associateBy { it.id } }
            val activeIngredientsById = remember(ingredients) { ingredients.associateBy { it.id } }

            var selectedByGroup by remember(activeSheetMenu?.id) {
                mutableStateOf(
                    if (activeSheetMenu == null) emptyMap()
                    else EffectiveRecipeCalculator.resolveDefaultSelectionMap(activeMenuGroups, activeMenuOptions)
                )
            }
            var initializedGroupIds by remember(activeSheetMenu?.id) {
                mutableStateOf(selectedByGroup.keys)
            }
            LaunchedEffect(activeSheetMenu?.id, activeMenuGroups, activeMenuOptions) {
                if (activeSheetMenu == null || activeMenuGroups.isEmpty()) return@LaunchedEffect
                val missingGroups = activeMenuGroups.filter { it.id !in initializedGroupIds }
                if (missingGroups.isNotEmpty()) {
                    val defaults = EffectiveRecipeCalculator.resolveDefaultSelectionMap(missingGroups, activeMenuOptions)
                    selectedByGroup = selectedByGroup + defaults
                    initializedGroupIds = initializedGroupIds + missingGroups.map { it.id }
                }
            }
            var itemNote by remember(activeSheetMenu?.id) { mutableStateOf("") }

            AppSheet(
                visible = activeSheetMenu != null,
                onDismiss = { selectedMenuForSheet = null },
                title = activeSheetMenu?.name,
                subtitle = activeSheetMenu?.let { Formatters.formatRupiah(it.price) },
                onRegisterOverlay = onRegisterOverlay,
                sharedBoundsKey = activeSheetMenu?.let { "menu_card_${it.id}" }
            ) {
                val m = activeSheetMenu ?: return@AppSheet
                val selectedOptionList = remember(selectedByGroup, activeMenuOptions, activeGroupsById) {
                    val chosenIds = selectedByGroup.values.flatten().toSet()
                    activeMenuOptions
                        .filter { it.id in chosenIds }
                        .sortedWith(
                            compareBy(
                                { activeGroupsById[it.groupId]?.sortOrder ?: Int.MAX_VALUE },
                                { it.sortOrder },
                                { it.id }
                            )
                        )
                }
                val activeMenuRecipes = remember(m.id, recipeItems) {
                    recipeItems.filter { it.menuItemId == m.id }
                }
                val activeMenuExclusions = remember(m.id, menuDefaultRecipeExclusions) {
                    menuDefaultRecipeExclusions
                        .filter { it.menuItemId == m.id }
                        .map { it.defaultRecipeItemId }
                        .toSet()
                }
                val liveVarPrice = remember(m.price, selectedOptionList) {
                    (m.price + selectedOptionList.sumOf { it.priceDelta }).coerceAtLeast(0L)
                }
                val liveVarHpp = remember(
                    m.costEstimate,
                    selectedOptionList,
                    activeMenuRecipes,
                    defaultRecipeItems,
                    activeMenuExclusions,
                    activeGroupsById,
                    activeIngredientsById
                ) {
                    EffectiveRecipeCalculator.resolveUnitHpp(
                        menuCostEstimate = m.costEstimate,
                        defaultRecipeItems = defaultRecipeItems,
                        excludedDefaultRecipeIds = activeMenuExclusions,
                        menuRecipes = activeMenuRecipes,
                        selectedOptions = selectedOptionList,
                        variantGroupsById = activeGroupsById,
                        ingredientsById = activeIngredientsById,
                        isPromoFree = false
                    )
                }

                Column(
                    modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    activeMenuGroups.forEach { g ->
                        val opts = activeMenuOptions.filter { it.groupId == g.id }
                        val pickedIds = selectedByGroup[g.id].orEmpty()
                        Text(g.name, style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(opts, key = { it.id }, contentType = { "var_opt" }) { opt ->
                                val picked = opt.id in pickedIds
                                FilterChip(
                                    selected = picked,
                                    onClick = {
                                        val nextGroupSet = if (g.maxSelect <= 1) {
                                            setOf(opt.id)
                                        } else {
                                            if (picked) pickedIds - opt.id
                                            else if (pickedIds.size < g.maxSelect) pickedIds + opt.id
                                            else pickedIds
                                        }
                                        selectedByGroup = selectedByGroup + (g.id to nextGroupSet)
                                    },
                                    label = {
                                        val delta = if (opt.priceDelta > 0L) " (+${Formatters.formatRupiah(opt.priceDelta)})" else ""
                                        Text("${opt.name}$delta")
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    if (quickNotesList.isNotEmpty()) {
                        Text("Catatan Cepat", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            quickNotesList.forEach { qn ->
                                FilterChip(
                                    selected = itemNote.contains(qn, ignoreCase = true),
                                    onClick = {
                                        itemNote = if (itemNote.isBlank()) qn
                                        else if (itemNote.contains(qn, ignoreCase = true)) itemNote.replace(qn, "").replace(", ,", ",").trim(',', ' ')
                                        else "$itemNote, $qn"
                                    },
                                    label = { Text(qn, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = itemNote,
                        onValueChange = { itemNote = it },
                        label = { Text("Catatan khusus (opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 14.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Harga Varian", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            AppMoneyText(amount = liveVarPrice, color = tokens.accentPrimary, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Est. HPP / cup", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            AppMoneyText(amount = liveVarHpp, color = tokens.textPrimary, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                    CrimsonPillButton(
                        text = "Tambah ke Keranjang",
                        icon = Icons.Rounded.ShoppingBag,
                        onClick = {
                            viewModel.addToCart(m, selectedOptionList, itemNote)
                            selectedMenuForSheet = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // CartSheet + Banner Item Gratis Promo + Catatan Pesanan Cepat
            AppSheet(
                visible = showCartSheet,
                onDismiss = { showCartSheet = false },
                title = "Keranjang (${cart.totalCups} item)",
                onRegisterOverlay = onRegisterOverlay,
                sharedBoundsKey = "cart_dock_morph"
            ) {
                val custName by viewModel.customerName.collectAsStateWithLifecycle()
                val orderNote by viewModel.orderNote.collectAsStateWithLifecycle()
                Column(
                    modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    cart.freeItemEntitlements.filter { it.remainingQty > 0 }.forEach { ent ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassSurface(cornerRadius = 16.dp, isActive = true)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = BrandColors.SuccessSoft, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ent.promoName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                                Text("Sisa ${ent.remainingQty} item gratis", style = MaterialTheme.typography.labelSmall, color = BrandColors.SuccessSoft)
                            }
                            OutlinedButton(
                                onClick = { activeFreePicker = ent },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Pilih") }
                        }
                    }

                    cart.items.forEach { ci ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(ci.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                                    if (ci.isPromoFree) {
                                        Text(
                                            "GRATIS PROMO",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = BrandColors.SuccessSoft
                                        )
                                    }
                                }
                                if (ci.variantSummary.isNotBlank()) {
                                    Text(ci.variantSummary, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                }
                                if (ci.note.isNotBlank()) {
                                    Text("Catatan: ${ci.note}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AppMoneyText(
                                        amount = ci.lineTotal,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (ci.isPromoFree) BrandColors.SuccessSoft else tokens.accentPrimary
                                    )
                                    if (!ci.isPromoFree && ci.lineHpp > 0L) {
                                        Text(
                                            "HPP ${Formatters.formatRupiah(ci.lineHpp)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { viewModel.decrementCartItem(ci.cartKey) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Kurangi", tint = tokens.textPrimary)
                            }
                            Text(ci.quantity.toString(), style = MaterialTheme.typography.titleSmall, color = tokens.textPrimary)
                            IconButton(onClick = { viewModel.incrementCartItem(ci.cartKey) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Tambah", tint = tokens.textPrimary)
                            }
                        }
                        HorizontalDivider(color = tokens.dividerColor)
                    }
                    OutlinedTextField(
                        value = custName,
                        onValueChange = { viewModel.updateCustomerName(it) },
                        label = { Text("Nama pemesan (opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (quickNotesList.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            quickNotesList.forEach { qn ->
                                FilterChip(
                                    selected = orderNote.contains(qn, ignoreCase = true),
                                    onClick = {
                                        val next = if (orderNote.isBlank()) qn
                                        else if (orderNote.contains(qn, ignoreCase = true)) orderNote.replace(qn, "").replace(", ,", ",").trim(',', ' ')
                                        else "$orderNote, $qn"
                                        viewModel.updateOrderNote(next)
                                    },
                                    label = { Text(qn, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = orderNote,
                        onValueChange = { viewModel.updateOrderNote(it) },
                        label = { Text("Catatan pesanan (opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (cart.discountAmount > 0L) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Diskon (${cart.promoName})", color = BrandColors.SuccessSoft, style = MaterialTheme.typography.bodySmall)
                            AppMoneyText(amount = -cart.discountAmount, color = BrandColors.SuccessSoft, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (cart.totalHpp > 0L) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Est. Total HPP", color = tokens.textSecondary, style = MaterialTheme.typography.bodySmall)
                            AppMoneyText(amount = cart.totalHpp, color = tokens.textSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Tagihan", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
                        AppMoneyText(amount = cart.total, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = tokens.accentPrimary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = { viewModel.clearCart(); showCartSheet = false }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Kosongkan keranjang", tint = BrandColors.Danger)
                        }
                        CrimsonPillButton(
                            text = "Lanjut Bayar",
                            icon = Icons.Rounded.Payment,
                            onClick = { showCartSheet = false; showPaymentSheet = true },
                            modifier = Modifier.weight(1f),
                            testTag = "btn_go_payment"
                        )
                    }
                }
            }

            // Free Promo Item Picker Sheet
            AppSheet(
                visible = activeFreePicker != null,
                onDismiss = { activeFreePicker = null },
                title = activeFreePicker?.let { "Pilih Item Gratis • ${it.promoName}" },
                subtitle = activeFreePicker?.let { "Tersedia kuota ${it.remainingQty} item (varian standar tanpa biaya tambahan)" },
                onRegisterOverlay = onRegisterOverlay
            ) {
                val ent = activeFreePicker ?: return@AppSheet
                val eligibleMenuIds = menuPromoGroups.filter { it.promoGroupId == ent.freeGroupId }.map { it.menuItemId }.toSet()
                val eligibleMenus = allMenus.filter { eligibleMenuIds.contains(it.id) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (eligibleMenus.isEmpty()) {
                        Text("Belum ada menu yang dimasukkan ke Grup Promo gratis ini.", color = BrandColors.WarningSoft)
                    } else {
                        eligibleMenus.forEach { m ->
                            val standardOpts = variantGroups.filter { it.menuItemId == m.id }.mapNotNull { vg ->
                                variantOptions.filter { it.groupId == vg.id && it.priceDelta == 0L }.let { stds ->
                                    stds.firstOrNull { it.isDefault } ?: stds.firstOrNull()
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlassSurface(cornerRadius = 16.dp)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.name, color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                                    if (standardOpts.isNotEmpty()) {
                                        Text(
                                            "Standar: ${standardOpts.joinToString(", ") { it.name }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                                CrimsonPillButton(
                                    text = "+ Ambil",
                                    onClick = {
                                        viewModel.addPromoFreeItem(ent.promoId, m, standardOpts)
                                        activeFreePicker = null
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // PaymentSheet (TUNAI, QRIS, SPLIT + Kalkulator Aritmatika Aman)
            var payMethod by remember(showPaymentSheet, editingOrderState?.originalOrder?.id) {
                mutableStateOf(editingOrderState?.originalOrder?.paymentMethod ?: PaymentMethod.TUNAI)
            }
            var cashInput by remember(showPaymentSheet, cart.total) { mutableStateOf(cart.total.toString()) }
            var splitCashInput by remember(showPaymentSheet, cart.total, editingOrderState?.originalOrder?.id) {
                val orig = editingOrderState?.originalOrder
                mutableStateOf(
                    if (orig != null && orig.paymentMethod == PaymentMethod.SPLIT && orig.cashPaidAmount in 1L until cart.total) {
                        orig.cashPaidAmount.toString()
                    } else (cart.total / 2L).toString()
                )
            }
            var splitQrisInput by remember(showPaymentSheet, cart.total, editingOrderState?.originalOrder?.id) {
                val sc = splitCashInput.toLongOrNull() ?: (cart.total / 2L)
                mutableStateOf((cart.total - sc).coerceAtLeast(0L).toString())
            }
            var splitTenderedInput by remember(showPaymentSheet, cart.total) { mutableStateOf("") }
            var payError by remember(showPaymentSheet, payMethod) { mutableStateOf<String?>(null) }
            var showCalc by remember { mutableStateOf(false) }
            var calcExpr by remember { mutableStateOf("") }
            var calcResultText by remember { mutableStateOf<String?>(null) }
            var calcError by remember { mutableStateOf<String?>(null) }
            var lastCalcValue by remember { mutableLongStateOf(0L) }

            // 0 = IDLE, 1 = PROCESSING, 2 = SUCCESS
            var paymentPhase by remember { mutableIntStateOf(0) }
            val checkProgress = remember { Animatable(0f) }

            LaunchedEffect(showPaymentSheet) {
                if (showPaymentSheet) {
                    paymentPhase = 0
                    checkProgress.snapTo(0f)
                }
            }

            LaunchedEffect(paymentPhase) {
                if (paymentPhase == 2) {
                    if (motion == MotionLevel.PENUH) {
                        checkProgress.snapTo(0f)
                        checkProgress.animateTo(1f, tween(durationMillis = 400, easing = AppMotionEngine.EffectsEasing))
                        delay(180L)
                    } else {
                        checkProgress.snapTo(1f)
                        if (motion == MotionLevel.HEMAT) delay(160L)
                    }
                    showPaymentSheet = false
                    paymentPhase = 0
                    checkProgress.snapTo(0f)
                }
            }

            AppSheet(
                visible = showPaymentSheet,
                onDismiss = {
                    if (paymentPhase != 1) {
                        showPaymentSheet = false
                        payError = null
                        paymentPhase = 0
                    }
                },
                title = if (editingOrderState != null) "Simpan Edit Pembayaran #${editingOrderState?.originalOrder?.queueNumber}" else "Pembayaran",
                subtitle = "Total: ${Formatters.formatRupiah(cart.total)}",
                onRegisterOverlay = onRegisterOverlay,
                sharedBoundsKey = "cart_dock_morph"
            ) {
                Column(
                    modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    editingOrderState?.let { editState ->
                        val diff = cart.total - editState.originalOrder.total
                        val diffLabel = when {
                            diff > 0L -> "Tambah Bayar ${Formatters.formatRupiah(diff)}"
                            diff < 0L -> "Kembalikan ${Formatters.formatRupiah(-diff)}"
                            else -> "Nominal sama (Rp 0)"
                        }
                        val diffColor = when {
                            diff > 0L -> BrandColors.WarningSoft
                            diff < 0L -> BrandColors.SuccessSoft
                            else -> tokens.textSecondary
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassSurface(cornerRadius = 14.dp, isActive = true)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Awal: ${Formatters.formatRupiah(editState.originalOrder.total)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                            Text(
                                diffLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = diffColor
                            )
                        }
                    }
                    SlidingPillRow(
                        items = listOf(PaymentMethod.TUNAI, PaymentMethod.QRIS, PaymentMethod.SPLIT),
                        selectedItem = payMethod,
                        labelProvider = {
                            when (it) {
                                PaymentMethod.TUNAI -> "Tunai"
                                PaymentMethod.QRIS -> "QRIS"
                                else -> "Split"
                            }
                        },
                        onSelect = { payMethod = it; payError = null },
                        modifier = Modifier.fillMaxWidth(),
                        tagPrefix = "pay_method"
                    )

                    when (payMethod) {
                        PaymentMethod.TUNAI -> {
                            OutlinedTextField(
                                value = cashInput,
                                onValueChange = { cashInput = it.filter { c -> c.isDigit() }; payError = null },
                                label = { Text("Uang diterima (Rp)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            val suggestions = remember(cart.total) { QuickCashChipsCalculator.suggest(cart.total) }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(suggestions, key = { it }, contentType = { "cash_chip" }) { amt ->
                                    FilterChip(
                                        selected = Formatters.parseRupiahInput(cashInput) == amt,
                                        onClick = { cashInput = amt.toString(); payError = null },
                                        label = { Text(Formatters.formatRupiah(amt)) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            val paid = Formatters.parseRupiahInput(cashInput)
                            val change = (paid - cart.total).coerceAtLeast(0L)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Kembalian", color = tokens.textSecondary)
                                AppMoneyText(amount = change, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BrandColors.SuccessSoft)
                            }
                        }

                        PaymentMethod.QRIS -> {
                            val dynamicPayload = remember(settings.qrisStaticPayload, cart.total) {
                                QrisPayloadProcessor.toDynamicQris(settings.qrisStaticPayload, cart.total)
                                    ?: settings.qrisStaticPayload
                            }
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                QrisDisplay(
                                    payload = dynamicPayload,
                                    size = 210.dp,
                                    merchantLabel = settings.qrisMerchantLabel.ifBlank { settings.storeName }
                                )
                            }
                        }

                        PaymentMethod.SPLIT -> {
                            val sCash = Formatters.parseRupiahInput(splitCashInput)
                            val sQris = Formatters.parseRupiahInput(splitQrisInput)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = splitCashInput,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { c -> c.isDigit() }
                                        val v = Formatters.parseRupiahInput(digits).coerceAtMost(cart.total)
                                        splitCashInput = v.toString()
                                        splitQrisInput = (cart.total - v).coerceAtLeast(0L).toString()
                                        payError = null
                                    },
                                    label = { Text("Porsi Tunai") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = splitQrisInput,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { c -> c.isDigit() }
                                        val v = Formatters.parseRupiahInput(digits).coerceAtMost(cart.total)
                                        splitQrisInput = v.toString()
                                        splitCashInput = (cart.total - v).coerceAtLeast(0L).toString()
                                        payError = null
                                    },
                                    label = { Text("Porsi QRIS") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val half = cart.total / 2L
                                        splitCashInput = half.toString()
                                        splitQrisInput = (cart.total - half).toString()
                                    },
                                    label = { Text("50/50") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val cur = Formatters.parseRupiahInput(splitCashInput).coerceIn(0L, cart.total)
                                        splitQrisInput = (cart.total - cur).toString()
                                    },
                                    label = { Text("Sisa ke QRIS") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val cur = Formatters.parseRupiahInput(splitQrisInput).coerceIn(0L, cart.total)
                                        splitCashInput = (cart.total - cur).toString()
                                    },
                                    label = { Text("Sisa ke Tunai") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                            OutlinedTextField(
                                value = splitTenderedInput,
                                onValueChange = { splitTenderedInput = it.filter { c -> c.isDigit() }; payError = null },
                                label = { Text("Tunai diterima (opsional, untuk hitung kembali)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            val tendered = Formatters.parseRupiahInput(splitTenderedInput).let { if (it > 0L) it else sCash }
                            val splitChange = (tendered - sCash).coerceAtLeast(0L)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Kembalian Tunai", color = tokens.textSecondary)
                                AppMoneyText(amount = splitChange, color = BrandColors.SuccessSoft)
                            }
                            if (sQris > 0L) {
                                val dynamicPayload = remember(settings.qrisStaticPayload, sQris) {
                                    QrisPayloadProcessor.toDynamicQris(settings.qrisStaticPayload, sQris)
                                        ?: settings.qrisStaticPayload
                                }
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    QrisDisplay(
                                        payload = dynamicPayload,
                                        size = 180.dp,
                                        merchantLabel = "${settings.qrisMerchantLabel.ifBlank { settings.storeName }} • ${Formatters.formatRupiah(sQris)}"
                                    )
                                }
                            }
                        }
                    }

                    // Kalkulator lipat di dalam PaymentSheet
                    OutlinedButton(
                        onClick = { showCalc = !showCalc },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (showCalc) "Tutup Kalkulator" else "Kalkulator Pembayaran")
                    }
                    AnimatedVisibility(visible = showCalc) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassSurface(cornerRadius = 18.dp)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = calcExpr.ifBlank { "0" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.textPrimary
                            )
                            calcResultText?.let {
                                Text("= $it", style = MaterialTheme.typography.bodySmall, color = BrandColors.SuccessSoft)
                            }
                            FieldErrorText(calcError)
                            val rows = listOf(
                                listOf("7", "8", "9", "÷"),
                                listOf("4", "5", "6", "×"),
                                listOf("1", "2", "3", "-"),
                                listOf("0", "000", ".", "+"),
                                listOf("C", "⌫", "=")
                            )
                            rows.forEach { row ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    row.forEach { key ->
                                        OutlinedButton(
                                            onClick = {
                                                calcError = null
                                                when (key) {
                                                    "C" -> { calcExpr = ""; calcResultText = null; lastCalcValue = 0L }
                                                    "⌫" -> calcExpr = calcExpr.dropLast(1)
                                                    "=" -> {
                                                        when (val res = SafeArithmeticCalculator.evaluate(calcExpr)) {
                                                            is CalcEvalResult.Success -> {
                                                                lastCalcValue = res.roundedRupiah.coerceAtLeast(0L)
                                                                calcResultText = Formatters.formatRupiah(lastCalcValue)
                                                                calcExpr = lastCalcValue.toString()
                                                            }
                                                            is CalcEvalResult.Error -> calcError = res.message
                                                        }
                                                    }
                                                    else -> calcExpr += key
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text(key, fontWeight = FontWeight.SemiBold) }
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val res = SafeArithmeticCalculator.evaluate(calcExpr)
                                        val v = if (res is CalcEvalResult.Success) res.roundedRupiah.coerceAtLeast(0L) else lastCalcValue
                                        if (payMethod == PaymentMethod.SPLIT) splitTenderedInput = v.toString()
                                        else cashInput = v.toString()
                                        showCalc = false
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Pakai ke Tunai", style = MaterialTheme.typography.labelSmall) }
                                OutlinedButton(
                                    onClick = {
                                        val res = SafeArithmeticCalculator.evaluate(calcExpr)
                                        val v = (if (res is CalcEvalResult.Success) res.roundedRupiah else lastCalcValue).coerceIn(0L, cart.total)
                                        payMethod = PaymentMethod.SPLIT
                                        splitCashInput = v.toString()
                                        splitQrisInput = (cart.total - v).coerceAtLeast(0L).toString()
                                        showCalc = false
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Split ke Tunai & QRIS", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }

                    FieldErrorText(payError)
                    val bayarInteraction = remember { MutableInteractionSource() }
                    val bayarPressed by bayarInteraction.collectIsPressedAsState()

                    fun triggerCheckout() {
                        if (paymentPhase != 0) return
                        haptics.confirm()
                        val onDone: () -> Unit = {
                            scope.launch(Dispatchers.Main) {
                                paymentPhase = 2
                            }
                        }
                        when (payMethod) {
                            PaymentMethod.TUNAI -> {
                                val paid = Formatters.parseRupiahInput(cashInput)
                                if (paid < cart.total) {
                                    payError = "Uang tunai kurang dari total tagihan."
                                    return
                                }
                                paymentPhase = 1
                                viewModel.checkout(
                                    paymentMethod = payMethod,
                                    paidAmount = paid,
                                    deductStock = settings.autoDeductStock,
                                    onCompleted = onDone
                                )
                            }
                            PaymentMethod.QRIS -> {
                                paymentPhase = 1
                                viewModel.checkout(
                                    paymentMethod = payMethod,
                                    paidAmount = cart.total,
                                    deductStock = settings.autoDeductStock,
                                    onCompleted = onDone
                                )
                            }
                            PaymentMethod.SPLIT -> {
                                val sc = Formatters.parseRupiahInput(splitCashInput)
                                val sq = Formatters.parseRupiahInput(splitQrisInput)
                                val tendered = Formatters.parseRupiahInput(splitTenderedInput).let { if (it > 0L) it else sc }
                                if (sc <= 0L || sq <= 0L) {
                                    payError = "Porsi Tunai dan QRIS masing-masing harus > Rp 0."
                                    return
                                }
                                if (sc + sq != cart.total) {
                                    payError = "Total Tunai + QRIS harus tepat ${Formatters.formatRupiah(cart.total)}."
                                    return
                                }
                                if (tendered < sc) {
                                    payError = "Uang tunai diterima kurang dari porsi Tunai."
                                    return
                                }
                                paymentPhase = 1
                                viewModel.checkout(
                                    paymentMethod = PaymentMethod.SPLIT,
                                    paidAmount = tendered + sq,
                                    deductStock = settings.autoDeductStock,
                                    cashSplitAmount = sc,
                                    qrisSplitAmount = sq,
                                    cashTenderedAmount = tendered,
                                    onCompleted = onDone
                                )
                            }
                        }
                    }

                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val targetWidth = if (paymentPhase == 0) maxWidth else 56.dp
                        val morphWidth by animateDpAsState(
                            targetValue = targetWidth,
                            animationSpec = if (motion == MotionLevel.MATI) tween(0) else AppMotionEngine.spatialSpring(dampingRatio = 0.84f, stiffness = 400f),
                            label = "checkout_btn_width"
                        )
                        val morphHeight = 56.dp
                        Box(
                            modifier = Modifier
                                .width(morphWidth)
                                .height(morphHeight)
                                .tactilePressScale(bayarPressed && paymentPhase == 0, pressedScale = 0.97f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(BrandColors.CrimsonBrush, RoundedCornerShape(999.dp))
                                .clickable(
                                    interactionSource = bayarInteraction,
                                    indication = null,
                                    enabled = paymentPhase == 0,
                                    onClick = { triggerCheckout() }
                                )
                                .testTag("btn_confirm_checkout"),
                            contentAlignment = Alignment.Center
                        ) {
                            when (paymentPhase) {
                                0 -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (payMethod == PaymentMethod.QRIS) Icons.Rounded.QrCode2 else Icons.Rounded.Payment,
                                            contentDescription = null,
                                            tint = BrandColors.OnCrimson,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (editingOrderState != null) "Simpan Perubahan Pesanan" else "Selesaikan Pembayaran",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = BrandColors.OnCrimson,
                                            maxLines = 1
                                        )
                                    }
                                }
                                1 -> {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                else -> {
                                    Canvas(modifier = Modifier.size(26.dp)) {
                                        val fullPath = Path().apply {
                                            moveTo(size.width * 0.2f, size.height * 0.54f)
                                            lineTo(size.width * 0.43f, size.height * 0.76f)
                                            lineTo(size.width * 0.82f, size.height * 0.28f)
                                        }
                                        val pm = PathMeasure()
                                        pm.setPath(fullPath, false)
                                        val seg = Path()
                                        pm.getSegment(0f, pm.length * checkProgress.value, seg, true)
                                        drawPath(
                                            path = seg,
                                            color = Color.White,
                                            style = Stroke(
                                                width = 3.5.dp.toPx(),
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Struk Ringkas setelah checkout
            AppSheet(
                visible = receipt != null,
                onDismiss = { viewModel.dismissReceipt() },
                title = receipt?.let { "Pesanan #${it.order.queueNumber} Tersimpan" },
                subtitle = "Transaksi berhasil dicatat offline",
                onRegisterOverlay = onRegisterOverlay
            ) {
                val r = receipt ?: return@AppSheet
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total (${r.order.paymentMethod})", color = tokens.textSecondary)
                        AppMoneyText(amount = r.order.total, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BrandColors.SuccessSoft)
                    }
                    if (r.order.paymentMethod == PaymentMethod.SPLIT) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Tunai / QRIS", color = tokens.textSecondary)
                            Text(
                                "${Formatters.formatRupiah(r.order.cashPaidAmount)} + ${Formatters.formatRupiah(r.order.qrisPaidAmount)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textPrimary
                            )
                        }
                    }
                    if (r.order.changeAmount > 0L) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Kembalian", color = tokens.textSecondary)
                            AppMoneyText(amount = r.order.changeAmount, color = tokens.textPrimary)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val text = ReceiptFormatter.formatPlainText(settings, r.order, r.items)
                                shareTextIntent(context, text)
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bagikan Struk")
                        }
                        CrimsonPillButton(
                            text = "Pesanan Baru",
                            onClick = { viewModel.dismissReceipt() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

    BukaKasirDialog(
        visible = showBukaKasir,
        dayKey = Formatters.dayKey(),
        initialOpeningCash = todaySession?.openingCash ?: 0L,
        initialNote = todaySession?.note.orEmpty(),
        onDismiss = { showBukaKasir = false },
        onSave = { opening, note ->
            viewModel.saveCashierSession(opening, note)
        }
    )
}

@Composable
private fun MenuGridCard(
    item: MenuItemEntity,
    compact: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .sharedContainerBounds(key = "menu_card_${item.id}")
            .tactilePressScale(pressed, pressedScale = 0.96f)
            .liquidGlassSurface(cornerRadius = 20.dp)
            .testTag("menu_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(if (compact) 8.dp else 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val imgFile = remember(item.imagePath) { item.imagePath?.let { File(it) }?.takeIf { it.exists() } }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 68.dp else 94.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.accentPrimary.copy(alpha = if (tokens.isDark) 0.16f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                if (imgFile != null) {
                    AsyncImage(
                        model = imgFile,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Coffee, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(if (compact) 24.dp else 30.dp))
                }
            }
            Text(
                text = item.name,
                style = if (compact) MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                else MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tokens.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            AppMoneyText(
                amount = item.price,
                style = if (compact) MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                else MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = tokens.accentPrimary
            )
        }
    }
}

@Composable
private fun MenuListCard(
    item: MenuItemEntity,
    onClick: () -> Unit
) {
    val tokens = LocalLiquidGlassTokens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .sharedContainerBounds(key = "menu_card_${item.id}")
            .tactilePressScale(pressed, pressedScale = 0.97f)
            .liquidGlassSurface(cornerRadius = 18.dp)
            .testTag("menu_list_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.accentPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Coffee, contentDescription = null, tint = tokens.accentPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                if (item.description.isNotBlank()) {
                    Text(item.description, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            AppMoneyText(amount = item.price, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.accentPrimary)
        }
    }
}
