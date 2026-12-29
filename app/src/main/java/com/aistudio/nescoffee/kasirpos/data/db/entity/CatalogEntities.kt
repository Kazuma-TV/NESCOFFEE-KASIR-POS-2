package com.aistudio.nescoffee.kasirpos.data.db.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "categories",
    indices = [Index(value = ["sortOrder"]), Index(value = ["name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sortOrder: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "menu_items",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["isActive", "sortOrder"]),
        Index(value = ["createdAt"])
    ]
)
data class MenuItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val categoryId: Long? = null,
    val name: String,
    val price: Long,
    val costEstimate: Long = 0L,
    val imagePath: String? = null,
    val description: String = "",
    val sortOrder: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "variant_groups",
    foreignKeys = [
        ForeignKey(
            entity = MenuItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["menuItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["menuItemId", "sortOrder"])]
)
data class VariantGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val menuItemId: Long,
    val name: String,
    val isRequired: Boolean = false,
    val maxSelect: Int = 1,
    val sortOrder: Int = 0
)

@Immutable
@Entity(
    tableName = "variant_options",
    foreignKeys = [
        ForeignKey(
            entity = VariantGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["groupId", "sortOrder"])]
)
data class VariantOptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val groupId: Long,
    val name: String,
    val priceDelta: Long = 0L,
    val costDelta: Long = 0L,
    val ingredientId: Long? = null,
    val ingredientQtyDelta: Double = 0.0,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)

@Immutable
@Entity(
    tableName = "ingredients",
    indices = [
        Index(value = ["name"], unique = true),
        Index(value = ["isActive"]),
        Index(value = ["createdAt"])
    ]
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val unit: String,
    val currentStock: Double = 0.0,
    val minStock: Double = 0.0,
    val unitCost: Long = 0L,
    val avgCostPerUnit: Double = 0.0,
    val lastPurchasePrice: Long = 0L,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

object RecipeOverrideMode {
    const val OVERRIDE = "OVERRIDE"
    const val ADD = "ADD"

    fun normalize(raw: String?): String = when (raw?.trim()?.uppercase()) {
        ADD -> ADD
        else -> OVERRIDE
    }
}

@Immutable
@Entity(
    tableName = "menu_recipe_items",
    foreignKeys = [
        ForeignKey(
            entity = MenuItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["menuItemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = IngredientEntity::class,
            parentColumns = ["id"],
            childColumns = ["ingredientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["menuItemId"]),
        Index(value = ["ingredientId"]),
        Index(value = ["menuItemId", "ingredientId", "variantOptionId"], unique = true)
    ]
)
data class MenuRecipeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val menuItemId: Long,
    val ingredientId: Long,
    val variantOptionId: Long? = null,
    val quantity: Double,
    val overrideMode: String = RecipeOverrideMode.OVERRIDE
)

@Immutable
@Entity(
    tableName = "default_recipe_items",
    foreignKeys = [
        ForeignKey(
            entity = IngredientEntity::class,
            parentColumns = ["id"],
            childColumns = ["ingredientId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["ingredientId"], unique = true),
        Index(value = ["isActive", "sortOrder"])
    ]
)
data class DefaultRecipeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ingredientId: Long,
    val quantity: Double,
    val isActive: Boolean = true,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "menu_default_recipe_exclusions",
    primaryKeys = ["menuItemId", "defaultRecipeItemId"],
    foreignKeys = [
        ForeignKey(
            entity = MenuItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["menuItemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = DefaultRecipeItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["defaultRecipeItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["defaultRecipeItemId"])]
)
data class MenuDefaultRecipeExclusionEntity(
    val menuItemId: Long,
    val defaultRecipeItemId: Long
)

@Immutable
@Entity(
    tableName = "promo_groups",
    indices = [Index(value = ["name"], unique = true)]
)
data class PromoGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "menu_promo_groups",
    primaryKeys = ["menuItemId", "promoGroupId"],
    foreignKeys = [
        ForeignKey(
            entity = MenuItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["menuItemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PromoGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["promoGroupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["promoGroupId"])]
)
data class MenuPromoGroupEntity(
    val menuItemId: Long,
    val promoGroupId: Long
)
