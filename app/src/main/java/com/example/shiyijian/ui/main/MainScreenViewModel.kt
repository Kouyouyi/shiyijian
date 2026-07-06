package com.example.shiyijian.ui.main

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.shiyijian.data.CanvasLane
import com.example.shiyijian.data.CategoryCount
import com.example.shiyijian.data.ClothingItem
import com.example.shiyijian.data.FileWardrobeRepository
import com.example.shiyijian.data.PendingCameraImage
import com.example.shiyijian.data.StorageLocationTag
import com.example.shiyijian.data.WardrobeCategory
import com.example.shiyijian.data.WardrobeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class WardrobeScreenMode {
  CLOSET,
  CANVAS,
}

enum class PurchaseDateFilterMode {
  ALL,
  BETWEEN,
  BEFORE,
  AFTER,
  EMPTY,
}

enum class StorageLocationFilterMode {
  ALL,
  EXACT,
  EMPTY,
}

data class PurchaseDateFilter(
  val mode: PurchaseDateFilterMode = PurchaseDateFilterMode.ALL,
  val startMillis: Long? = null,
  val endMillis: Long? = null,
)

data class StorageLocationFilter(
  val mode: StorageLocationFilterMode = StorageLocationFilterMode.ALL,
  val location: String = "",
)

data class WardrobeUiState(
  val items: List<ClothingItem> = emptyList(),
  val dateFilteredItems: List<ClothingItem> = emptyList(),
  val categories: List<WardrobeCategory> = emptyList(),
  val canvasLanes: List<CanvasLane> = emptyList(),
  val storageLocationTags: List<StorageLocationTag> = emptyList(),
  val totalCount: Int = 0,
  val selectedCategoryId: String? = null,
  val categoryCounts: List<CategoryCount> = emptyList(),
  val screenMode: WardrobeScreenMode = WardrobeScreenMode.CLOSET,
  val purchaseDateFilter: PurchaseDateFilter = PurchaseDateFilter(),
  val storageLocationFilter: StorageLocationFilter = StorageLocationFilter(),
  val defaultPurchaseDateMillis: Long? = null,
  val isBusy: Boolean = false,
  val message: String? = null,
)

private data class WardrobeSnapshot(
  val items: List<ClothingItem>,
  val categories: List<WardrobeCategory>,
  val canvasLanes: List<CanvasLane>,
  val storageLocationTags: List<StorageLocationTag>,
  val defaultPurchaseDateMillis: Long?,
)

private data class WorkState(
  val isBusy: Boolean,
  val message: String?,
)

