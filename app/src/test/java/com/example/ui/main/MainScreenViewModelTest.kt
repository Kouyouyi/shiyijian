package com.example.shiyijian.ui.main

import android.net.Uri
import com.example.shiyijian.data.CanvasLane
import com.example.shiyijian.data.ClothingItem
import com.example.shiyijian.data.PendingCameraImage
import com.example.shiyijian.data.StorageLocationTag
import com.example.shiyijian.data.WardrobeArchiveSummary
import com.example.shiyijian.data.WardrobeCategory
import com.example.shiyijian.data.WardrobeRepository
import com.example.shiyijian.data.WardrobeSettings
import com.example.shiyijian.data.defaultWardrobeCategories
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainScreenViewModelTest {
  @get:Rule val mainDispatcherRule = MainDispatcherRule()

  @Test
  fun defaultCategories_areFreshInstallSet() {
    val categories = defaultWardrobeCategories()

    assertEquals(listOf("top", "bottom", "shoes", "accessory"), categories.map { it.id })
    assertEquals(listOf("上衣", "下装", "鞋子", "配饰"), categories.map { it.name })
  }

  @Test
  fun selectedCategory_filtersItems() = runTest {
    val top = WardrobeCategory(id = "top", name = "上衣")
    val bottom = WardrobeCategory(id = "bottom", name = "下装")
    val repository =
      FakeWardrobeRepository(
        initialCategories = listOf(top, bottom),
        initialItems =
          listOf(
            ClothingItem(categoryId = top.id, imagePath = "/tmp/top.jpg"),
            ClothingItem(categoryId = bottom.id, imagePath = "/tmp/bottom.jpg"),
          ),
      )
    val viewModel = MainScreenViewModel(repository)

    viewModel.selectCategory(top.id)

    val state = viewModel.uiState.first { it.selectedCategoryId == top.id && it.totalCount == 2 }
    assertEquals(listOf(top.id), state.items.map { it.categoryId })
  }

  @Test
  fun addClothing_savesCategoryAndOptionalNoteWithoutName() = runTest {
    val category = WardrobeCategory(id = "coat", name = "外套")
    val repository = FakeWardrobeRepository(initialCategories = listOf(category))
    val viewModel = MainScreenViewModel(repository)

    viewModel.addClothing(
      categoryId = category.id,
      imagePath = "/tmp/jacket.jpg",
      note = " 蓝色 ",
      storageLocation = "衣柜左侧",
      purchaseDateMillis = null,
    )
    advanceUntilIdle()

    assertEquals(category.id, repository.items.value.single().categoryId)
    assertEquals("蓝色", repository.items.value.single().note)
    assertEquals("衣柜左侧", repository.items.value.single().storageLocation)
  }

  @Test
  fun canvasLanes_areAutomaticallyCreatedFromCategoriesWithItemsAndCanReorder() = runTest {
    val top = WardrobeCategory(id = "top", name = "上衣")
    val bottom = WardrobeCategory(id = "bottom", name = "下装")
    val repository =
      FakeWardrobeRepository(
        initialCategories = listOf(top, bottom),
        initialItems =
          listOf(
            ClothingItem(categoryId = top.id, imagePath = "/tmp/top.jpg"),
            ClothingItem(categoryId = bottom.id, imagePath = "/tmp/bottom.jpg"),
          ),
      )
    val viewModel = MainScreenViewModel(repository)

    var state = viewModel.uiState.first { it.canvasLanes.size == 2 }
    assertEquals(listOf(top.id, bottom.id), state.canvasLanes.map { it.categoryId })

    viewModel.reorderCanvasLanes(listOf(bottom.id, top.id))
    state = viewModel.uiState.first { it.canvasLanes.map { lane -> lane.categoryId } == listOf(bottom.id, top.id) }

    assertEquals(listOf(bottom.id, top.id), state.canvasLanes.map { it.categoryId })
  }

  @Test
  fun reorderClothingItems_updatesItemOrderWithinRepository() = runTest {
    val category = WardrobeCategory(id = "top", name = "上衣")
    val first = ClothingItem(id = "first", categoryId = category.id, imagePath = "/tmp/first.jpg")
    val second = ClothingItem(id = "second", categoryId = category.id, imagePath = "/tmp/second.jpg")
    val third = ClothingItem(id = "third", categoryId = category.id, imagePath = "/tmp/third.jpg")
    val repository = FakeWardrobeRepository(initialCategories = listOf(category), initialItems = listOf(first, second, third))
    val viewModel = MainScreenViewModel(repository)

    viewModel.reorderClothingItems(listOf(second.id, first.id, third.id))
    advanceUntilIdle()

    assertEquals(listOf(second.id, first.id, third.id), repository.items.value.map { it.id })
  }

  @Test
  fun updateClothingBatch_updatesOnlySelectedFieldsForSelectedItems() = runTest {
    val category = WardrobeCategory(id = "top", name = "上衣")
    val first =
      ClothingItem(
        id = "first",
        categoryId = category.id,
        imagePath = "/tmp/first.jpg",
        storageLocation = "衣柜",
        purchaseDateMillis = 1_000L,
      )
    val second =
      ClothingItem(
        id = "second",
        categoryId = category.id,
        imagePath = "/tmp/second.jpg",
        storageLocation = "抽屉",
        purchaseDateMillis = null,
      )
    val third =
      ClothingItem(
        id = "third",
        categoryId = category.id,
        imagePath = "/tmp/third.jpg",
        storageLocation = "鞋柜",
        purchaseDateMillis = 3_000L,
      )
    val repository = FakeWardrobeRepository(initialCategories = listOf(category), initialItems = listOf(first, second, third))
    val viewModel = MainScreenViewModel(repository)

    viewModel.updateClothingBatch(
      itemIds = listOf(first.id, second.id),
      updateStorageLocation = true,
      storageLocation = " 右侧衣柜 ",
      updatePurchaseDate = true,
      purchaseDateMillis = 2_000L,
    )
    advanceUntilIdle()

    assertEquals(listOf("右侧衣柜", "右侧衣柜", "鞋柜"), repository.items.value.map { it.storageLocation })
    assertEquals(listOf(2_000L, 2_000L, 3_000L), repository.items.value.map { it.purchaseDateMillis })
  }

  @Test
  fun deleteClothingBatch_removesSelectedItemsOnly() = runTest {
    val category = WardrobeCategory(id = "top", name = "上衣")
    val first = ClothingItem(id = "first", categoryId = category.id, imagePath = "/tmp/first.jpg")
    val second = ClothingItem(id = "second", categoryId = category.id, imagePath = "/tmp/second.jpg")
    val third = ClothingItem(id = "third", categoryId = category.id, imagePath = "/tmp/third.jpg")
    val repository = FakeWardrobeRepository(initialCategories = listOf(category), initialItems = listOf(first, second, third))
    val viewModel = MainScreenViewModel(repository)

    viewModel.deleteClothingBatch(listOf(first.id, third.id))
    advanceUntilIdle()

    assertEquals(listOf(second.id), repository.items.value.map { it.id })
  }

  @Test
  fun reorderCategories_updatesClosetOrderAndDefaultCanvasOrder() = runTest {
    val top = WardrobeCategory(id = "top", name = "上衣")
    val bottom = WardrobeCategory(id = "bottom", name = "下装")
    val shoes = WardrobeCategory(id = "shoes", name = "鞋子")
    val repository =
      FakeWardrobeRepository(
        initialCategories = listOf(top, bottom, shoes),
        initialItems =
          listOf(
            ClothingItem(categoryId = top.id, imagePath = "/tmp/top.jpg"),
            ClothingItem(categoryId = bottom.id, imagePath = "/tmp/bottom.jpg"),
          ),
      )
    val viewModel = MainScreenViewModel(repository)

    viewModel.reorderCategories(listOf(bottom.id, top.id, shoes.id))
    advanceUntilIdle()

    val state = viewModel.uiState.first { it.categories.map { category -> category.id } == listOf(bottom.id, top.id, shoes.id) }
    assertEquals(listOf(bottom.id, top.id, shoes.id), state.categories.map { it.id })
    assertEquals(listOf(bottom.id, top.id), state.canvasLanes.map { it.categoryId })
  }

  @Test
  fun applyManagementChanges_savesDraftCategoriesAndStorageLocations() = runTest {
    val top = WardrobeCategory(id = "top", name = "上衣")
    val bottom = WardrobeCategory(id = "bottom", name = "下装")
    val left = StorageLocationTag(id = "left", name = "衣柜左侧")
    val right = StorageLocationTag(id = "right", name = "衣柜右侧")
    val accessory = WardrobeCategory(id = "accessory", name = "配饰")
    val repository =
      FakeWardrobeRepository(
        initialCategories = listOf(top, bottom),
        initialStorageLocationTags = listOf(left, right),
        initialItems =
          listOf(
            ClothingItem(id = "a", categoryId = bottom.id, imagePath = "/tmp/a.jpg", storageLocation = left.name),
            ClothingItem(id = "b", categoryId = top.id, imagePath = "/tmp/b.jpg", storageLocation = right.name),
          ),
      )
    val viewModel = MainScreenViewModel(repository)

    viewModel.applyManagementChanges(
      categories = listOf(accessory, top.copy(name = "上装")),
      storageLocationTags = listOf(left.copy(name = "衣柜上层")),
    )
    advanceUntilIdle()

    assertEquals(listOf("配饰", "上装"), repository.categories.value.map { it.name })
    assertEquals(listOf("衣柜上层"), repository.storageLocationTags.value.map { it.name })
    assertEquals(listOf(accessory.id, top.id), repository.categories.value.map { it.id })
    assertEquals(listOf(accessory.id, top.id), repository.items.value.map { it.categoryId })
    assertEquals(listOf("衣柜上层", ""), repository.items.value.map { it.storageLocation })
  }

  @Test
  fun purchaseDateFilter_betweenFiltersItems() = runTest {
    val category = WardrobeCategory(id = "top", name = "上衣")
    val repository =
      FakeWardrobeRepository(
        initialCategories = listOf(category),
        initialItems =
          listOf(
            ClothingItem(categoryId = category.id, imagePath = "/tmp/old.jpg", purchaseDateMillis = 1_000L),
            ClothingItem(categoryId = category.id, imagePath = "/tmp/new.jpg", purchaseDateMillis = 3_000L),
            ClothingItem(categoryId = category.id, imagePath = "/tmp/empty.jpg", purchaseDateMillis = null),
          ),
      )
    val viewModel = MainScreenViewModel(repository)

    viewModel.setPurchaseDateFilter(
      PurchaseDateFilter(
        mode = PurchaseDateFilterMode.BETWEEN,
        startMillis = 2_000L,
        endMillis = 4_000L,
      ),
    )

    val state = viewModel.uiState.first { it.purchaseDateFilter.mode == PurchaseDateFilterMode.BETWEEN }
    assertEquals(listOf("/tmp/new.jpg"), state.items.map { it.imagePath })
  }

  @Test
  fun storageLocationFilter_exactFiltersItems() = runTest {
    val category = WardrobeCategory(id = "top", name = "上衣")
    val repository =
      FakeWardrobeRepository(
        initialCategories = listOf(category),
        initialItems =
          listOf(
            ClothingItem(categoryId = category.id, imagePath = "/tmp/left.jpg", storageLocation = "左侧衣柜"),
            ClothingItem(categoryId = category.id, imagePath = "/tmp/right.jpg", storageLocation = "右侧衣柜"),
            ClothingItem(categoryId = category.id, imagePath = "/tmp/empty.jpg", storageLocation = ""),
          ),
      )
    val viewModel = MainScreenViewModel(repository)

    viewModel.setStorageLocationFilter(StorageLocationFilter(mode = StorageLocationFilterMode.EXACT, location = "右侧衣柜"))

    val state = viewModel.uiState.first { it.storageLocationFilter.mode == StorageLocationFilterMode.EXACT }
    assertEquals(listOf("/tmp/right.jpg"), state.items.map { it.imagePath })
  }

  @Test
  fun storageLocationFilter_emptyFiltersBlankItems() = runTest {
    val category = WardrobeCategory(id = "top", name = "上衣")
    val repository =
      FakeWardrobeRepository(
        initialCategories = listOf(category),
        initialItems =
          listOf(
            ClothingItem(categoryId = category.id, imagePath = "/tmp/left.jpg", storageLocation = "左侧衣柜"),
            ClothingItem(categoryId = category.id, imagePath = "/tmp/empty.jpg", storageLocation = ""),
          ),
      )
    val viewModel = MainScreenViewModel(repository)

    viewModel.setStorageLocationFilter(StorageLocationFilter(mode = StorageLocationFilterMode.EMPTY))

    val state = viewModel.uiState.first { it.storageLocationFilter.mode == StorageLocationFilterMode.EMPTY }
    assertEquals(listOf("/tmp/empty.jpg"), state.items.map { it.imagePath })
  }

  @Test
  fun setDefaultPurchaseDate_updatesUiState() = runTest {
    val repository = FakeWardrobeRepository()
    val viewModel = MainScreenViewModel(repository)

    viewModel.setDefaultPurchaseDate(2_026_070_500L)

    val state = viewModel.uiState.first { it.defaultPurchaseDateMillis == 2_026_070_500L }
    assertEquals(2_026_070_500L, state.defaultPurchaseDateMillis)
  }

  @Test
  fun deleteSelectedCategory_clearsFilterAndReassignsItems() = runTest {
    val top = WardrobeCategory(id = "top", name = "上衣")
    val bottom = WardrobeCategory(id = "bottom", name = "下装")
    val repository =
      FakeWardrobeRepository(
        initialCategories = listOf(top, bottom),
        initialItems = listOf(ClothingItem(categoryId = bottom.id, imagePath = "/tmp/bottom.jpg")),
      )
    val viewModel = MainScreenViewModel(repository)

    viewModel.selectCategory(bottom.id)
    viewModel.deleteCategory(bottom)
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertNull(state.selectedCategoryId)
    assertEquals(listOf(top.id), repository.items.value.map { it.categoryId })
  }

  @Test
  fun renameStorageLocationTag_updatesTagAndMatchingItems() = runTest {
    val category = WardrobeCategory(id = "top", name = "上衣")
    val tag = StorageLocationTag(id = "left", name = "衣柜左侧")
    val repository =
      FakeWardrobeRepository(
        initialCategories = listOf(category),
        initialStorageLocationTags = listOf(tag),
        initialItems =
          listOf(
            ClothingItem(categoryId = category.id, imagePath = "/tmp/a.jpg", storageLocation = "衣柜左侧"),
            ClothingItem(categoryId = category.id, imagePath = "/tmp/b.jpg", storageLocation = "抽屉"),
          ),
      )
    val viewModel = MainScreenViewModel(repository)

    viewModel.renameStorageLocationTag(tag, "衣柜右侧")
    advanceUntilIdle()

    assertEquals(listOf("衣柜右侧"), repository.storageLocationTags.value.map { it.name })
    assertEquals(listOf("衣柜右侧", "抽屉"), repository.items.value.map { it.storageLocation })
  }

  @Test
  fun deleteStorageLocationTag_clearsMatchingItems() = runTest {
    val category = WardrobeCategory(id = "top", name = "上衣")
    val tag = StorageLocationTag(id = "left", name = "衣柜左侧")
    val repository =
      FakeWardrobeRepository(
        initialCategories = listOf(category),
        initialStorageLocationTags = listOf(tag),
        initialItems =
          listOf(
            ClothingItem(categoryId = category.id, imagePath = "/tmp/a.jpg", storageLocation = "衣柜左侧"),
            ClothingItem(categoryId = category.id, imagePath = "/tmp/b.jpg", storageLocation = "抽屉"),
          ),
      )
    val viewModel = MainScreenViewModel(repository)

    viewModel.deleteStorageLocationTag(tag)
    advanceUntilIdle()

    assertEquals(emptyList<String>(), repository.storageLocationTags.value.map { it.name })
    assertEquals(listOf("", "抽屉"), repository.items.value.map { it.storageLocation })
  }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
  private val testDispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {
  override fun starting(description: Description) {
    Dispatchers.setMain(testDispatcher)
  }

  override fun finished(description: Description) {
    Dispatchers.resetMain()
  }
}

private class FakeWardrobeRepository(
  initialItems: List<ClothingItem> = emptyList(),
  initialCategories: List<WardrobeCategory> = listOf(WardrobeCategory(id = "other", name = "其他")),
  initialStorageLocationTags: List<StorageLocationTag> = emptyList(),
) : WardrobeRepository {
  private val backingItems = MutableStateFlow(initialItems)
  private val backingCategories = MutableStateFlow(initialCategories)
  private val backingCanvasLanes = MutableStateFlow<List<CanvasLane>>(emptyList())
  private val backingStorageLocationTags = MutableStateFlow(initialStorageLocationTags)
  private val backingSettings = MutableStateFlow(WardrobeSettings())

  override val items: StateFlow<List<ClothingItem>> = backingItems
  override val categories: StateFlow<List<WardrobeCategory>> = backingCategories
  override val canvasLanes: StateFlow<List<CanvasLane>> = backingCanvasLanes
  override val storageLocationTags: StateFlow<List<StorageLocationTag>> = backingStorageLocationTags
  override val settings: StateFlow<WardrobeSettings> = backingSettings

  override suspend fun addItem(
    categoryId: String,
    imagePath: String,
    note: String,
    storageLocation: String,
    purchaseDateMillis: Long?,
  ) {
    backingItems.value =
      listOf(
        ClothingItem(
          categoryId = categoryId,
          imagePath = imagePath,
          note = note.trim(),
          storageLocation = storageLocation.trim(),
          purchaseDateMillis = purchaseDateMillis,
        ),
      ) + backingItems.value
  }

  override suspend fun updateItem(
    id: String,
    categoryId: String,
    note: String,
    storageLocation: String,
    purchaseDateMillis: Long?,
  ) {
    backingItems.value =
      backingItems.value.map { item ->
        if (item.id == id) {
          item.copy(
            categoryId = categoryId,
            note = note.trim(),
            storageLocation = storageLocation.trim(),
            purchaseDateMillis = purchaseDateMillis,
          )
        } else {
          item
        }
      }
  }

  override suspend fun updateItemsBatch(
    itemIds: List<String>,
    updateStorageLocation: Boolean,
    storageLocation: String,
    updatePurchaseDate: Boolean,
    purchaseDateMillis: Long?,
  ) {
    val targetIds = itemIds.distinct().toSet()
    val cleanStorageLocation = storageLocation.trim()
    backingItems.value =
      backingItems.value.map { item ->
        if (item.id !in targetIds) {
          item
        } else {
          item.copy(
            storageLocation = if (updateStorageLocation) cleanStorageLocation else item.storageLocation,
            purchaseDateMillis = if (updatePurchaseDate) purchaseDateMillis else item.purchaseDateMillis,
          )
        }
      }
  }

  override suspend fun deleteItem(id: String) {
    backingItems.value = backingItems.value.filterNot { it.id == id }
  }

  override suspend fun deleteItems(ids: List<String>) {
    val targetIds = ids.distinct().toSet()
    backingItems.value = backingItems.value.filterNot { it.id in targetIds }
  }

  override suspend fun reorderItems(itemIds: List<String>) {
    val itemById = backingItems.value.associateBy { it.id }
    val reorderedItems = itemIds.distinct().mapNotNull { itemById[it] }
    val reorderedIds = reorderedItems.map { it.id }.toSet()
    var reorderedIndex = 0
    backingItems.value =
      backingItems.value.map { item ->
        if (item.id in reorderedIds) reorderedItems[reorderedIndex++] else item
      }
  }

  override suspend fun addCategory(name: String): WardrobeCategory? {
    if (backingCategories.value.any { it.name == name.trim() }) return null
    val category = WardrobeCategory(name = name.trim())
    backingCategories.value = backingCategories.value + category
    return category
  }

  override suspend fun renameCategory(
    id: String,
    name: String,
  ): Boolean {
    if (backingCategories.value.any { it.id != id && it.name == name.trim() }) return false
    backingCategories.value =
      backingCategories.value.map { category ->
        if (category.id == id) category.copy(name = name.trim()) else category
      }
    return true
  }

  override suspend fun deleteCategory(id: String): Boolean {
    if (backingCategories.value.size <= 1) return false
    val nextCategories = backingCategories.value.filterNot { it.id == id }
    val fallbackId = nextCategories.first().id
    backingCategories.value = nextCategories
    backingItems.value =
      backingItems.value.map { item ->
        if (item.categoryId == id) item.copy(categoryId = fallbackId) else item
      }
    return true
  }

  override suspend fun reorderCategories(categoryIds: List<String>) {
    val categoryById = backingCategories.value.associateBy { it.id }
    val reorderedCategories = categoryIds.distinct().mapNotNull { categoryById[it] }
    val reorderedIds = reorderedCategories.map { it.id }.toSet()
    var reorderedIndex = 0
    backingCategories.value =
      backingCategories.value.map { category ->
        if (category.id in reorderedIds) reorderedCategories[reorderedIndex++] else category
      }
  }

  override suspend fun applyManagementChanges(
    categories: List<WardrobeCategory>,
    storageLocationTags: List<StorageLocationTag>,
  ) {
    val nextCategories = categories.map { it.copy(name = it.name.trim()) }
    val nextStorageLocationTags = storageLocationTags.map { it.copy(name = it.name.trim()) }
    val validCategoryIds = nextCategories.map { it.id }.toSet()
    val fallbackCategoryId = nextCategories.first().id
    val oldTagsById = backingStorageLocationTags.value.associateBy { it.id }
    val deletedTagNames =
      backingStorageLocationTags.value
        .filter { tag -> nextStorageLocationTags.none { it.id == tag.id } }
        .map { it.name }
        .toSet()
    val renamedTagsByOldName =
      nextStorageLocationTags.mapNotNull { tag ->
        val oldTag = oldTagsById[tag.id]
        if (oldTag != null && oldTag.name != tag.name) oldTag.name to tag.name else null
      }.toMap()
    backingCategories.value = nextCategories
    backingStorageLocationTags.value = nextStorageLocationTags
    backingItems.value =
      backingItems.value.map { item ->
        item.copy(
          categoryId = if (item.categoryId in validCategoryIds) item.categoryId else fallbackCategoryId,
          storageLocation =
            when {
              item.storageLocation in deletedTagNames -> ""
              item.storageLocation in renamedTagsByOldName -> renamedTagsByOldName.getValue(item.storageLocation)
              else -> item.storageLocation
            },
        )
      }
  }

  override suspend fun reorderCanvasLanes(categoryIds: List<String>) {
    backingCanvasLanes.value = categoryIds.map { CanvasLane(id = "lane_$it", categoryId = it) }
  }

  override suspend fun addStorageLocationTag(name: String): StorageLocationTag? {
    val cleanName = name.trim()
    if (cleanName.isBlank() || backingStorageLocationTags.value.any { it.name == cleanName }) return null
    val tag = StorageLocationTag(name = cleanName)
    backingStorageLocationTags.value = backingStorageLocationTags.value + tag
    return tag
  }

  override suspend fun renameStorageLocationTag(
    id: String,
    name: String,
  ): Boolean {
    val cleanName = name.trim()
    val target = backingStorageLocationTags.value.firstOrNull { it.id == id } ?: return false
    if (cleanName.isBlank() || backingStorageLocationTags.value.any { it.id != id && it.name == cleanName }) return false
    if (target.name == cleanName) return false
    backingStorageLocationTags.value =
      backingStorageLocationTags.value.map { tag ->
        if (tag.id == id) tag.copy(name = cleanName) else tag
      }
    backingItems.value =
      backingItems.value.map { item ->
        if (item.storageLocation == target.name) item.copy(storageLocation = cleanName) else item
      }
    return true
  }

  override suspend fun deleteStorageLocationTag(id: String): Boolean {
    val target = backingStorageLocationTags.value.firstOrNull { it.id == id } ?: return false
    backingStorageLocationTags.value = backingStorageLocationTags.value.filterNot { it.id == id }
    backingItems.value =
      backingItems.value.map { item ->
        if (item.storageLocation == target.name) item.copy(storageLocation = "") else item
      }
    return true
  }

  override suspend fun setDefaultPurchaseDate(purchaseDateMillis: Long?) {
    backingSettings.value = WardrobeSettings(defaultPurchaseDateMillis = purchaseDateMillis)
  }

  override suspend fun exportArchive(uri: Uri): WardrobeArchiveSummary =
    WardrobeArchiveSummary(
      categoryCount = backingCategories.value.size,
      itemCount = backingItems.value.size,
      canvasLaneCount = backingCanvasLanes.value.size,
      storageLocationTagCount = backingStorageLocationTags.value.size,
    )

  override suspend fun importArchive(uri: Uri): WardrobeArchiveSummary =
    WardrobeArchiveSummary(categoryCount = 0, itemCount = 0, canvasLaneCount = 0)

  override suspend fun importImage(uri: Uri): String = uri.toString()

  override suspend fun rotateImage(
    imagePath: String,
    degrees: Int,
  ) = Unit

  override suspend fun saveImageToGallery(imagePath: String): Uri = Uri.EMPTY

  override fun createCameraImage(): PendingCameraImage = PendingCameraImage(Uri.EMPTY, "/tmp/camera.jpg")

  override fun deleteImage(imagePath: String) = Unit
}
