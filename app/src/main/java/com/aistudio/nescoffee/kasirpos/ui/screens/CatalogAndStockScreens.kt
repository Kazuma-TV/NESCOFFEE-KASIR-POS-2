package com.aistudio.nescoffee.kasirpos.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.nescoffee.kasirpos.data.db.entity.FundSource
import com.aistudio.nescoffee.kasirpos.data.db.entity.IngredientEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.RecipeOverrideMode
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity
import com.aistudio.nescoffee.kasirpos.domain.EffectiveRecipeCalculator
import com.aistudio.nescoffee.kasirpos.domain.StockAndHppCalculator
import com.aistudio.nescoffee.kasirpos.ui.components.AppDialog
import com.aistudio.nescoffee.kasirpos.ui.components.AppMoneyText
import com.aistudio.nescoffee.kasirpos.ui.components.AppSheet
import com.aistudio.nescoffee.kasirpos.ui.components.CrimsonPillButton
import com.aistudio.nescoffee.kasirpos.ui.components.DefaultCupSheet
import com.aistudio.nescoffee.kasirpos.ui.components.EmptyStateCard
import com.aistudio.nescoffee.kasirpos.ui.components.FieldErrorText
import com.aistudio.nescoffee.kasirpos.ui.components.OptionalLabel
import com.aistudio.nescoffee.kasirpos.ui.components.RequiredLabel
import com.aistudio.nescoffee.kasirpos.ui.components.SlidingPillRow
import com.aistudio.nescoffee.kasirpos.ui.components.UnitPriceCalculatorSection
import com.aistudio.nescoffee.kasirpos.ui.model.MenuRecipeDraft
import com.aistudio.nescoffee.kasirpos.ui.model.MenuVariantGroupDraft
import com.aistudio.nescoffee.kasirpos.ui.model.MenuVariantOptionDraft
import com.aistudio.nescoffee.kasirpos.ui.motion.sharedContainerBounds
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.ManageViewModel
import com.aistudio.nescoffee.kasirpos.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MenuResepScreen(
    viewModel: ManageViewModel,
    onRegisterOverlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val menus by viewModel.menuItems.collectAsStateWithLifecycle()
    val ingredients by viewModel.ingredients.collectAsStateWithLifecycle()
    val recipes by viewModel.recipeItems.collectAsStateWithLifecycle()
    val variantGroupsAll by viewModel.variantGroups.collectAsStateWithLifecycle()
    val variantOptionsAll by viewModel.variantOptions.collectAsStateWithLifecycle()
    val promoGroups by viewModel.promoGroups.collectAsStateWithLifecycle()
    val promos by viewModel.promos.collectAsStateWithLifecycle()
    val menuPromoGroups by viewModel.menuPromoGroups.collectAsStateWithLifecycle()
    var showManagePromoGroupsSheet by remember { mutableStateOf(false) }
    val defaultRecipeItems by viewModel.defaultRecipeItems.collectAsStateWithLifecycle()
    val menuDefaultExclusions by viewModel.menuDefaultRecipeExclusions.collectAsStateWithLifecycle()

    var showMenuSheet by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var showDefaultCupSheet by remember { mutableStateOf(false) }
    var showPromoGroupDialog by remember { mutableStateOf(false) }
    var editingMenu by remember { mutableStateOf<MenuItemEntity?>(null) }
    var focusRecipeHint by remember { mutableStateOf(false) }

    var menuName by remember { mutableStateOf("") }
    var menuPrice by remember { mutableStateOf("") }
    var menuDesc by remember { mutableStateOf("") }
    var menuActive by remember { mutableStateOf(true) }
    var selectedCatId by remember { mutableStateOf<Long?>(null) }
    var menuImagePath by remember { mutableStateOf<String?>(null) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }

    val selectedPromoGroupIds = remember { mutableStateListOf<Long>() }
    val excludedDefaultRecipeIds = remember { mutableStateListOf<Long>() }
    val draftVariantGroups = remember { mutableStateListOf<MenuVariantGroupDraft>() }
    val draftRecipes = remember { mutableStateListOf<MenuRecipeDraft>() }

    // Draft builders for inline Variant & Recipe inputs
    var newGroupName by remember { mutableStateOf("") }
    var newRecipeIngId by remember { mutableStateOf<Long?>(null) }
    var newRecipeQty by remember { mutableStateOf("") }
    var newRecipeVarOptLocalId by remember { mutableStateOf<String?>(null) }
    var newRecipeOverrideMode by remember { mutableStateOf(RecipeOverrideMode.OVERRIDE) }
    var newRecipeError by remember { mutableStateOf<String?>(null) }
    var simSelectedByGroupLocalId by remember { mutableStateOf<Map<String, Set<String>>>(emptyMap()) }

    fun openMenuForm(item: MenuItemEntity?, focusRecipes: Boolean = false) {
        editingMenu = item
        focusRecipeHint = focusRecipes
        nameError = null
        priceError = null
        newRecipeError = null
        newGroupName = ""
        newRecipeQty = ""
        newRecipeVarOptLocalId = null
        newRecipeOverrideMode = RecipeOverrideMode.OVERRIDE
        newRecipeIngId = ingredients.firstOrNull { it.isActive }?.id

        selectedPromoGroupIds.clear()
        excludedDefaultRecipeIds.clear()
        draftVariantGroups.clear()
        draftRecipes.clear()
        simSelectedByGroupLocalId = emptyMap()

        if (item == null) {
            menuName = ""
            menuPrice = ""
            menuDesc = ""
            menuActive = true
            selectedCatId = categories.firstOrNull()?.id
            menuImagePath = null
        } else {
            menuName = item.name
            menuPrice = item.price.toString()
            menuDesc = item.description
            menuActive = item.isActive
            selectedCatId = item.categoryId
            menuImagePath = item.imagePath
            selectedPromoGroupIds.addAll(
                menuPromoGroups.filter { it.menuItemId == item.id }.map { it.promoGroupId }
            )
            val optIdToLocal = mutableMapOf<Long, String>()
            variantGroupsAll.filter { it.menuItemId == item.id }.sortedBy { it.sortOrder }.forEach { vg ->
                val opts = variantOptionsAll.filter { it.groupId == vg.id }.sortedBy { it.sortOrder }.map { vo ->
                    val lid = "opt_${vo.id}"
                    optIdToLocal[vo.id] = lid
                    MenuVariantOptionDraft(
                        localId = lid,
                        existingId = vo.id,
                        name = vo.name,
                        priceDelta = vo.priceDelta,
                        costDelta = vo.costDelta,
                        ingredientId = vo.ingredientId,
                        ingredientQtyDelta = vo.ingredientQtyDelta,
                        isDefault = vo.isDefault
                    )
                }
                draftVariantGroups.add(
                    MenuVariantGroupDraft(
                        localId = "grp_${vg.id}",
                        existingId = vg.id,
                        name = vg.name,
                        isRequired = vg.isRequired,
                        maxSelect = vg.maxSelect,
                        options = opts
                    )
                )
            }
            excludedDefaultRecipeIds.addAll(
                menuDefaultExclusions.filter { it.menuItemId == item.id }.map { it.defaultRecipeItemId }
            )
            recipes.filter { it.menuItemId == item.id }.forEach { rec ->
                draftRecipes.add(
                    MenuRecipeDraft(
                        localId = "rec_${rec.id}",
                        ingredientId = rec.ingredientId,
                        variantOptionLocalId = rec.variantOptionId?.let { optIdToLocal[it] },
                        existingVariantOptionId = rec.variantOptionId,
                        quantity = rec.quantity,
                        overrideMode = RecipeOverrideMode.normalize(rec.overrideMode)
                    )
                )
            }
        }
        showMenuSheet = true
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val dir = File(context.filesDir, "menu_images").apply { mkdirs() }
                    val out = File(dir, "menu_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(out).use { output -> input.copyTo(output) }
                    }
                    menuImagePath = out.absolutePath
                }
            }
        }
    }

    val ingredientsById = remember(ingredients) { ingredients.associateBy { it.id } }
    val allDraftOptions = draftVariantGroups.flatMap { g -> g.options.map { o -> g.name to o } }
    val previewSyntheticGroups = draftVariantGroups.mapIndexed { gIdx, g ->
        VariantGroupEntity(id = (gIdx + 1).toLong(), menuItemId = 0L, name = g.name, isRequired = g.isRequired, maxSelect = g.maxSelect, sortOrder = gIdx)
    }
    val previewGroupsById = previewSyntheticGroups.associateBy { it.id }
    val localOptToTempId = mutableMapOf<String, Long>()
    val tempIdToLocalOpt = mutableMapOf<Long, String>()
    val previewOptions = mutableListOf<Triple<String, VariantOptionEntity, MenuVariantOptionDraft>>()
    draftVariantGroups.forEachIndexed { gIdx, g ->
        val gId = (gIdx + 1).toLong()
        g.options.forEachIndexed { oIdx, o ->
            val tempId = (gIdx + 1) * 1000L + (oIdx + 1L)
            localOptToTempId[o.localId] = tempId
            tempIdToLocalOpt[tempId] = o.localId
            previewOptions.add(
                Triple(
                    g.name,
                    VariantOptionEntity(
                        id = tempId, groupId = gId, name = o.name,
                        priceDelta = o.priceDelta, costDelta = o.costDelta,
                        ingredientId = o.ingredientId,
                        ingredientQtyDelta = o.ingredientQtyDelta,
                        isDefault = o.isDefault, sortOrder = oIdx
                    ),
                    o
                )
            )
        }
    }
    val previewOptionEntities = previewOptions.map { it.second }
    val syntheticRecipes = draftRecipes.mapIndexed { idx, rec ->
        MenuRecipeItemEntity(
            id = (idx + 1).toLong(),
            menuItemId = 0L,
            ingredientId = rec.ingredientId,
            variantOptionId = rec.variantOptionLocalId?.let { localOptToTempId[it] },
            quantity = rec.quantity,
            overrideMode = RecipeOverrideMode.normalize(rec.overrideMode)
        )
    }
    val defaultPreviewOptions = EffectiveRecipeCalculator.defaultOptionsForMenu(
        groups = previewSyntheticGroups,
        options = previewOptionEntities
    )
    val baseEffectiveCalc = EffectiveRecipeCalculator.calculate(
        defaultRecipeItems = defaultRecipeItems,
        excludedDefaultRecipeIds = excludedDefaultRecipeIds.toSet(),
        menuRecipes = syntheticRecipes,
        selectedOptions = defaultPreviewOptions,
        variantGroupsById = previewGroupsById,
        ingredientsById = ingredientsById
    )
    val liveHppPreview = baseEffectiveCalc.totalHpp
    val livePrice = Formatters.parseRupiahInput(menuPrice)
    val liveDefaultPrice = (livePrice + defaultPreviewOptions.sumOf { it.priceDelta }).coerceAtLeast(0L)
    val liveMargin = StockAndHppCalculator.calculateMarginPercent(liveDefaultPrice, liveHppPreview)

    // Resolusi pilihan simulasi kombinasi lintas grup (fallback ke opsi default tiap grup)
    val resolvedSimSelectionByGroupLocal: Map<String, Set<String>> = draftVariantGroups.associate { grp ->
        val validOptIds = grp.options.map { it.localId }.toSet()
        val picked = simSelectedByGroupLocalId[grp.localId].orEmpty().filter { it in validOptIds }.toSet()
        val effective = if (picked.isNotEmpty() || grp.localId in simSelectedByGroupLocalId) {
            picked
        } else {
            val maxSel = grp.maxSelect.coerceAtLeast(1)
            val defs = grp.options.filter { it.isDefault }.take(maxSel).map { it.localId }.toSet()
            if (defs.isNotEmpty()) defs
            else if (grp.isRequired && grp.options.isNotEmpty()) setOf(grp.options.first().localId)
            else emptySet()
        }
        grp.localId to effective
    }
    val simSelectedTempIds = resolvedSimSelectionByGroupLocal.values.flatten().mapNotNull { localOptToTempId[it] }.toSet()
    val simSelectedOptions = previewOptionEntities
        .filter { it.id in simSelectedTempIds }
        .sortedWith(
            compareBy(
                { previewGroupsById[it.groupId]?.sortOrder ?: Int.MAX_VALUE },
                { it.sortOrder },
                { it.id }
            )
        )
    val simEffectiveCalc = EffectiveRecipeCalculator.calculate(
        defaultRecipeItems = defaultRecipeItems,
        excludedDefaultRecipeIds = excludedDefaultRecipeIds.toSet(),
        menuRecipes = syntheticRecipes,
        selectedOptions = simSelectedOptions,
        variantGroupsById = previewGroupsById,
        ingredientsById = ingredientsById
    )
    val simHpp = simEffectiveCalc.totalHpp
    val simPrice = (livePrice + simSelectedOptions.sumOf { it.priceDelta }).coerceAtLeast(0L)
    val simMarginRp = simPrice - simHpp
    val simMarginPct = StockAndHppCalculator.calculateMarginPercent(simPrice, simHpp)

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "actions_row", contentType = "actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sharedContainerBounds(key = "kelola_card_menu_resep"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showCategorySheet = true },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("+ Kategori", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = { showDefaultCupSheet = true },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Default Cup", style = MaterialTheme.typography.labelSmall)
                    }
                    CrimsonPillButton(
                        text = "+ Menu",
                        onClick = { openMenuForm(null, false) },
                        modifier = Modifier.weight(1f).sharedContainerBounds(key = "fab_add_menu"),
                        testTag = "btn_add_menu"
                    )
                }
            }

            if (menus.isEmpty()) {
                item(key = "empty_menu", contentType = "empty") {
                    EmptyStateCard(
                        icon = Icons.Rounded.RestaurantMenu,
                        message = "Belum ada menu kopi atau minuman. Tambahkan menu pertama sekarang.",
                        ctaLabel = "+ Tambah Menu Pertama",
                        onCtaClick = { openMenuForm(null, false) }
                    )
                }
            } else {
                items(menus, key = { it.id }, contentType = { "menu_manage_row" }) { item ->
                    val margin = StockAndHppCalculator.calculateMarginPercent(item.price, item.costEstimate)
                    val recipeCount = recipes.count { it.menuItemId == item.id }
                    val varCount = variantGroupsAll.count { it.menuItemId == item.id }
                    val grpCount = menuPromoGroups.count { it.menuItemId == item.id }
                    Surface(
                        onClick = { openMenuForm(item, false) },
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name + if (!item.isActive) " (Nonaktif)" else "",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (item.isActive) tokens.textPrimary else tokens.textSecondary
                                )
                                Text(
                                    text = "HPP ${Formatters.formatRupiah(item.costEstimate)} • Margin $margin% • $recipeCount bahan • $varCount varian" +
                                        if (grpCount > 0) " • $grpCount grup" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                            AppMoneyText(amount = item.price, color = tokens.accentPrimary)
                            OutlinedButton(
                                onClick = { openMenuForm(item, true) },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Edit Resep", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // Tambah Kategori Sheet
        var catName by remember { mutableStateOf("") }
        var catError by remember { mutableStateOf<String?>(null) }
        AppSheet(
            visible = showCategorySheet,
            onDismiss = { showCategorySheet = false; catError = null },
            title = "Tambah Kategori",
            onRegisterOverlay = onRegisterOverlay
        ) {
            Column(modifier = Modifier.imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = catName,
                    onValueChange = { catName = it; catError = null },
                    label = { RequiredLabel("Nama kategori") },
                    isError = catError != null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldErrorText(catError)
                CrimsonPillButton(
                    text = "Simpan Kategori",
                    onClick = {
                        if (catName.isBlank()) {
                            catError = "Nama kategori wajib diisi."
                            return@CrimsonPillButton
                        }
                        viewModel.saveCategory(catName)
                        catName = ""
                        showCategorySheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Tambah/Edit Menu Terpadu Sheet (4 bagian: Info, Grup Promo, Varian, Resep)
        val sheetScroll = rememberScrollState()
        AppSheet(
            visible = showMenuSheet,
            onDismiss = { showMenuSheet = false },
            title = if (editingMenu == null) "Menu Baru" else "Edit Menu & Resep",
            subtitle = if (focusRecipeHint) "Gulir ke Bagian 4 untuk mengubah resep & HPP" else "Atur info, grup promo, varian, dan resep sekaligus",
            onRegisterOverlay = onRegisterOverlay,
            sharedBoundsKey = if (editingMenu == null) "fab_add_menu" else null
        ) {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(sheetScroll),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // BAGIAN 1: Info Menu
                Text("1. Info Menu", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accentPrimary)
                OutlinedTextField(
                    value = menuName,
                    onValueChange = { menuName = it; nameError = null },
                    label = { RequiredLabel("Nama menu") },
                    isError = nameError != null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldErrorText(nameError)
                OutlinedTextField(
                    value = menuPrice,
                    onValueChange = { menuPrice = it.filter { c -> c.isDigit() }; priceError = null },
                    label = { RequiredLabel("Harga jual (Rp)") },
                    isError = priceError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldErrorText(priceError)
                OutlinedTextField(
                    value = menuDesc,
                    onValueChange = { menuDesc = it },
                    label = { OptionalLabel("Deskripsi singkat") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (categories.isNotEmpty()) {
                    SlidingPillRow(
                        items = categories,
                        selectedItem = categories.firstOrNull { it.id == selectedCatId } ?: categories.first(),
                        labelProvider = { it.name },
                        onSelect = { selectedCatId = it.id },
                        scrollable = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Tampilkan di Kasir", color = tokens.textPrimary)
                    Switch(checked = menuActive, onCheckedChange = { menuActive = it })
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (menuImagePath.isNullOrBlank()) "Pilih Foto Menu (Opsional)" else "Foto Terpilih • Ganti")
                }

                HorizontalDivider(color = tokens.dividerColor)

                // BAGIAN 2: Grup Promo (Multi-select)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("2. Grup Promo", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accentPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { showManagePromoGroupsSheet = true },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Kelola", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { showPromoGroupDialog = true },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("+ Grup", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (promoGroups.isEmpty()) {
                    Text("Belum ada grup promo. Buat grup untuk promo Beli X Gratis Y.", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        promoGroups.forEach { pg ->
                            val checked = selectedPromoGroupIds.contains(pg.id)
                            FilterChip(
                                selected = checked,
                                onClick = {
                                    if (checked) selectedPromoGroupIds.remove(pg.id) else selectedPromoGroupIds.add(pg.id)
                                },
                                label = { Text(pg.name, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = tokens.dividerColor)

                // BAGIAN 3: Varian Menu (CRUD + Preset 1-ketuk)
                Text("3. Varian Menu", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accentPrimary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (draftVariantGroups.none { it.name.equals("Tingkat Kopi", true) }) {
                                draftVariantGroups.add(
                                    MenuVariantGroupDraft(
                                        localId = "grp_${UUID.randomUUID()}",
                                        name = "Tingkat Kopi",
                                        isRequired = false,
                                        maxSelect = 1,
                                        options = listOf(
                                            MenuVariantOptionDraft("opt_${UUID.randomUUID()}", name = "Normal", isDefault = true),
                                            MenuVariantOptionDraft("opt_${UUID.randomUUID()}", name = "Extra Shot", priceDelta = 5000L),
                                            MenuVariantOptionDraft("opt_${UUID.randomUUID()}", name = "Less Coffee")
                                        )
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("+ Tingkat Kopi", style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(
                        onClick = {
                            if (draftVariantGroups.none { it.name.equals("Tingkat Manis", true) }) {
                                draftVariantGroups.add(
                                    MenuVariantGroupDraft(
                                        localId = "grp_${UUID.randomUUID()}",
                                        name = "Tingkat Manis",
                                        isRequired = false,
                                        maxSelect = 1,
                                        options = listOf(
                                            MenuVariantOptionDraft("opt_${UUID.randomUUID()}", name = "Normal Sugar", isDefault = true),
                                            MenuVariantOptionDraft("opt_${UUID.randomUUID()}", name = "Less Sugar"),
                                            MenuVariantOptionDraft("opt_${UUID.randomUUID()}", name = "No Sugar")
                                        )
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("+ Tingkat Manis", style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(
                        onClick = {
                            if (draftVariantGroups.none { it.name.equals("Suhu", true) }) {
                                draftVariantGroups.add(
                                    MenuVariantGroupDraft(
                                        localId = "grp_${UUID.randomUUID()}",
                                        name = "Suhu",
                                        isRequired = false,
                                        maxSelect = 1,
                                        options = listOf(
                                            MenuVariantOptionDraft("opt_${UUID.randomUUID()}", name = "Dingin (Es)", isDefault = true),
                                            MenuVariantOptionDraft("opt_${UUID.randomUUID()}", name = "Panas")
                                        )
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("+ Suhu", style = MaterialTheme.typography.labelSmall) }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newGroupName,
                        onValueChange = { newGroupName = it },
                        label = { OptionalLabel("Grup varian baru") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val gName = newGroupName.trim()
                            if (gName.isNotEmpty()) {
                                draftVariantGroups.add(
                                    MenuVariantGroupDraft(
                                        localId = "grp_${UUID.randomUUID()}",
                                        name = gName
                                    )
                                )
                                newGroupName = ""
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("+ Grup")
                    }
                }

                draftVariantGroups.forEachIndexed { gIdx, grp ->
                    var addOptName by remember(grp.localId) { mutableStateOf("") }
                    var addOptPrice by remember(grp.localId) { mutableStateOf("") }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 16.dp)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(grp.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.textPrimary)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Wajib", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Checkbox(
                                    checked = grp.isRequired,
                                    onCheckedChange = { req ->
                                        draftVariantGroups[gIdx] = grp.copy(isRequired = req)
                                    }
                                )
                                IconButton(onClick = { draftVariantGroups.removeAt(gIdx) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus grup varian", tint = BrandColors.Danger)
                                }
                            }
                        }
                        grp.options.forEachIndexed { oIdx, opt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = opt.name + if (opt.priceDelta != 0L) " (+${Formatters.formatRupiah(opt.priceDelta)})" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textPrimary
                                    )
                                }
                                FilterChip(
                                    selected = opt.isDefault,
                                    onClick = {
                                        val nextOpts = grp.options.mapIndexed { idx, item ->
                                            if (grp.maxSelect <= 1) item.copy(isDefault = idx == oIdx)
                                            else if (idx == oIdx) item.copy(isDefault = !item.isDefault)
                                            else item
                                        }
                                        draftVariantGroups[gIdx] = grp.copy(options = nextOpts)
                                    },
                                    label = { Text("Default", style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                IconButton(onClick = {
                                    val nextOpts = grp.options.toMutableList().apply { removeAt(oIdx) }
                                    draftVariantGroups[gIdx] = grp.copy(options = nextOpts)
                                    draftRecipes.removeAll { it.variantOptionLocalId == opt.localId }
                                }) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Hapus opsi varian", tint = tokens.textSecondary)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = addOptName,
                                onValueChange = { addOptName = it },
                                label = { Text("Opsi") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.2f)
                            )
                            OutlinedTextField(
                                value = addOptPrice,
                                onValueChange = { addOptPrice = it.filter { c -> c.isDigit() } },
                                label = { Text("+Rp") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.9f)
                            )
                            IconButton(
                                onClick = {
                                    val nm = addOptName.trim()
                                    if (nm.isNotEmpty()) {
                                        val nextOpt = MenuVariantOptionDraft(
                                            localId = "opt_${UUID.randomUUID()}",
                                            name = nm,
                                            priceDelta = Formatters.parseRupiahInput(addOptPrice)
                                        )
                                        draftVariantGroups[gIdx] = grp.copy(options = grp.options + nextOpt)
                                        addOptName = ""
                                        addOptPrice = ""
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Tambah opsi", tint = tokens.accentPrimary)
                            }
                        }
                    }
                }

                HorizontalDivider(color = tokens.dividerColor)

                // BAGIAN 4: Resep & Bahan Baku + Default Cup + Preview HPP & Margin
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("4. Resep & Bahan Baku", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accentPrimary)
                    OutlinedButton(
                        onClick = { showDefaultCupSheet = true },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Atur Default Cup", style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (defaultRecipeItems.any { it.isActive }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 14.dp)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Kemasan Default Cup (centang untuk ikutkan):", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        defaultRecipeItems.filter { it.isActive }.forEach { def ->
                            val ing = ingredientsById[def.ingredientId]
                            val included = !excludedDefaultRecipeIds.contains(def.id)
                            val unitCost = if (ing == null) 0.0 else if (ing.avgCostPerUnit > 0.0) ing.avgCostPerUnit else ing.unitCost.toDouble()
                            val cost = (unitCost * def.quantity).roundToLong().coerceAtLeast(0L)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = included,
                                    onCheckedChange = { checked ->
                                        if (checked) excludedDefaultRecipeIds.remove(def.id)
                                        else if (!excludedDefaultRecipeIds.contains(def.id)) excludedDefaultRecipeIds.add(def.id)
                                    }
                                )
                                Text(
                                    "${ing?.name ?: "Bahan #${def.ingredientId}"} (${Formatters.formatQty(def.quantity)} ${ing?.unit ?: ""})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (included) tokens.textPrimary else tokens.textSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    if (included) Formatters.formatRupiah(cost) else "Dikecualikan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (included) tokens.textSecondary else BrandColors.WarningSoft
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(cornerRadius = 14.dp)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(
                                text = if (defaultPreviewOptions.isNotEmpty()) "Est. HPP Default" else "Estimasi HPP Dasar",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                            AppMoneyText(amount = liveHppPreview, color = tokens.textPrimary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Margin Default", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            Text(
                                "$liveMargin%",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (liveMargin >= 30) BrandColors.SuccessSoft else BrandColors.WarningSoft
                            )
                        }
                    }
                    if (previewOptions.isNotEmpty()) {
                        HorizontalDivider(color = tokens.dividerColor)
                        Text(
                            text = "Simulasi Kombinasi Varian",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.accentPrimary
                        )
                        draftVariantGroups.filter { it.options.isNotEmpty() }.forEach { grp ->
                            val pickedLocalIds = resolvedSimSelectionByGroupLocal[grp.localId].orEmpty()
                            Text(grp.name, style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                grp.options.forEach { opt ->
                                    val isPicked = opt.localId in pickedLocalIds
                                    FilterChip(
                                        selected = isPicked,
                                        onClick = {
                                            val nextSet = if (grp.maxSelect <= 1) {
                                                setOf(opt.localId)
                                            } else {
                                                if (isPicked) pickedLocalIds - opt.localId
                                                else if (pickedLocalIds.size < grp.maxSelect) pickedLocalIds + opt.localId
                                                else pickedLocalIds
                                            }
                                            simSelectedByGroupLocalId = simSelectedByGroupLocalId + (grp.localId to nextSet)
                                        },
                                        label = {
                                            val deltaLbl = if (opt.priceDelta > 0L) " (+${Formatters.formatRupiah(opt.priceDelta)})" else ""
                                            Text("${opt.name}$deltaLbl", style = MaterialTheme.typography.labelSmall)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Harga Jual", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                AppMoneyText(amount = simPrice, color = tokens.accentPrimary, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Est. HPP / cup", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                AppMoneyText(amount = simHpp, color = tokens.textPrimary, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Margin", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                Text(
                                    text = "${Formatters.formatRupiah(simMarginRp)} ($simMarginPct%)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (simMarginPct >= 30) BrandColors.SuccessSoft else BrandColors.WarningSoft
                                )
                            }
                        }
                        val comboLabel = simSelectedOptions.joinToString(" + ") { it.name }.ifBlank { "Tanpa varian" }
                        Text(
                            text = "$comboLabel → HPP ${Formatters.formatRupiah(simHpp)} • Margin ${Formatters.formatRupiah(simMarginRp)} ($simMarginPct%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                    }
                }

                draftRecipes.forEachIndexed { rIdx, rec ->
                    val ing = ingredientsById[rec.ingredientId]
                    val varOptLabel = allDraftOptions.firstOrNull { it.second.localId == rec.variantOptionLocalId }
                        ?.let { "${it.first}: ${it.second.name}" }
                    val modeTag = if (RecipeOverrideMode.normalize(rec.overrideMode) == RecipeOverrideMode.ADD) "Tambah (+)" else "Timpa"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ing?.name ?: "Bahan #${rec.ingredientId}", color = tokens.textPrimary, fontWeight = FontWeight.Medium)
                            Text(
                                "${Formatters.formatQty(rec.quantity)} ${ing?.unit ?: ""} • $modeTag" +
                                    if (varOptLabel != null) " • Khusus $varOptLabel" else " • Resep dasar",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                        IconButton(onClick = { draftRecipes.removeAt(rIdx) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus bahan resep", tint = tokens.textSecondary)
                        }
                    }
                }

                if (ingredients.isEmpty()) {
                    Text("Tambahkan bahan baku terlebih dahulu di menu Stok.", style = MaterialTheme.typography.bodySmall, color = BrandColors.WarningSoft)
                } else {
                    val activeIngList = ingredients.filter { it.isActive }.ifEmpty { ingredients }
                    SlidingPillRow(
                        items = activeIngList,
                        selectedItem = activeIngList.firstOrNull { it.id == newRecipeIngId } ?: activeIngList.first(),
                        labelProvider = { it.name },
                        onSelect = { newRecipeIngId = it.id; newRecipeError = null },
                        scrollable = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (allDraftOptions.isNotEmpty()) {
                        Text("Kaitkan ke varian (opsional):", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = newRecipeVarOptLocalId == null,
                                onClick = { newRecipeVarOptLocalId = null },
                                label = { Text("Dasar", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            allDraftOptions.forEach { (gName, opt) ->
                                FilterChip(
                                    selected = newRecipeVarOptLocalId == opt.localId,
                                    onClick = { newRecipeVarOptLocalId = opt.localId },
                                    label = { Text("$gName: ${opt.name}", style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                    SlidingPillRow(
                        items = listOf(RecipeOverrideMode.OVERRIDE, RecipeOverrideMode.ADD),
                        selectedItem = newRecipeOverrideMode,
                        labelProvider = { if (it == RecipeOverrideMode.ADD) "Tambah (+)" else "Timpa" },
                        onSelect = { newRecipeOverrideMode = it; newRecipeError = null },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newRecipeQty,
                            onValueChange = { newRecipeQty = it; newRecipeError = null },
                            label = {
                                val unit = activeIngList.firstOrNull { it.id == (newRecipeIngId ?: activeIngList.first().id) }?.unit ?: "unit"
                                Text(if (newRecipeOverrideMode == RecipeOverrideMode.OVERRIDE) "Takaran ($unit, 0=hapus)" else "Tambah ($unit)")
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val raw = newRecipeQty.replace(',', '.').trim()
                                val qty = raw.toDoubleOrNull()
                                val ingId = newRecipeIngId ?: activeIngList.first().id
                                if (raw.isEmpty() || qty == null || qty < 0.0) {
                                    newRecipeError = "Masukkan angka takaran yang valid."
                                    return@OutlinedButton
                                }
                                if (newRecipeOverrideMode == RecipeOverrideMode.ADD && qty <= 0.0) {
                                    newRecipeError = "Mode Tambah (+) harus > 0."
                                    return@OutlinedButton
                                }
                                draftRecipes.removeAll { it.ingredientId == ingId && it.variantOptionLocalId == newRecipeVarOptLocalId }
                                draftRecipes.add(
                                    MenuRecipeDraft(
                                        localId = "rec_${UUID.randomUUID()}",
                                        ingredientId = ingId,
                                        variantOptionLocalId = newRecipeVarOptLocalId,
                                        quantity = qty,
                                        overrideMode = newRecipeOverrideMode
                                    )
                                )
                                newRecipeQty = ""
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("+ Bahan")
                        }
                    }
                    FieldErrorText(newRecipeError)
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    editingMenu?.let { m ->
                        IconButton(onClick = {
                            viewModel.deleteMenuItem(m.id)
                            showMenuSheet = false
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus menu", tint = BrandColors.Danger)
                        }
                    }
                    CrimsonPillButton(
                        text = "Simpan Menu",
                        onClick = {
                            val cleanName = menuName.trim()
                            val price = Formatters.parseRupiahInput(menuPrice)
                            var hasError = false
                            if (cleanName.isBlank()) {
                                nameError = "Nama menu wajib diisi."
                                hasError = true
                            }
                            if (price <= 0L) {
                                priceError = "Harga jual harus lebih dari Rp 0."
                                hasError = true
                            }
                            if (hasError) return@CrimsonPillButton
                            viewModel.saveMenuComplete(
                                item = MenuItemEntity(
                                    id = editingMenu?.id ?: 0L,
                                    name = cleanName,
                                    price = price,
                                    categoryId = selectedCatId,
                                    imagePath = menuImagePath,
                                    description = menuDesc.trim(),
                                    costEstimate = liveHppPreview,
                                    isActive = menuActive
                                ),
                                promoGroupIds = selectedPromoGroupIds.toList(),
                                variantGroups = draftVariantGroups.toList(),
                                recipes = draftRecipes.toList(),
                                excludedDefaultRecipeIds = excludedDefaultRecipeIds.toList()
                            ) {
                                showMenuSheet = false
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Inline Dialog: Buat Grup Promo
        var newPromoGroupName by remember { mutableStateOf("") }
        var promoGroupErr by remember { mutableStateOf<String?>(null) }
        AppDialog(
            visible = showPromoGroupDialog,
            onDismiss = { showPromoGroupDialog = false; promoGroupErr = null },
            title = "Grup Promo Baru"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newPromoGroupName,
                    onValueChange = { newPromoGroupName = it; promoGroupErr = null },
                    label = { RequiredLabel("Nama grup (mis. Kopi Susu Series)") },
                    isError = promoGroupErr != null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldErrorText(promoGroupErr)
                CrimsonPillButton(
                    text = "Simpan Grup Promo",
                    onClick = {
                        viewModel.savePromoGroup(
                            name = newPromoGroupName,
                            onSaved = { savedId ->
                                if (!selectedPromoGroupIds.contains(savedId)) {
                                    selectedPromoGroupIds.add(savedId)
                                }
                                newPromoGroupName = ""
                                promoGroupErr = null
                                showPromoGroupDialog = false
                            },
                            onError = { err -> promoGroupErr = err }
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        com.aistudio.nescoffee.kasirpos.ui.components.ManagePromoGroupsSheet(
            visible = showManagePromoGroupsSheet,
            promoGroups = promoGroups,
            menuPromoGroups = menuPromoGroups,
            promos = promos,
            viewModel = viewModel,
            onDismiss = { showManagePromoGroupsSheet = false },
            onRegisterOverlay = onRegisterOverlay,
            onGroupDeleted = { deletedId -> selectedPromoGroupIds.remove(deletedId) }
        )

        DefaultCupSheet(
            visible = showDefaultCupSheet,
            ingredients = ingredients,
            defaultItems = defaultRecipeItems,
            onDismiss = { showDefaultCupSheet = false },
            onSaveItem = { ingId, qty -> viewModel.saveDefaultRecipeItem(ingId, qty) },
            onToggleItem = { item, active -> viewModel.toggleDefaultRecipeItem(item, active) },
            onDeleteItem = { id -> viewModel.deleteDefaultRecipeItem(id) },
            onRegisterOverlay = onRegisterOverlay
        )
    }
}

private enum class StokTab(val label: String) {
    SEMUA("Semua"),
    MENIPIS("Menipis"),
    RIWAYAT("Riwayat")
}

@Composable
fun StokScreen(
    viewModel: ManageViewModel,
    onRegisterOverlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLiquidGlassTokens.current
    val context = LocalContext.current
    val ingredients by viewModel.ingredients.collectAsStateWithLifecycle()
    val movements by viewModel.stockMovements.collectAsStateWithLifecycle()
    val priceImpacts by viewModel.priceImpacts.collectAsStateWithLifecycle()
    val recipeItems by viewModel.recipeItems.collectAsStateWithLifecycle()
    val defaultRecipeItems by viewModel.defaultRecipeItems.collectAsStateWithLifecycle()
    val menus by viewModel.menuItems.collectAsStateWithLifecycle()

    var tab by remember { mutableStateOf(StokTab.SEMUA) }
    var showFormSheet by remember { mutableStateOf(false) }
    var showDefaultCupSheet by remember { mutableStateOf(false) }
    var editingIng by remember { mutableStateOf<IngredientEntity?>(null) }
    var restockTarget by remember { mutableStateOf<IngredientEntity?>(null) }
    var deleteConfirmTarget by remember { mutableStateOf<IngredientEntity?>(null) }

    val lowList = remember(ingredients) { ingredients.filter { it.isActive && it.currentStock <= it.minStock } }
    val shownIngredients = if (tab == StokTab.MENIPIS) lowList else ingredients

    var ingName by remember { mutableStateOf("") }
    var ingUnit by remember { mutableStateOf("gram") }
    var ingStock by remember { mutableStateOf("") }
    var ingMin by remember { mutableStateOf("") }
    var ingCost by remember { mutableStateOf("") }
    var ingNameErr by remember { mutableStateOf<String?>(null) }
    var ingUnitErr by remember { mutableStateOf<String?>(null) }
    var ingCostErr by remember { mutableStateOf<String?>(null) }

    fun openIngForm(ing: IngredientEntity?) {
        editingIng = ing
        ingNameErr = null
        ingUnitErr = null
        ingCostErr = null
        if (ing == null) {
            ingName = ""
            ingUnit = "gram"
            ingStock = ""
            ingMin = ""
            ingCost = ""
        } else {
            ingName = ing.name
            ingUnit = ing.unit
            ingStock = Formatters.formatQty(ing.currentStock).replace(",", ".")
            ingMin = Formatters.formatQty(ing.minStock).replace(",", ".")
            ingCost = ing.unitCost.toString()
        }
        showFormSheet = true
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SlidingPillRow(
                items = StokTab.entries,
                selectedItem = tab,
                labelProvider = { it.label },
                onSelect = { tab = it },
                modifier = Modifier.fillMaxWidth().sharedContainerBounds(key = "kelola_card_stok"),
                tagPrefix = "stok_tab"
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CrimsonPillButton(
                    text = "+ Tambah Bahan",
                    icon = Icons.Rounded.Add,
                    onClick = { openIngForm(null) },
                    modifier = Modifier.weight(1f).sharedContainerBounds(key = "fab_add_bahan"),
                    testTag = "btn_add_ingredient"
                )
                OutlinedButton(
                    onClick = { showDefaultCupSheet = true },
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Default Cup", style = MaterialTheme.typography.labelSmall)
                }
                if (lowList.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val msg = buildString {
                                append("*Daftar Belanja Bahan Menipis*\n")
                                lowList.forEach {
                                    append("- ${it.name}: sisa ${Formatters.formatQty(it.currentStock)} ${it.unit}\n")
                                }
                            }
                            shareTextIntent(context, msg)
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WA")
                    }
                }
            }

            if (tab == StokTab.RIWAYAT) {
                if (movements.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Inventory2,
                        message = "Belum ada riwayat pergerakan stok.",
                        ctaLabel = "Lihat Semua Bahan",
                        onCtaClick = { tab = StokTab.SEMUA }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        items(movements, key = { it.id }, contentType = { "stock_move" }) { mv ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlassSurface(cornerRadius = 18.dp)
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${mv.ingredientName} • ${mv.type}", color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                                    Text("${Formatters.formatDateTime(mv.createdAt)} • ${mv.note}", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
                                }
                                Text(
                                    text = (if (mv.deltaQty >= 0) "+" else "") + Formatters.formatQty(mv.deltaQty),
                                    color = if (mv.deltaQty >= 0) BrandColors.SuccessSoft else BrandColors.Danger,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                if (shownIngredients.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Inventory2,
                        message = if (tab == StokTab.MENIPIS) "Tidak ada bahan yang menipis saat ini." else "Belum ada bahan baku yang tercatat.",
                        ctaLabel = "+ Tambah Bahan Pertama",
                        onCtaClick = { openIngForm(null) }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        items(shownIngredients, key = { it.id }, contentType = { "ingredient_row" }) { ing ->
                            val isLow = ing.isActive && ing.currentStock <= ing.minStock
                            Surface(
                                onClick = { restockTarget = ing },
                                shape = RoundedCornerShape(20.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlassSurface(cornerRadius = 20.dp, isActive = isLow)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                ing.name + if (!ing.isActive) " (Arsip)" else "",
                                                color = if (ing.isActive) tokens.textPrimary else tokens.textSecondary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Min ${Formatters.formatQty(ing.minStock)} ${ing.unit} • HPP ${Formatters.formatRupiah(ing.avgCostPerUnit.toLong())}/${ing.unit}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isLow) BrandColors.WarningSoft else tokens.textSecondary
                                            )
                                        }
                                        Text(
                                            text = "${Formatters.formatQty(ing.currentStock)} ${ing.unit}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isLow) BrandColors.WarningSoft else tokens.textPrimary
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { viewModel.adjustIngredientStockDelta(ing, -1.0, "Koreksi cepat -1") },
                                            shape = RoundedCornerShape(999.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("-1", style = MaterialTheme.typography.labelSmall) }
                                        OutlinedButton(
                                            onClick = { viewModel.adjustIngredientStockDelta(ing, 1.0, "Restok cepat +1") },
                                            shape = RoundedCornerShape(999.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("+1", style = MaterialTheme.typography.labelSmall) }
                                        Spacer(Modifier.weight(1f))
                                        OutlinedButton(
                                            onClick = { openIngForm(ing) },
                                            shape = RoundedCornerShape(999.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Edit", style = MaterialTheme.typography.labelSmall) }
                                        IconButton(onClick = { deleteConfirmTarget = ing }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus atau arsip bahan", tint = BrandColors.Danger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tambah / Edit Bahan Sheet
        AppSheet(
            visible = showFormSheet,
            onDismiss = { showFormSheet = false },
            title = if (editingIng == null) "Tambah Bahan Baku" else "Edit Bahan • ${editingIng?.name}",
            onRegisterOverlay = onRegisterOverlay,
            sharedBoundsKey = if (editingIng == null) "fab_add_bahan" else null
        ) {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = ingName,
                    onValueChange = { ingName = it; ingNameErr = null },
                    label = { RequiredLabel("Nama bahan") },
                    isError = ingNameErr != null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldErrorText(ingNameErr)
                OutlinedTextField(
                    value = ingUnit,
                    onValueChange = { ingUnit = it; ingUnitErr = null },
                    label = { RequiredLabel("Satuan stok (gram / ml / pcs)") },
                    isError = ingUnitErr != null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldErrorText(ingUnitErr)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ingStock,
                        onValueChange = { ingStock = it },
                        label = { Text(if (editingIng == null) "Stok awal" else "Stok saat ini") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ingMin,
                        onValueChange = { ingMin = it },
                        label = { Text("Batas min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = ingCost,
                    onValueChange = { ingCost = it.filter { c -> c.isDigit() }; ingCostErr = null },
                    label = { RequiredLabel("Harga per satuan (Rp)") },
                    isError = ingCostErr != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldErrorText(ingCostErr)
                UnitPriceCalculatorSection(
                    stockUnit = ingUnit,
                    onApply = { totalBaseQty, _, costPerUnit, _ ->
                        ingStock = Formatters.formatQty(totalBaseQty).replace(",", ".")
                        ingCost = costPerUnit.toString()
                        ingCostErr = null
                    }
                )
                CrimsonPillButton(
                    text = if (editingIng == null) "Simpan Bahan" else "Simpan Perubahan",
                    onClick = {
                        var hasError = false
                        if (ingName.isBlank()) { ingNameErr = "Nama bahan wajib diisi."; hasError = true }
                        if (ingUnit.isBlank()) { ingUnitErr = "Satuan wajib diisi."; hasError = true }
                        val parsedCost = Formatters.parseRupiahInput(ingCost)
                        if (ingCost.isBlank() || parsedCost < 0L) { ingCostErr = "Harga satuan harus angka >= 0."; hasError = true }
                        if (hasError) return@CrimsonPillButton

                        val stockVal = (ingStock.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                        val minVal = (ingMin.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                        val existing = editingIng
                        if (existing == null) {
                            viewModel.saveIngredient(
                                name = ingName,
                                unit = ingUnit,
                                currentStock = stockVal,
                                minStock = minVal,
                                unitCost = parsedCost
                            )
                        } else {
                            viewModel.updateIngredientWithCorrection(
                                existing.copy(
                                    name = ingName.trim(),
                                    unit = ingUnit.trim(),
                                    currentStock = stockVal,
                                    minStock = minVal,
                                    unitCost = parsedCost,
                                    avgCostPerUnit = parsedCost.toDouble(),
                                    isActive = true
                                )
                            )
                        }
                        showFormSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Restock Sheet
        var addQty by remember { mutableStateOf("") }
        var totalCost by remember { mutableStateOf("") }
        var recordExp by remember { mutableStateOf(true) }
        var restockSource by remember { mutableStateOf(FundSource.KAS) }
        var restockErr by remember { mutableStateOf<String?>(null) }
        AppSheet(
            visible = restockTarget != null,
            onDismiss = { restockTarget = null; restockErr = null },
            title = restockTarget?.let { "Restok • ${it.name}" },
            subtitle = restockTarget?.let { "Stok saat ini: ${Formatters.formatQty(it.currentStock)} ${it.unit}" },
            onRegisterOverlay = onRegisterOverlay
        ) {
            val ing = restockTarget ?: return@AppSheet
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = addQty,
                    onValueChange = { addQty = it; restockErr = null },
                    label = { RequiredLabel("Jumlah ditambah (${ing.unit})") },
                    isError = restockErr != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldErrorText(restockErr)
                OutlinedTextField(
                    value = totalCost,
                    onValueChange = { totalCost = it.filter { c -> c.isDigit() } },
                    label = { OptionalLabel("Total harga beli (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                UnitPriceCalculatorSection(
                    stockUnit = ing.unit,
                    onApply = { totalBaseQty, totalPrice, _, _ ->
                        addQty = Formatters.formatQty(totalBaseQty).replace(",", ".")
                        totalCost = totalPrice.toString()
                        restockErr = null
                    }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = recordExp, onCheckedChange = { recordExp = it })
                    Text("Catat otomatis sebagai pengeluaran", color = tokens.textPrimary)
                }
                if (recordExp) {
                    SlidingPillRow(
                        items = listOf(FundSource.KAS, FundSource.QRIS),
                        selectedItem = restockSource,
                        labelProvider = { FundSource.label(it) },
                        onSelect = { restockSource = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                CrimsonPillButton(
                    text = "Simpan Restok",
                    icon = Icons.Rounded.ShoppingCartCheckout,
                    onClick = {
                        val qty = addQty.replace(',', '.').toDoubleOrNull() ?: 0.0
                        if (qty <= 0.0) {
                            restockErr = "Jumlah restok harus lebih dari 0."
                            return@CrimsonPillButton
                        }
                        viewModel.restockIngredient(
                            ingredient = ing,
                            addedQty = qty,
                            purchaseTotal = Formatters.parseRupiahInput(totalCost),
                            note = "Restok bahan",
                            recordAsExpense = recordExp,
                            fundSource = restockSource
                        )
                        addQty = ""; totalCost = ""
                        restockTarget = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Delete / Archive Ingredient Confirm Dialog
        deleteConfirmTarget?.let { ing ->
            val affectedMenuNames = remember(ing.id, recipeItems, menus) {
                val ids = recipeItems.filter { it.ingredientId == ing.id }.map { it.menuItemId }.toSet()
                menus.filter { ids.contains(it.id) }.map { it.name }
            }
            val inDefaultCup = remember(ing.id, defaultRecipeItems) {
                defaultRecipeItems.any { it.ingredientId == ing.id }
            }
            AppDialog(
                visible = true,
                onDismiss = { deleteConfirmTarget = null },
                title = "Arsipkan atau Hapus Bahan?"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = buildString {
                            if (inDefaultCup) {
                                append("Bahan \"${ing.name}\" dipakai di Resep Default Cup global. ")
                            }
                            if (affectedMenuNames.isEmpty() && !inDefaultCup) {
                                append("Bahan \"${ing.name}\" belum dipakai resep menu mana pun.")
                            } else if (affectedMenuNames.isNotEmpty()) {
                                append("Dipakai di resep: ${affectedMenuNames.joinToString(", ")}. Disarankan Arsipkan agar riwayat aman.")
                            } else {
                                append("Disarankan Arsipkan atau hapus permanen akan melepasnya dari Default Cup & menghitung ulang HPP semua menu.")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    CrimsonPillButton(
                        text = "Arsipkan (Disarankan)",
                        icon = Icons.Rounded.Archive,
                        onClick = {
                            viewModel.deleteOrArchiveIngredient(ing.id, archiveOnly = true, detachFromRecipes = false)
                            deleteConfirmTarget = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            viewModel.deleteOrArchiveIngredient(ing.id, archiveOnly = false, detachFromRecipes = true)
                            deleteConfirmTarget = null
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = BrandColors.Danger)
                        Spacer(Modifier.width(6.dp))
                        Text("Hapus Permanen & Lepas Resep", color = BrandColors.Danger)
                    }
                }
            }
        }

        // PriceUpdateSheet
        AppSheet(
            visible = priceImpacts.isNotEmpty(),
            onDismiss = { viewModel.clearPriceImpacts() },
            title = "Dampak Perubahan Harga Bahan",
            subtitle = "HPP & margin menu terkait telah diperbarui otomatis",
            onRegisterOverlay = onRegisterOverlay
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                priceImpacts.forEach { impact ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(impact.menuName, color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "HPP ${Formatters.formatRupiah(impact.oldHpp)} → ${Formatters.formatRupiah(impact.newHpp)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (impact.hppDelta > 0) BrandColors.WarningSoft else BrandColors.SuccessSoft
                        )
                    }
                    HorizontalDivider(color = tokens.dividerColor)
                }
                CrimsonPillButton(
                    text = "Mengerti",
                    onClick = { viewModel.clearPriceImpacts() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        DefaultCupSheet(
            visible = showDefaultCupSheet,
            ingredients = ingredients,
            defaultItems = defaultRecipeItems,
            onDismiss = { showDefaultCupSheet = false },
            onSaveItem = { ingId, qty -> viewModel.saveDefaultRecipeItem(ingId, qty) },
            onToggleItem = { item, active -> viewModel.toggleDefaultRecipeItem(item, active) },
            onDeleteItem = { id -> viewModel.deleteDefaultRecipeItem(id) },
            onRegisterOverlay = onRegisterOverlay
        )
    }
}
