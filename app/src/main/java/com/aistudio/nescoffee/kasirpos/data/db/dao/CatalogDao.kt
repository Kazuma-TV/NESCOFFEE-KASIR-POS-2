package com.aistudio.nescoffee.kasirpos.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aistudio.nescoffee.kasirpos.data.db.entity.CategoryEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.DefaultRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.IngredientEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuDefaultRecipeExclusionEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuPromoGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllCategories(): List<CategoryEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity): Long
    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("SELECT * FROM menu_items ORDER BY sortOrder ASC, name ASC")
    fun observeAllMenuItems(): Flow<List<MenuItemEntity>>
    @Query("SELECT * FROM menu_items WHERE isActive = 1 ORDER BY sortOrder ASC, name ASC")
    fun observeActiveMenuItems(): Flow<List<MenuItemEntity>>
    @Query("SELECT * FROM menu_items ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllMenuItems(): List<MenuItemEntity>
    @Query("SELECT * FROM menu_items WHERE id = :id LIMIT 1")
    suspend fun getMenuItemById(id: Long): MenuItemEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMenuItem(item: MenuItemEntity): Long
    @Update
    suspend fun updateMenuItem(item: MenuItemEntity)
    @Query("DELETE FROM menu_items WHERE id = :id")
    suspend fun deleteMenuItemById(id: Long)

    @Query("SELECT * FROM variant_groups ORDER BY menuItemId ASC, sortOrder ASC")
    fun observeAllVariantGroups(): Flow<List<VariantGroupEntity>>
    @Query("SELECT * FROM variant_groups WHERE menuItemId = :menuItemId ORDER BY sortOrder ASC")
    suspend fun getVariantGroupsForMenu(menuItemId: Long): List<VariantGroupEntity>
    @Query("SELECT * FROM variant_groups")
    suspend fun getAllVariantGroups(): List<VariantGroupEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVariantGroup(group: VariantGroupEntity): Long
    @Query("DELETE FROM variant_groups WHERE id = :id")
    suspend fun deleteVariantGroupById(id: Long)

    @Query("SELECT * FROM variant_options ORDER BY groupId ASC, sortOrder ASC")
    fun observeAllVariantOptions(): Flow<List<VariantOptionEntity>>
    @Query("SELECT * FROM variant_options WHERE groupId = :groupId ORDER BY sortOrder ASC")
    suspend fun getVariantOptionsForGroup(groupId: Long): List<VariantOptionEntity>
    @Query("SELECT * FROM variant_options")
    suspend fun getAllVariantOptions(): List<VariantOptionEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVariantOption(option: VariantOptionEntity): Long
    @Query("DELETE FROM variant_options WHERE id = :id")
    suspend fun deleteVariantOptionById(id: Long)

    @Query("SELECT * FROM ingredients ORDER BY name ASC")
    fun observeIngredients(): Flow<List<IngredientEntity>>
    @Query("SELECT COUNT(*) FROM ingredients WHERE isActive = 1 AND currentStock <= minStock")
    fun observeLowStockCount(): Flow<Int>
    @Query("SELECT * FROM ingredients ORDER BY name ASC")
    suspend fun getAllIngredients(): List<IngredientEntity>
    @Query("SELECT * FROM ingredients WHERE id = :id LIMIT 1")
    suspend fun getIngredientById(id: Long): IngredientEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIngredient(ingredient: IngredientEntity): Long
    @Update
    suspend fun updateIngredient(ingredient: IngredientEntity)
    @Query("DELETE FROM ingredients WHERE id = :id")
    suspend fun deleteIngredientById(id: Long)

    @Query("SELECT * FROM menu_recipe_items ORDER BY menuItemId ASC")
    fun observeAllRecipeItems(): Flow<List<MenuRecipeItemEntity>>
    @Query("SELECT * FROM menu_recipe_items WHERE menuItemId = :menuItemId")
    suspend fun getRecipesForMenu(menuItemId: Long): List<MenuRecipeItemEntity>
    @Query("SELECT * FROM menu_recipe_items")
    suspend fun getAllRecipeItems(): List<MenuRecipeItemEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipeItem(item: MenuRecipeItemEntity): Long
    @Query("DELETE FROM menu_recipe_items WHERE id = :id")
    suspend fun deleteRecipeItemById(id: Long)
    @Query("DELETE FROM menu_recipe_items WHERE menuItemId = :menuItemId")
    suspend fun deleteRecipesForMenu(menuItemId: Long)
    @Query("DELETE FROM menu_recipe_items WHERE ingredientId = :ingredientId")
    suspend fun deleteRecipesForIngredient(ingredientId: Long)
    @Query("UPDATE variant_options SET ingredientId = NULL, ingredientQtyDelta = 0.0 WHERE ingredientId = :ingredientId")
    suspend fun detachIngredientFromVariantOptions(ingredientId: Long)
    @Query("DELETE FROM variant_groups WHERE menuItemId = :menuItemId")
    suspend fun deleteVariantGroupsForMenu(menuItemId: Long)

    @Query("SELECT * FROM promo_groups ORDER BY sortOrder ASC, name ASC")
    fun observePromoGroups(): Flow<List<PromoGroupEntity>>
    @Query("SELECT * FROM promo_groups ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllPromoGroups(): List<PromoGroupEntity>
    @Query("SELECT * FROM promo_groups WHERE id = :id LIMIT 1")
    suspend fun getPromoGroupById(id: Long): PromoGroupEntity?
    @Query("SELECT * FROM promo_groups WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun getPromoGroupByNameIgnoreCase(name: String): PromoGroupEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPromoGroup(group: PromoGroupEntity): Long
    @Query("UPDATE promo_groups SET name = :name WHERE id = :id")
    suspend fun updatePromoGroupName(id: Long, name: String)
    @Query("DELETE FROM promo_groups WHERE id = :id")
    suspend fun deletePromoGroupById(id: Long)

    @Query("SELECT * FROM menu_promo_groups")
    fun observeAllMenuPromoGroups(): Flow<List<MenuPromoGroupEntity>>
    @Query("SELECT * FROM menu_promo_groups")
    suspend fun getAllMenuPromoGroups(): List<MenuPromoGroupEntity>
    @Query("SELECT promoGroupId FROM menu_promo_groups WHERE menuItemId = :menuItemId")
    suspend fun getPromoGroupIdsForMenu(menuItemId: Long): List<Long>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuPromoGroup(crossRef: MenuPromoGroupEntity)
    @Query("DELETE FROM menu_promo_groups WHERE menuItemId = :menuItemId")
    suspend fun deleteMenuPromoGroupsForMenu(menuItemId: Long)
    @Query("DELETE FROM menu_promo_groups WHERE promoGroupId = :promoGroupId")
    suspend fun deleteMenuPromoGroupsByGroupId(promoGroupId: Long)

    @Query("SELECT * FROM default_recipe_items ORDER BY sortOrder ASC, id ASC")
    fun observeDefaultRecipeItems(): Flow<List<DefaultRecipeItemEntity>>
    @Query("SELECT * FROM default_recipe_items ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllDefaultRecipeItems(): List<DefaultRecipeItemEntity>
    @Query("SELECT * FROM default_recipe_items WHERE id = :id LIMIT 1")
    suspend fun getDefaultRecipeItemById(id: Long): DefaultRecipeItemEntity?
    @Query("SELECT * FROM default_recipe_items WHERE ingredientId = :ingredientId LIMIT 1")
    suspend fun getDefaultRecipeItemByIngredient(ingredientId: Long): DefaultRecipeItemEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDefaultRecipeItem(item: DefaultRecipeItemEntity): Long
    @Query("DELETE FROM default_recipe_items WHERE id = :id")
    suspend fun deleteDefaultRecipeItemById(id: Long)

    @Query("SELECT * FROM menu_default_recipe_exclusions")
    fun observeAllMenuDefaultRecipeExclusions(): Flow<List<MenuDefaultRecipeExclusionEntity>>
    @Query("SELECT * FROM menu_default_recipe_exclusions")
    suspend fun getAllMenuDefaultRecipeExclusions(): List<MenuDefaultRecipeExclusionEntity>
    @Query("SELECT defaultRecipeItemId FROM menu_default_recipe_exclusions WHERE menuItemId = :menuItemId")
    suspend fun getExcludedDefaultRecipeIdsForMenu(menuItemId: Long): List<Long>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuDefaultRecipeExclusion(exclusion: MenuDefaultRecipeExclusionEntity)
    @Query("DELETE FROM menu_default_recipe_exclusions WHERE menuItemId = :menuItemId")
    suspend fun deleteDefaultRecipeExclusionsForMenu(menuItemId: Long)
    @Query("DELETE FROM menu_default_recipe_exclusions WHERE defaultRecipeItemId = :defaultRecipeItemId")
    suspend fun deleteExclusionsForDefaultRecipeItem(defaultRecipeItemId: Long)

    @Query("DELETE FROM categories")
    suspend fun clearCategories()
    @Query("DELETE FROM menu_items")
    suspend fun clearMenuItems()
    @Query("DELETE FROM variant_groups")
    suspend fun clearVariantGroups()
    @Query("DELETE FROM variant_options")
    suspend fun clearVariantOptions()
    @Query("DELETE FROM ingredients")
    suspend fun clearIngredients()
    @Query("DELETE FROM menu_recipe_items")
    suspend fun clearRecipeItems()
    @Query("DELETE FROM default_recipe_items")
    suspend fun clearDefaultRecipeItems()
    @Query("DELETE FROM menu_default_recipe_exclusions")
    suspend fun clearMenuDefaultRecipeExclusions()
    @Query("DELETE FROM promo_groups")
    suspend fun clearPromoGroups()
    @Query("DELETE FROM menu_promo_groups")
    suspend fun clearMenuPromoGroups()
}
