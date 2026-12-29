package com.aistudio.nescoffee.kasirpos.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuPromoGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoType
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LocalLiquidGlassTokens
import com.aistudio.nescoffee.kasirpos.ui.theme.liquidGlassSurface
import com.aistudio.nescoffee.kasirpos.ui.viewmodel.ManageViewModel

@Composable
fun ManagePromoGroupsSheet(
    visible: Boolean,
    promoGroups: List<PromoGroupEntity>,
    menuPromoGroups: List<MenuPromoGroupEntity>,
    promos: List<PromoEntity>,
    viewModel: ManageViewModel,
    onDismiss: () -> Unit,
    onRegisterOverlay: (Boolean) -> Unit,
    onGroupDeleted: ((Long) -> Unit)? = null
) {
    val tokens = LocalLiquidGlassTokens.current
    var newName by remember { mutableStateOf("") }
    var addErr by remember { mutableStateOf<String?>(null) }
    var editingGroup by remember { mutableStateOf<PromoGroupEntity?>(null) }
    var deletingGroup by remember { mutableStateOf<PromoGroupEntity?>(null) }

    val menuCountByGroup = remember(menuPromoGroups) {
        menuPromoGroups.groupingBy { it.promoGroupId }.eachCount()
    }

    AppSheet(
        visible = visible,
        onDismiss = {
            addErr = null
            onDismiss()
        },
        title = "Kelola Grup Promo",
        subtitle = "Tambah, ubah nama, atau hapus grup Beli X Gratis Y",
        onRegisterOverlay = onRegisterOverlay
    ) {
        Column(
            modifier = Modifier
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it; addErr = null },
                    label = { RequiredLabel("Nama grup baru") },
                    isError = addErr != null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                CrimsonPillButton(
                    text = "Tambah",
                    onClick = {
                        viewModel.savePromoGroup(
                            name = newName,
                            onSaved = {
                                newName = ""
                                addErr = null
                            },
                            onError = { err -> addErr = err }
                        )
                    }
                )
            }
            FieldErrorText(addErr)

            if (promoGroups.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.LocalOffer,
                    message = "Belum ada grup promo. Tambahkan grup seperti Kopi Susu atau Snack."
                )
            } else {
                promoGroups.forEach { pg ->
                    val count = menuCountByGroup[pg.id] ?: 0
                    val affectedPromos = promos.filter {
                        it.type == PromoType.BUY_X_GET_Y &&
                            (it.buyPromoGroupId == pg.id || it.freePromoGroupId == pg.id)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(cornerRadius = 16.dp)
                            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                pg.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.textPrimary
                            )
                            Text(
                                "$count menu • ${affectedPromos.size} promo Beli X Gratis Y",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary
                            )
                        }
                        IconButton(onClick = { editingGroup = pg }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit nama grup", tint = tokens.textPrimary)
                        }
                        IconButton(onClick = { deletingGroup = pg }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus grup", tint = BrandColors.Danger)
                        }
                    }
                }
            }
        }
    }

    editingGroup?.let { grp ->
        var editName by remember(grp.id) { mutableStateOf(grp.name) }
        var editErr by remember(grp.id) { mutableStateOf<String?>(null) }
        AppDialog(
            visible = true,
            onDismiss = { editingGroup = null },
            title = "Edit Nama Grup Promo",
            onRegisterOverlay = onRegisterOverlay
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it; editErr = null },
                    label = { RequiredLabel("Nama grup promo") },
                    isError = editErr != null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FieldErrorText(editErr)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { editingGroup = null },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Batal") }
                    CrimsonPillButton(
                        text = "Simpan",
                        onClick = {
                            viewModel.renamePromoGroup(
                                id = grp.id,
                                newName = editName,
                                onSuccess = { editingGroup = null },
                                onError = { err -> editErr = err }
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    deletingGroup?.let { grp ->
        val affected = promos.filter {
            it.type == PromoType.BUY_X_GET_Y &&
                (it.buyPromoGroupId == grp.id || it.freePromoGroupId == grp.id)
        }
        AppDialog(
            visible = true,
            onDismiss = { deletingGroup = null },
            title = "Hapus Grup \"${grp.name}\"?",
            onRegisterOverlay = onRegisterOverlay
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Grup ini akan dilepas dari semua menu yang memakainya.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
                if (affected.isNotEmpty()) {
                    Text(
                        "Promo Beli X Gratis Y yang akan otomatis DINONAKTIFKAN (${affected.size}):",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = BrandColors.WarningSoft
                    )
                    affected.forEach { p ->
                        Text("• ${p.name}", style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { deletingGroup = null },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Batal") }
                    CrimsonPillButton(
                        text = "Hapus Grup",
                        onClick = {
                            val delId = grp.id
                            deletingGroup = null
                            viewModel.deletePromoGroupSafely(delId) {
                                onGroupDeleted?.invoke(delId)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