class MainScreenViewModel(
  private val repository: WardrobeRepository,
) : ViewModel() {
  private val selectedCategoryId = MutableStateFlow<String?>(null)
  private val screenMode = MutableStateFlow(WardrobeScreenMode.CLOSET)
  private val purchaseDateFilter = MutableStateFlow(PurchaseDateFilter())
  private val storageLocationFilter = MutableStateFlow(StorageLocationFilter())
  private val isBusy = MutableStateFlow(false)
  private val message = MutableStateFlow<String?>(null)

  private val wardrobeSnapshot =
    combine(repository.items, repository.categories, repository.canvasLanes, repository.storageLocationTags, repository.settings) {
        items,
        categories,
        canvasLanes,
        storageLocationTags,
        settings,
      ->
      WardrobeSnapshot(
        items = items,
        categories = categories,
        canvasLanes = canvasLanes,
        storageLocationTags = storageLocationTags,
        defaultPurchaseDateMillis = settings.defaultPurchaseDateMillis,
      )
    }

  private val workState =
    combine(isBusy, message) { busy, currentMessage ->
      WorkState(isBusy = busy, message = currentMessage)
    }

  private val filterState =
    combine(purchaseDateFilter, storageLocationFilter) { dateFilter, locationFilter ->
      dateFilter to locationFilter
    }

  val uiState: StateFlow<WardrobeUiState> =
    combine(wardrobeSnapshot, selectedCategoryId, screenMode, filterState, workState) {
        snapshot,
        selected,
        mode,
        filters,
        work,
      ->
      val (dateFilter, locationFilter) = filters
      val items = snapshot.items
      val categories = snapshot.categories
      val validSelected = selected?.takeIf { categoryId -> categories.any { it.id == categoryId } }
      val dateFilteredItems = items.filter { dateFilter.matches(it) && locationFilter.matches(it) }
      val filteredItems = validSelected?.let { categoryId -> dateFilteredItems.filter { it.categoryId == categoryId } } ?: dateFilteredItems
      val visibleCanvasLanes = orderedCanvasLanes(snapshot.canvasLanes, categories, dateFilteredItems)
      WardrobeUiState(
        items = filteredItems,
        dateFilteredItems = dateFilteredItems,
        categories = categories,
        canvasLanes = visibleCanvasLanes,
        storageLocationTags = snapshot.storageLocationTags,
        totalCount = items.size,
        selectedCategoryId = validSelected,
        categoryCounts = categories.map { category -> CategoryCount(category, items.count { it.categoryId == category.id }) },
        screenMode = mode,
        purchaseDateFilter = dateFilter,
        storageLocationFilter = locationFilter,
        defaultPurchaseDateMillis = snapshot.defaultPurchaseDateMillis,
        isBusy = work.isBusy,
        message = work.message,
      )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WardrobeUiState())

  fun selectCategory(categoryId: String?) {
    selectedCategoryId.value = categoryId
  }

  fun selectScreenMode(mode: WardrobeScreenMode) {
    screenMode.value = mode
  }

  fun setPurchaseDateFilter(filter: PurchaseDateFilter) {
    purchaseDateFilter.value = filter.normalized()
  }

  fun setStorageLocationFilter(filter: StorageLocationFilter) {
    storageLocationFilter.value = filter.normalized()
  }

  fun addClothing(
    categoryId: String,
    imagePath: String,
    note: String,
    storageLocation: String,
    purchaseDateMillis: Long?,
  ) {
    if (categoryId.isBlank()) {
      message.value = "请先选择分类"
      return
    }
    viewModelScope.launch {
      repository.addItem(
        categoryId = categoryId,
        imagePath = imagePath,
        note = note,
        storageLocation = storageLocation,
        purchaseDateMillis = purchaseDateMillis,
      )
      message.value = "已保存"
    }
  }

  fun updateClothing(
    item: ClothingItem,
    categoryId: String,
    note: String,
    storageLocation: String,
    purchaseDateMillis: Long?,
  ) {
    if (categoryId.isBlank()) {
      message.value = "请先选择分类"
      return
    }
    viewModelScope.launch {
      repository.updateItem(
        id = item.id,
        categoryId = categoryId,
        note = note,
        storageLocation = storageLocation,
        purchaseDateMillis = purchaseDateMillis,
      )
      message.value = "已更新"
    }
  }

  fun updateClothingBatch(
    itemIds: List<String>,
    updateStorageLocation: Boolean,
    storageLocation: String,
    updatePurchaseDate: Boolean,
    purchaseDateMillis: Long?,
  ) {
    val cleanItemIds = itemIds.distinct()
    if (cleanItemIds.isEmpty()) {
      message.value = "请先选择衣服"
      return
    }
    if (!updateStorageLocation && !updatePurchaseDate) {
      message.value = "请选择要修改的信息"
      return
    }
    viewModelScope.launch {
      repository.updateItemsBatch(
        itemIds = cleanItemIds,
        updateStorageLocation = updateStorageLocation,
        storageLocation = storageLocation,
        updatePurchaseDate = updatePurchaseDate,
        purchaseDateMillis = purchaseDateMillis,
      )
      message.value = "已批量更新 ${cleanItemIds.size} 件衣服"
    }
  }

  fun deleteClothing(item: ClothingItem) {
    viewModelScope.launch {
      repository.deleteItem(item.id)
      message.value = "已删除"
    }
  }

  fun deleteClothingBatch(itemIds: List<String>) {
    val cleanItemIds = itemIds.distinct()
    if (cleanItemIds.isEmpty()) {
      message.value = "请先选择衣服"
      return
    }
    viewModelScope.launch {
      repository.deleteItems(cleanItemIds)
      message.value = "已删除 ${cleanItemIds.size} 件衣服"
    }
  }

  fun reorderClothingItems(itemIds: List<String>) {
    viewModelScope.launch {
      repository.reorderItems(itemIds)
    }
  }

  fun addCategory(name: String) {
    val cleanName = name.trim()
    if (cleanName.isBlank()) {
      message.value = "分类名称不能为空"
      return
    }
    viewModelScope.launch {
      val category = repository.addCategory(cleanName)
      message.value = if (category == null) "分类已存在" else "已添加分类"
    }
  }

  fun renameCategory(
    category: WardrobeCategory,
    name: String,
  ) {
    val cleanName = name.trim()
    if (cleanName.isBlank()) {
      message.value = "分类名称不能为空"
      return
    }
    viewModelScope.launch {
      val renamed = repository.renameCategory(category.id, cleanName)
      message.value = if (renamed) "已重命名分类" else "分类已存在"
    }
  }

  fun deleteCategory(category: WardrobeCategory) {
    viewModelScope.launch {
      val deleted = repository.deleteCategory(category.id)
      if (deleted) {
        if (selectedCategoryId.value == category.id) selectedCategoryId.value = null
        message.value = "已删除分类"
      } else {
        message.value = "至少保留一个分类"
      }
    }
  }

  fun deleteCategories(categories: List<WardrobeCategory>) {
    val categoryIds = categories.map { it.id }.distinct()
    if (categoryIds.isEmpty()) return
    viewModelScope.launch {
      var deletedCount = 0
      categoryIds.forEach { categoryId ->
        val deleted = repository.deleteCategory(categoryId)
        if (deleted) {
          if (selectedCategoryId.value == categoryId) selectedCategoryId.value = null
          deletedCount += 1
        }
      }
      message.value = if (deletedCount > 0) "已删除 $deletedCount 个分类" else "至少保留一个分类"
    }
  }

  fun reorderCategories(categoryIds: List<String>) {
    viewModelScope.launch {
      repository.reorderCategories(categoryIds)
    }
  }

  fun reorderCanvasLanes(categoryIds: List<String>) {
    viewModelScope.launch {
      repository.reorderCanvasLanes(categoryIds)
    }
  }

  fun addStorageLocationTag(name: String) {
    val cleanName = name.trim()
    if (cleanName.isBlank()) {
      message.value = "收纳位置不能为空"
      return
    }
    viewModelScope.launch {
      val tag = repository.addStorageLocationTag(cleanName)
      message.value = if (tag == null) "收纳位置标签已存在" else "已添加收纳位置标签"
    }
  }

  fun renameStorageLocationTag(
    tag: StorageLocationTag,
    name: String,
  ) {
    val cleanName = name.trim()
    if (cleanName.isBlank()) {
      message.value = "收纳位置不能为空"
      return
    }
    viewModelScope.launch {
      val renamed = repository.renameStorageLocationTag(tag.id, cleanName)
      message.value = if (renamed) "已重命名收纳位置" else "收纳位置已存在"
    }
  }

  fun deleteStorageLocationTag(tag: StorageLocationTag) {
    viewModelScope.launch {
      val deleted = repository.deleteStorageLocationTag(tag.id)
      message.value = if (deleted) "已删除收纳位置" else "收纳位置不存在"
    }
  }

  fun deleteStorageLocationTags(tags: List<StorageLocationTag>) {
    val tagIds = tags.map { it.id }.distinct()
    if (tagIds.isEmpty()) return
    viewModelScope.launch {
      var deletedCount = 0
      tagIds.forEach { tagId ->
        if (repository.deleteStorageLocationTag(tagId)) deletedCount += 1
      }
      message.value = if (deletedCount > 0) "已删除 $deletedCount 个收纳位置" else "收纳位置不存在"
    }
  }

  fun applyManagementChanges(
    categories: List<WardrobeCategory>,
    storageLocationTags: List<StorageLocationTag>,
  ) {
    val cleanCategories = categories.map { it.copy(name = it.name.trim()) }.filter { it.name.isNotBlank() }
    val cleanStorageLocationTags = storageLocationTags.map { it.copy(name = it.name.trim()) }.filter { it.name.isNotBlank() }
    if (cleanCategories.isEmpty()) {
      message.value = "至少保留一个分类"
      return
    }
    if (cleanCategories.map { it.name }.distinct().size != cleanCategories.size) {
      message.value = "分类已存在"
      return
    }
    if (cleanStorageLocationTags.map { it.name }.distinct().size != cleanStorageLocationTags.size) {
      message.value = "收纳位置已存在"
      return
    }
    viewModelScope.launch {
      repository.applyManagementChanges(cleanCategories, cleanStorageLocationTags)
      if (selectedCategoryId.value != null && cleanCategories.none { it.id == selectedCategoryId.value }) {
        selectedCategoryId.value = null
      }
      message.value = "设置已保存"
    }
  }

  fun setDefaultPurchaseDate(purchaseDateMillis: Long?) {
    viewModelScope.launch {
      repository.setDefaultPurchaseDate(purchaseDateMillis)
      message.value = "已设置默认购买时间"
    }
  }

  fun exportArchive(
    uri: Uri,
    onComplete: () -> Unit = {},
  ) {
    isBusy.value = true
    viewModelScope.launch {
      val result = runCatching { repository.exportArchive(uri) }
      isBusy.value = false
      message.value =
        result.fold(
          onSuccess = { "已导出 ${it.itemCount} 件衣服" },
          onFailure = { "导出失败" },
        )
      onComplete()
    }
  }

  fun importArchive(
    uri: Uri,
    onComplete: () -> Unit = {},
  ) {
    isBusy.value = true
    viewModelScope.launch {
      val result = runCatching { repository.importArchive(uri) }
      isBusy.value = false
      message.value =
        result.fold(
          onSuccess = { "已导入 ${it.itemCount} 件衣服" },
          onFailure = { "导入失败" },
        )
      onComplete()
    }
  }

  fun importImage(uri: Uri, onImported: (String?) -> Unit) {
    isBusy.value = true
    viewModelScope.launch {
      val result = runCatching { repository.importImage(uri) }
      isBusy.value = false
      if (result.isFailure) {
        message.value = "导入图片失败"
      }
      onImported(result.getOrNull())
    }
  }

  fun createCameraImage(): PendingCameraImage? =
    runCatching { repository.createCameraImage() }
      .onFailure { message.value = "无法创建拍照文件" }
      .getOrNull()

  fun discardImage(imagePath: String) {
    repository.deleteImage(imagePath)
  }

  fun saveImageToGallery(imagePath: String) {
    isBusy.value = true
    viewModelScope.launch {
      val result = runCatching { repository.saveImageToGallery(imagePath) }
      isBusy.value = false
      message.value = if (result.isSuccess) "已保存到相册" else "保存到相册失败"
    }
  }

  fun rotateImage(
    imagePath: String,
    degrees: Int,
    onComplete: (Boolean) -> Unit = {},
  ) {
    viewModelScope.launch {
      val result = runCatching { repository.rotateImage(imagePath, degrees) }
      message.value = if (result.isSuccess) "已旋转图片" else "旋转图片失败"
      onComplete(result.isSuccess)
    }
  }

  fun clearMessage() {
    message.value = null
  }

  companion object {
    val Factory = viewModelFactory {
      initializer {
        val application = checkNotNull(this[APPLICATION_KEY])
        MainScreenViewModel(FileWardrobeRepository(application))
      }
    }
  }
}

private fun PurchaseDateFilter.normalized(): PurchaseDateFilter =
  when (mode) {
    PurchaseDateFilterMode.ALL -> PurchaseDateFilter()
    PurchaseDateFilterMode.EMPTY -> copy(startMillis = null, endMillis = null)
    PurchaseDateFilterMode.BETWEEN -> {
      if (startMillis != null && endMillis != null && startMillis > endMillis) {
        copy(startMillis = endMillis, endMillis = startMillis)
      } else {
        this
      }
    }
    PurchaseDateFilterMode.BEFORE,
    PurchaseDateFilterMode.AFTER,
    -> this
  }

private fun PurchaseDateFilter.matches(item: ClothingItem): Boolean {
  val purchaseDate = item.purchaseDateMillis
  return when (mode) {
    PurchaseDateFilterMode.ALL -> true
    PurchaseDateFilterMode.EMPTY -> purchaseDate == null
    PurchaseDateFilterMode.BETWEEN -> purchaseDate != null && startMillis != null && endMillis != null && purchaseDate in startMillis..endMillis
    PurchaseDateFilterMode.BEFORE -> purchaseDate != null && endMillis != null && purchaseDate <= endMillis
    PurchaseDateFilterMode.AFTER -> purchaseDate != null && startMillis != null && purchaseDate >= startMillis
  }
}

private fun StorageLocationFilter.normalized(): StorageLocationFilter =
  when (mode) {
    StorageLocationFilterMode.ALL -> StorageLocationFilter()
    StorageLocationFilterMode.EMPTY -> copy(location = "")
    StorageLocationFilterMode.EXACT -> {
      val cleanLocation = location.trim()
      if (cleanLocation.isBlank()) StorageLocationFilter() else copy(location = cleanLocation)
    }
  }

private fun StorageLocationFilter.matches(item: ClothingItem): Boolean =
  when (mode) {
    StorageLocationFilterMode.ALL -> true
    StorageLocationFilterMode.EMPTY -> item.storageLocation.isBlank()
    StorageLocationFilterMode.EXACT -> item.storageLocation == location
  }

private fun orderedCanvasLanes(
  savedLanes: List<CanvasLane>,
  categories: List<WardrobeCategory>,
  items: List<ClothingItem>,
): List<CanvasLane> {
  val categoryIdsWithItems = items.map { it.categoryId }.toSet()
  val validCategoryIds = categories.map { it.id }.toSet()
  val savedVisibleLanes =
    savedLanes
      .filter { it.categoryId in categoryIdsWithItems && it.categoryId in validCategoryIds }
      .distinctBy { it.categoryId }
  val savedCategoryIds = savedVisibleLanes.map { it.categoryId }.toSet()
  val missingLanes =
    categories
      .filter { it.id in categoryIdsWithItems && it.id !in savedCategoryIds }
      .map { category ->
        CanvasLane(
          id = "lane_${category.id}",
          categoryId = category.id,
        )
      }
  return savedVisibleLanes + missingLanes
}
