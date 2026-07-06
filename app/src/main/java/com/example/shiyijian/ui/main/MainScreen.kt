package com.example.shiyijian.ui.main

import android.Manifest
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.RotateLeft
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.content.ContextCompat
import com.example.shiyijian.data.CanvasLane
import com.example.shiyijian.data.CategoryCount
import com.example.shiyijian.data.ClothingItem
import com.example.shiyijian.data.StorageLocationTag
import com.example.shiyijian.data.WardrobeCategory
import com.example.shiyijian.data.defaultWardrobeCategories
import com.example.shiyijian.theme.ShiyijianTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CATEGORY_PAGE_SOURCE_CLOSET = "closet"
private const val CATEGORY_PAGE_SOURCE_CANVAS = "canvas"

@Composable
fun MainScreen(
  modifier: Modifier = Modifier,
  viewModel: MainScreenViewModel = viewModel(factory = MainScreenViewModel.Factory),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val activity = context as? Activity
  var showImageSourceDialog by rememberSaveable { mutableStateOf(false) }
  var showCategoryManager by rememberSaveable { mutableStateOf(false) }
  var showMigrationDialog by rememberSaveable { mutableStateOf(false) }
  var showPurchaseFilterDialog by rememberSaveable { mutableStateOf(false) }
  var showDefaultPurchaseDateDialog by rememberSaveable { mutableStateOf(false) }
  var showBatchEditDialog by rememberSaveable { mutableStateOf(false) }
  var editorImagePath by rememberSaveable { mutableStateOf<String?>(null) }
  var editorInitialCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
  var selectedItemId by rememberSaveable { mutableStateOf<String?>(null) }
  var pendingDeleteItemId by rememberSaveable { mutableStateOf<String?>(null) }
  var previewImagePath by rememberSaveable { mutableStateOf<String?>(null) }
  var pendingGallerySavePath by rememberSaveable { mutableStateOf<String?>(null) }
  var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }
  var categoryPageCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
  var categoryPageSource by rememberSaveable { mutableStateOf(CATEGORY_PAGE_SOURCE_CLOSET) }
  var categoryPageReorderMode by rememberSaveable { mutableStateOf(false) }
  var categoryPageSelectMode by rememberSaveable { mutableStateOf(false) }
  var selectedBatchItemIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
  var canvasTargetItemIds by remember { mutableStateOf(emptyMap<String, String>()) }
  var lastBackPressedAt by remember { mutableStateOf(0L) }

  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
      if (uri != null) viewModel.exportArchive(uri)
    }

  val importLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) viewModel.importArchive(uri)
    }

  val gallerySavePermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      val imagePath = pendingGallerySavePath
      pendingGallerySavePath = null
      if (granted && imagePath != null) {
        viewModel.saveImageToGallery(imagePath)
      } else {
        scope.launch { snackbarHostState.showSnackbar("没有相册写入权限") }
      }
    }

  val galleryLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        viewModel.importImage(uri) { importedPath ->
          if (importedPath != null) editorImagePath = importedPath
        }
      }
    }

  val cameraLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
      val imagePath = pendingCameraPath
      if (success && imagePath != null) {
        editorImagePath = imagePath
      } else if (imagePath != null) {
        viewModel.discardImage(imagePath)
      }
      pendingCameraPath = null
    }

  val startGallery: () -> Unit = {
    showImageSourceDialog = false
    editorInitialCategoryId =
      editorInitialCategoryId
        ?: categoryPageCategoryId
        ?: uiState.selectedCategoryId.takeIf { uiState.screenMode == WardrobeScreenMode.CLOSET }
    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
  }

  val startCamera: () -> Unit = {
    showImageSourceDialog = false
    editorInitialCategoryId =
      editorInitialCategoryId
        ?: categoryPageCategoryId
        ?: uiState.selectedCategoryId.takeIf { uiState.screenMode == WardrobeScreenMode.CLOSET }
    viewModel.createCameraImage()?.let { pending ->
      pendingCameraPath = pending.imagePath
      cameraLauncher.launch(pending.uri)
    }
  }

  val saveImageToGallery: (String) -> Unit = { imagePath ->
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
    ) {
      pendingGallerySavePath = imagePath
      gallerySavePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    } else {
      viewModel.saveImageToGallery(imagePath)
    }
  }

  LaunchedEffect(categoryPageCategoryId, categoryPageSource) {
    categoryPageReorderMode = false
    categoryPageSelectMode = false
    selectedBatchItemIds = emptyList()
    showBatchEditDialog = false
  }

  LaunchedEffect(uiState.message) {
    val message = uiState.message ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(message)
    viewModel.clearMessage()
  }

  BackHandler {
    when {
      previewImagePath != null -> previewImagePath = null
      pendingDeleteItemId != null -> pendingDeleteItemId = null
      selectedItemId != null -> selectedItemId = null
      editorImagePath != null -> {
        editorImagePath?.let(viewModel::discardImage)
        editorImagePath = null
        editorInitialCategoryId = null
      }
      showImageSourceDialog -> {
        showImageSourceDialog = false
        editorInitialCategoryId = null
      }
      showBatchEditDialog -> showBatchEditDialog = false
      showDefaultPurchaseDateDialog -> showDefaultPurchaseDateDialog = false
      showPurchaseFilterDialog -> showPurchaseFilterDialog = false
      showCategoryManager -> showCategoryManager = false
      showMigrationDialog -> showMigrationDialog = false
      categoryPageSelectMode -> {
        categoryPageSelectMode = false
        selectedBatchItemIds = emptyList()
      }
      categoryPageReorderMode -> categoryPageReorderMode = false
      categoryPageCategoryId != null -> {
        categoryPageCategoryId = null
        categoryPageReorderMode = false
        categoryPageSelectMode = false
        selectedBatchItemIds = emptyList()
      }
      uiState.screenMode == WardrobeScreenMode.CANVAS -> {
        viewModel.selectScreenMode(WardrobeScreenMode.CLOSET)
        viewModel.selectCategory(null)
      }
      else -> {
        val now = System.currentTimeMillis()
        if (now - lastBackPressedAt < 2_000L) {
          activity?.finish()
        } else {
          lastBackPressedAt = now
          scope.launch { snackbarHostState.showSnackbar("再操作一次退出app") }
        }
      }
    }
  }

  WardrobeContent(
    uiState = uiState,
    categoryPageCategoryId = categoryPageCategoryId,
    categoryPageSource = categoryPageSource,
    categoryPageReorderMode = categoryPageReorderMode,
    categoryPageSelectMode = categoryPageSelectMode,
    selectedBatchItemIds = selectedBatchItemIds,
    canvasTargetItemIds = canvasTargetItemIds,
    onCategorySelected = {
      viewModel.selectScreenMode(WardrobeScreenMode.CLOSET)
      viewModel.selectCategory(it)
    },
    onClosetSelected = {
      categoryPageCategoryId = null
      categoryPageReorderMode = false
      categoryPageSelectMode = false
      selectedBatchItemIds = emptyList()
      viewModel.selectScreenMode(WardrobeScreenMode.CLOSET)
      viewModel.selectCategory(null)
    },
    onCanvasSelected = {
      categoryPageCategoryId = null
      categoryPageReorderMode = false
      categoryPageSelectMode = false
      selectedBatchItemIds = emptyList()
      viewModel.selectScreenMode(WardrobeScreenMode.CANVAS)
    },
    onOpenCategoryPage = { category, source ->
      categoryPageCategoryId = category.id
      categoryPageSource = source
      categoryPageReorderMode = false
      categoryPageSelectMode = false
      selectedBatchItemIds = emptyList()
    },
    onCloseCategoryPage = {
      categoryPageCategoryId = null
      categoryPageReorderMode = false
      categoryPageSelectMode = false
      selectedBatchItemIds = emptyList()
    },
    onCanvasItemSelected = { category, item ->
      canvasTargetItemIds = canvasTargetItemIds + (category.id to item.id)
      categoryPageCategoryId = null
      categoryPageReorderMode = false
      categoryPageSelectMode = false
      selectedBatchItemIds = emptyList()
      viewModel.selectScreenMode(WardrobeScreenMode.CANVAS)
    },
    onToggleCategoryReorder = {
      if (!categoryPageReorderMode) {
        categoryPageSelectMode = false
        selectedBatchItemIds = emptyList()
      }
      categoryPageReorderMode = !categoryPageReorderMode
    },
    onReorderCategoryItems = viewModel::reorderClothingItems,
    onToggleCategorySelect = {
      if (categoryPageSelectMode) {
        categoryPageSelectMode = false
        selectedBatchItemIds = emptyList()
      } else {
        categoryPageReorderMode = false
        categoryPageSelectMode = true
        selectedBatchItemIds = emptyList()
      }
    },
    onSelectedBatchItemsChanged = { selectedBatchItemIds = it },
    onBatchEditClicked = {
      if (selectedBatchItemIds.isNotEmpty()) showBatchEditDialog = true
    },
    onPurchaseFilterClicked = { showPurchaseFilterDialog = true },
    onManageCategories = { showCategoryManager = true },
    onMigrationClicked = { showMigrationDialog = true },
    onAddClicked = {
      editorInitialCategoryId = categoryPageCategoryId
      showImageSourceDialog = true
    },
    onAddToCategory = { category ->
      editorInitialCategoryId = category.id
      showImageSourceDialog = true
    },
    onPreviewImage = { previewImagePath = it.imagePath },
    onEditItem = { selectedItemId = it.id },
    onDelete = { pendingDeleteItemId = it.id },
    onReorderCanvasLanes = viewModel::reorderCanvasLanes,
    snackbarHostState = snackbarHostState,
    modifier = modifier,
  )

  if (showImageSourceDialog) {
    ImageSourceDialog(
      onDismiss = {
        showImageSourceDialog = false
        editorInitialCategoryId = null
      },
      onPickGallery = startGallery,
      onTakePhoto = startCamera,
    )
  }

  if (showCategoryManager) {
    CategoryManagerDialog(
      categories = uiState.categories,
      storageLocationTags = uiState.storageLocationTags,
      purchaseDateFilter = uiState.purchaseDateFilter,
      storageLocationFilter = uiState.storageLocationFilter,
      defaultPurchaseDateMillis = uiState.defaultPurchaseDateMillis,
      onDismiss = { showCategoryManager = false },
      onOpenPurchaseFilter = {
        showCategoryManager = false
        showPurchaseFilterDialog = true
      },
      onOpenDefaultPurchaseDate = {
        showCategoryManager = false
        showDefaultPurchaseDateDialog = true
      },
      onApplyManagementChanges = viewModel::applyManagementChanges,
    )
  }

  if (showMigrationDialog) {
    ImportExportDialog(
      isBusy = uiState.isBusy,
      onDismiss = { showMigrationDialog = false },
      onExport = {
        showMigrationDialog = false
        exportLauncher.launch(suggestArchiveFileName())
      },
      onImport = {
        showMigrationDialog = false
        importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed"))
      },
    )
  }

  if (showPurchaseFilterDialog) {
    PurchaseFilterDialog(
      filter = uiState.purchaseDateFilter,
      storageLocationFilter = uiState.storageLocationFilter,
      storageLocationTags = uiState.storageLocationTags,
      items = uiState.items,
      onDismiss = { showPurchaseFilterDialog = false },
      onApply = { dateFilter, locationFilter ->
        viewModel.setPurchaseDateFilter(dateFilter)
        viewModel.setStorageLocationFilter(locationFilter)
        showPurchaseFilterDialog = false
      },
    )
  }

  if (showDefaultPurchaseDateDialog) {
    DefaultPurchaseDateDialog(
      purchaseDateMillis = uiState.defaultPurchaseDateMillis,
      onDismiss = { showDefaultPurchaseDateDialog = false },
      onApply = {
        viewModel.setDefaultPurchaseDate(it)
        showDefaultPurchaseDateDialog = false
      },
    )
  }

  if (showBatchEditDialog) {
    BatchEditDialog(
      selectedCount = selectedBatchItemIds.size,
      storageLocationTags = uiState.storageLocationTags,
      onDismiss = { showBatchEditDialog = false },
      onAddStorageLocationTag = viewModel::addStorageLocationTag,
      onDeleteAll = {
        viewModel.deleteClothingBatch(selectedBatchItemIds)
        showBatchEditDialog = false
        categoryPageSelectMode = false
        selectedBatchItemIds = emptyList()
      },
      onApply = { updateStorageLocation, storageLocation, updatePurchaseDate, purchaseDateMillis ->
        viewModel.updateClothingBatch(
          itemIds = selectedBatchItemIds,
          updateStorageLocation = updateStorageLocation,
          storageLocation = storageLocation,
          updatePurchaseDate = updatePurchaseDate,
          purchaseDateMillis = purchaseDateMillis,
        )
        showBatchEditDialog = false
        categoryPageSelectMode = false
        selectedBatchItemIds = emptyList()
      },
    )
  }

  editorImagePath?.let { imagePath ->
    AddClothingDialog(
      imagePath = imagePath,
      categories = uiState.categories,
      initialCategoryId = editorInitialCategoryId,
      storageLocationTags = uiState.storageLocationTags,
      defaultPurchaseDateMillis = uiState.defaultPurchaseDateMillis,
      onDismiss = {
        viewModel.discardImage(imagePath)
        editorImagePath = null
        editorInitialCategoryId = null
      },
      onAddStorageLocationTag = viewModel::addStorageLocationTag,
      onRotateImage = { degrees, onComplete -> viewModel.rotateImage(imagePath, degrees, onComplete) },
      onSave = { categoryId, note, storageLocation, purchaseDateMillis ->
        viewModel.addClothing(
          categoryId = categoryId,
          imagePath = imagePath,
          note = note,
          storageLocation = storageLocation,
          purchaseDateMillis = purchaseDateMillis,
        )
        editorImagePath = null
        editorInitialCategoryId = null
        scope.launch { snackbarHostState.showSnackbar("正在保存") }
      },
    )
  }

  selectedItemId?.let { itemId ->
    (uiState.items + uiState.dateFilteredItems).distinctBy { it.id }.firstOrNull { it.id == itemId }?.let { item ->
      ClothingDetailDialog(
        item = item,
        categories = uiState.categories,
        storageLocationTags = uiState.storageLocationTags,
        onDismiss = { selectedItemId = null },
        onAddStorageLocationTag = viewModel::addStorageLocationTag,
        onSave = { categoryId, note, storageLocation, purchaseDateMillis ->
          viewModel.updateClothing(
            item = item,
            categoryId = categoryId,
            note = note,
            storageLocation = storageLocation,
            purchaseDateMillis = purchaseDateMillis,
          )
          selectedItemId = null
        },
        onDelete = {
          pendingDeleteItemId = item.id
        },
        onRotateImage = { degrees, onComplete -> viewModel.rotateImage(item.imagePath, degrees, onComplete) },
      )
    }
  }

  previewImagePath?.let { imagePath ->
    FullImageDialog(
      imagePath = imagePath,
      onDismiss = { previewImagePath = null },
      onSave = {
        saveImageToGallery(imagePath)
      },
    )
  }

  pendingDeleteItemId?.let { itemId ->
    (uiState.items + uiState.dateFilteredItems).distinctBy { it.id }.firstOrNull { it.id == itemId }?.let { item ->
      ConfirmDeleteDialog(
        title = "删除衣服",
        message = "确定删除这件衣服吗？删除后记录和 App 内图片都会被移除。",
        onDismiss = { pendingDeleteItemId = null },
        onConfirm = {
          viewModel.deleteClothing(item)
          if (selectedItemId == item.id) selectedItemId = null
          selectedBatchItemIds = selectedBatchItemIds.filterNot { it == item.id }
          pendingDeleteItemId = null
        },
      )
    } ?: run {
      pendingDeleteItemId = null
    }
  }
}

@Composable
internal fun WardrobeContent(
  uiState: WardrobeUiState,
  categoryPageCategoryId: String? = null,
  categoryPageSource: String = CATEGORY_PAGE_SOURCE_CLOSET,
  categoryPageReorderMode: Boolean = false,
  categoryPageSelectMode: Boolean = false,
  selectedBatchItemIds: List<String> = emptyList(),
  canvasTargetItemIds: Map<String, String> = emptyMap(),
  onCategorySelected: (String?) -> Unit = {},
  onClosetSelected: () -> Unit = {},
  onCanvasSelected: () -> Unit = {},
  onOpenCategoryPage: (WardrobeCategory, String) -> Unit = { _, _ -> },
  onCloseCategoryPage: () -> Unit = {},
  onCanvasItemSelected: (WardrobeCategory, ClothingItem) -> Unit = { _, _ -> },
  onToggleCategoryReorder: () -> Unit = {},
  onReorderCategoryItems: (List<String>) -> Unit = {},
  onToggleCategorySelect: () -> Unit = {},
  onSelectedBatchItemsChanged: (List<String>) -> Unit = {},
  onBatchEditClicked: () -> Unit = {},
  onPurchaseFilterClicked: () -> Unit,
  onManageCategories: () -> Unit,
  onMigrationClicked: () -> Unit,
  onAddClicked: () -> Unit,
  onAddToCategory: (WardrobeCategory) -> Unit = {},
  onPreviewImage: (ClothingItem) -> Unit,
  onEditItem: (ClothingItem) -> Unit,
  onDelete: (ClothingItem) -> Unit,
  onReorderCanvasLanes: (List<String>) -> Unit,
  snackbarHostState: SnackbarHostState,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier.fillMaxSize(),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    floatingActionButton = {
      if (categoryPageCategoryId == null) {
        FloatingActionButton(onClick = onAddClicked) {
          Icon(Icons.Outlined.Add, contentDescription = "添加衣服")
        }
      }
    },
  ) { padding ->
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .safeDrawingPadding()
	          .padding(padding)
	          .padding(horizontal = 16.dp),
	    ) {
      val activeCategory = categoryPageCategoryId?.let { categoryId -> uiState.categories.firstOrNull { it.id == categoryId } }
      if (activeCategory != null) {
        CategoryItemsPage(
          category = activeCategory,
          items = uiState.dateFilteredItems.filter { it.categoryId == activeCategory.id },
          reorderMode = categoryPageReorderMode,
          selectMode = categoryPageSelectMode,
          selectedItemIds = selectedBatchItemIds,
          onBack = onCloseCategoryPage,
          onItemSelected = { item ->
            if (categoryPageSource == CATEGORY_PAGE_SOURCE_CANVAS) {
              onCanvasItemSelected(activeCategory, item)
            } else {
              onPreviewImage(item)
            }
          },
          onEditItem = onEditItem,
          onDelete = onDelete,
          onToggleReorder = onToggleCategoryReorder,
          onReorderItems = onReorderCategoryItems,
          onToggleSelect = onToggleCategorySelect,
          onSelectedItemIdsChanged = onSelectedBatchItemsChanged,
          onBatchEditClicked = onBatchEditClicked,
          onFilterClicked = onPurchaseFilterClicked,
        )
        return@Column
      }

	      Header(
	        totalCount = uiState.totalCount,
	        onManageCategories = onManageCategories,
	        onMigrationClicked = onMigrationClicked,
	      )
      ModeRow(
        screenMode = uiState.screenMode,
        onClosetSelected = onClosetSelected,
        onCanvasSelected = onCanvasSelected,
      )
	      Spacer(Modifier.height(12.dp))
	      when (uiState.screenMode) {
	        WardrobeScreenMode.CLOSET -> {
		          if (uiState.dateFilteredItems.isEmpty()) {
		            EmptyState(
		              hasFilter = uiState.purchaseDateFilter.mode != PurchaseDateFilterMode.ALL ||
		                uiState.storageLocationFilter.mode != StorageLocationFilterMode.ALL,
		            )
		          } else {
            ClosetGroupedView(
              categories = uiState.categories,
              items = uiState.dateFilteredItems,
              onOpenCategory = { onOpenCategoryPage(it, CATEGORY_PAGE_SOURCE_CLOSET) },
              onAddToCategory = onAddToCategory,
              onManageCategories = onManageCategories,
              onPreviewImage = onPreviewImage,
            )
	          }
	        }
	        WardrobeScreenMode.CANVAS -> {
	          CanvasBoard(
	            lanes = uiState.canvasLanes,
	            categories = uiState.categories,
	            items = uiState.dateFilteredItems,
            targetItemIds = canvasTargetItemIds,
	            onReorderLanes = onReorderCanvasLanes,
            onOpenCategoryItems = { onOpenCategoryPage(it, CATEGORY_PAGE_SOURCE_CANVAS) },
	            onPreviewImage = onPreviewImage,
	          )
	        }
      }
    }
  }
}

@Composable
private fun Header(
  totalCount: Int,
  onManageCategories: () -> Unit,
  onMigrationClicked: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column {
      Text(
        text = "试衣间",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = "共 $totalCount 件衣服",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Row {
      IconButton(onClick = onMigrationClicked) {
        Icon(Icons.Outlined.FileDownload, contentDescription = "导入导出")
      }
      IconButton(onClick = onManageCategories) {
        Icon(Icons.Outlined.Settings, contentDescription = "设置")
      }
    }
  }
}

@Composable
private fun ModeRow(
  screenMode: WardrobeScreenMode,
  onClosetSelected: () -> Unit,
  onCanvasSelected: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 12.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    FilterChip(
      selected = screenMode == WardrobeScreenMode.CLOSET,
      onClick = onClosetSelected,
      label = { Text("衣橱") },
    )
    FilterChip(
      selected = screenMode == WardrobeScreenMode.CANVAS,
      onClick = onCanvasSelected,
      label = { Text("画布") },
    )
  }
}

@Composable
private fun ClosetGroupedView(
  categories: List<WardrobeCategory>,
  items: List<ClothingItem>,
  onOpenCategory: (WardrobeCategory) -> Unit,
  onAddToCategory: (WardrobeCategory) -> Unit,
  onManageCategories: () -> Unit,
  onPreviewImage: (ClothingItem) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    lazyItems(categories, key = { it.id }) { category ->
      val categoryItems = items.filter { it.categoryId == category.id }
      ClosetCategorySection(
        category = category,
        items = categoryItems,
        onOpenCategory = { onOpenCategory(category) },
        onAddToCategory = { onAddToCategory(category) },
        onManageCategories = onManageCategories,
        onPreviewImage = onPreviewImage,
      )
    }
  }
}

@Composable
private fun ClosetCategorySection(
  category: WardrobeCategory,
  items: List<ClothingItem>,
  onOpenCategory: () -> Unit,
  onAddToCategory: () -> Unit,
  onManageCategories: () -> Unit,
  onPreviewImage: (ClothingItem) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = "${category.name}（${items.size}）",
        modifier = Modifier.weight(1f),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      IconButton(onClick = onOpenCategory, modifier = Modifier.size(36.dp)) {
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "查看${category.name}全部单品")
      }
      IconButton(onClick = onAddToCategory, modifier = Modifier.size(36.dp)) {
        Icon(Icons.Outlined.Add, contentDescription = "新增${category.name}")
      }
      TextButton(onClick = onManageCategories, modifier = Modifier.width(44.dp)) {
        Text("...")
      }
    }
    if (items.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxWidth().height(116.dp).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
      ) {
        Text("暂无衣服", color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items.forEach { item ->
          LocalClothingImage(
            imagePath = item.imagePath,
            modifier =
              Modifier
                .size(116.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable { onPreviewImage(item) },
            sampleSize = 600,
            contentScale = ContentScale.Crop,
          )
        }
      }
    }
  }
}

@Composable
private fun ClothingGrid(
  items: List<ClothingItem>,
  categories: List<WardrobeCategory>,
  onPreviewImage: (ClothingItem) -> Unit,
  onEditItem: (ClothingItem) -> Unit,
  onDelete: (ClothingItem) -> Unit,
) {
  LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 158.dp),
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 96.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    gridItems(items, key = { it.id }) { item ->
	      ClothingCard(
	        item = item,
	        onPreviewImage = { onPreviewImage(item) },
	        onEdit = { onEditItem(item) },
	        onDelete = { onDelete(item) },
      )
    }
  }
}

@Composable
private fun ClothingCard(
  item: ClothingItem,
  onPreviewImage: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  ElevatedCard(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(8.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column {
	      LocalClothingImage(
	        imagePath = item.imagePath,
	        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clickable(onClick = onPreviewImage),
	      )
	      Column(Modifier.padding(12.dp).height(92.dp)) {
	        Row(
	          modifier = Modifier.fillMaxWidth(),
	          verticalAlignment = Alignment.CenterVertically,
	          horizontalArrangement = Arrangement.SpaceBetween,
	        ) {
	          Text(
	            text = storageLocationDisplay(item),
	            modifier = Modifier.weight(1f),
	            style = MaterialTheme.typography.labelMedium,
	            color = MaterialTheme.colorScheme.onSurfaceVariant,
	            maxLines = 1,
	            overflow = TextOverflow.Ellipsis,
	          )
	          IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
	            Icon(Icons.Outlined.Edit, contentDescription = "编辑衣服")
	          }
	        }
	        Text(
	          text = purchaseDateDisplay(item),
	          style = MaterialTheme.typography.labelSmall,
	          color = MaterialTheme.colorScheme.onSurfaceVariant,
	          maxLines = 1,
	          overflow = TextOverflow.Ellipsis,
	        )
	        Spacer(Modifier.weight(1f))
	        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
	          IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
	            Icon(Icons.Outlined.Delete, contentDescription = "删除衣服")
	          }
	        }
	      }
	    }
	  }
}

@Composable
private fun CategoryItemsPage(
  category: WardrobeCategory,
  items: List<ClothingItem>,
  reorderMode: Boolean,
  selectMode: Boolean,
  selectedItemIds: List<String>,
  onBack: () -> Unit,
  onItemSelected: (ClothingItem) -> Unit,
  onEditItem: (ClothingItem) -> Unit,
  onDelete: (ClothingItem) -> Unit,
  onToggleReorder: () -> Unit,
  onReorderItems: (List<String>) -> Unit,
  onToggleSelect: () -> Unit,
  onSelectedItemIdsChanged: (List<String>) -> Unit,
  onBatchEditClicked: () -> Unit,
  onFilterClicked: () -> Unit,
) {
  var draftItemIds by rememberSaveable(category.id) { mutableStateOf<List<String>>(emptyList()) }
  val itemIds = items.map { it.id }
  val itemById = items.associateBy { it.id }
  val selectedIdSet = selectedItemIds.toSet()
  val draftIds =
    if (reorderMode) {
      val existingIds = draftItemIds.filter { it in itemById }
      existingIds + itemIds.filterNot { it in existingIds }
    } else {
      itemIds
    }
  val displayedItems = if (reorderMode) draftIds.mapNotNull { itemById[it] } else items

  LaunchedEffect(reorderMode, itemIds) {
    if (!reorderMode) {
      draftItemIds = itemIds
    }
  }

  LaunchedEffect(selectMode, itemIds) {
    val validSelectedIds = selectedItemIds.filter { it in itemById }.distinct()
    if (!selectMode && selectedItemIds.isNotEmpty()) {
      onSelectedItemIdsChanged(emptyList())
    } else if (validSelectedIds != selectedItemIds) {
      onSelectedItemIdsChanged(validSelectedIds)
    }
  }

  fun toggleSelected(item: ClothingItem) {
    val nextSelectedIds =
      if (item.id in selectedIdSet) {
        selectedItemIds.filterNot { it == item.id }
      } else {
        selectedItemIds + item.id
      }
    onSelectedItemIdsChanged(nextSelectedIds.distinct())
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().height(56.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
      }
      Text(
        text = "${category.name}（${items.size}）",
        modifier = Modifier.weight(1f),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    if (items.isEmpty()) {
      Box(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        Text("这个分类没有可展示的衣服", color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    } else {
      if (reorderMode) {
        CategoryMotionReorderGrid(
          modifier = Modifier.weight(1f),
          itemsById = itemById,
          orderedIds = draftIds,
          onDraftOrderChanged = { draftItemIds = it },
          onItemSelected = onItemSelected,
          onEditItem = onEditItem,
          onDelete = onDelete,
        )
      } else {
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 142.dp),
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(bottom = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          gridItems(displayedItems, key = { it.id }) { item ->
            CategoryItemCard(
              modifier = Modifier.animateItem(),
              item = item,
              reorderMode = false,
              selectMode = selectMode,
              isSelected = item.id in selectedIdSet,
              isDragging = false,
              dragRotation = 0f,
              onDragStart = {},
              onDrag = {},
              onDragEnd = {},
              onItemSelected = { onItemSelected(item) },
              onSelectionToggle = { toggleSelected(item) },
              onEditItem = { onEditItem(item) },
              onDelete = { onDelete(item) },
            )
          }
        }
      }
    }

    Surface(
      modifier = Modifier.fillMaxWidth(),
      tonalElevation = 2.dp,
      shadowElevation = 2.dp,
      shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          modifier = Modifier.weight(1f).height(46.dp),
          enabled = !selectMode,
          onClick = {
            if (reorderMode && draftIds != itemIds) {
              onReorderItems(draftIds)
            } else if (!reorderMode) {
              draftItemIds = itemIds
            }
            onToggleReorder()
          },
        ) {
          Icon(if (reorderMode) Icons.Outlined.Save else Icons.Outlined.Edit, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text(if (reorderMode) "完成" else "拖动", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
          modifier = Modifier.weight(1f).height(46.dp),
          enabled = !reorderMode,
          onClick = onToggleSelect,
        ) {
          Icon(if (selectMode) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text(if (selectMode) "取消" else "选择", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
          modifier = Modifier.weight(1f).height(46.dp),
          enabled = !selectMode || selectedIdSet.isNotEmpty(),
          onClick = {
            if (selectMode) {
              onBatchEditClicked()
            } else {
              onFilterClicked()
            }
          },
        ) {
          Icon(if (selectMode) Icons.Outlined.Edit else Icons.Outlined.FilterList, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (selectMode) "批量${selectedIdSet.size}" else "筛选",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun CategoryMotionReorderGrid(
  modifier: Modifier = Modifier,
  itemsById: Map<String, ClothingItem>,
  orderedIds: List<String>,
  onDraftOrderChanged: (List<String>) -> Unit,
  onItemSelected: (ClothingItem) -> Unit,
  onEditItem: (ClothingItem) -> Unit,
  onDelete: (ClothingItem) -> Unit,
) {
  val scrollState = rememberScrollState()
  val coroutineScope = rememberCoroutineScope()
  val settleOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
  var draggingItemId by remember { mutableStateOf<String?>(null) }
  var dragStartIds by remember { mutableStateOf<List<String>>(emptyList()) }
  var dragTargetIndex by remember { mutableStateOf(0) }
  var dragTopLeft by remember { mutableStateOf(Offset.Zero) }
  var dragStartTopLeft by remember { mutableStateOf(Offset.Zero) }
  var dragRotation by remember { mutableStateOf(0f) }
  var isSettling by remember { mutableStateOf(false) }
  var settleStartTopLeft by remember { mutableStateOf(Offset.Zero) }
  var settleTargetTopLeft by remember { mutableStateOf(Offset.Zero) }
  var settleAnimationKey by remember { mutableStateOf(0) }
  var settleFrameReady by remember { mutableStateOf(false) }
  val cleanOrderedIds = orderedIds.filter { it in itemsById }.distinct()
  val activePreviewIds =
    draggingItemId?.let { activeId ->
      buildDragPreviewIds(
        baseIds = dragStartIds.ifEmpty { cleanOrderedIds },
        draggedId = activeId,
        targetIndex = dragTargetIndex,
      )
    } ?: cleanOrderedIds

  LaunchedEffect(cleanOrderedIds, draggingItemId) {
    if (draggingItemId != null && draggingItemId !in cleanOrderedIds) {
      draggingItemId = null
      dragStartIds = emptyList()
      isSettling = false
      settleFrameReady = false
    }
  }

  LaunchedEffect(settleAnimationKey) {
    if (settleAnimationKey == 0) return@LaunchedEffect
    val key = settleAnimationKey
    settleFrameReady = false
    settleOffset.snapTo(settleStartTopLeft)
    settleFrameReady = true
    settleOffset.animateTo(
      targetValue = settleTargetTopLeft,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
    )
    if (settleAnimationKey == key) {
      draggingItemId = null
      dragStartIds = emptyList()
      dragRotation = 0f
      isSettling = false
      settleFrameReady = false
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val density = LocalDensity.current
    val spacing = 10.dp
    val infoHeight = 76.dp
    val bottomPadding = 12.dp
    val availableWidthPx = max(1f, constraints.maxWidth.toFloat())
    val spacingPx = with(density) { spacing.toPx() }
    val minCardWidthPx = with(density) { 142.dp.toPx() }
    val infoHeightPx = with(density) { infoHeight.toPx() }
    val bottomPaddingPx = with(density) { bottomPadding.toPx() }
    val columnCount =
      max(
        1,
        floor((availableWidthPx + spacingPx) / (minCardWidthPx + spacingPx)).toInt(),
      )
    val cardWidthPx = (availableWidthPx - spacingPx * (columnCount - 1)) / columnCount
    val cardHeightPx = cardWidthPx + infoHeightPx
    val cardWidth = with(density) { cardWidthPx.toDp() }
    val cardHeight = with(density) { cardHeightPx.toDp() }
    val rowCount = max(1, ceil(activePreviewIds.size / columnCount.toFloat()).toInt())
    val gridHeightPx = rowCount * cardHeightPx + (rowCount - 1) * spacingPx + bottomPaddingPx
    val gridHeight = with(density) { gridHeightPx.toDp() }
    val slotOffsets =
      activePreviewIds.mapIndexed { index, itemId ->
        itemId to dragGridSlotOffset(
          index = index,
          columns = columnCount,
          cardWidthPx = cardWidthPx,
          cardHeightPx = cardHeightPx,
          spacingPx = spacingPx,
        )
      }.toMap()

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(scrollState),
    ) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(gridHeight),
      ) {
        activePreviewIds.forEach { itemId ->
          key(itemId) {
            itemsById[itemId]?.let { item ->
            val isActiveDrag = draggingItemId == itemId
            val targetOffset = slotOffsets[itemId] ?: Offset.Zero
            val animatedOffset by animateOffsetAsState(
              targetValue = targetOffset,
              animationSpec = spring(dampingRatio = 0.9f, stiffness = 520f),
              label = "reorderSlot",
            )
            val renderedOffset =
              when {
                isActiveDrag && isSettling -> if (settleFrameReady) settleOffset.value else settleStartTopLeft
                isActiveDrag -> dragTopLeft
                else -> animatedOffset
              }

            Box(
              modifier =
                Modifier
                  .offset {
                    IntOffset(
                      renderedOffset.x.roundToInt(),
                      renderedOffset.y.roundToInt(),
                    )
                  }
                  .width(cardWidth)
                  .height(cardHeight)
                  .zIndex(if (isActiveDrag) 2f else 0f),
            ) {
              CategoryItemCard(
                item = item,
                reorderMode = true,
                isDragging = isActiveDrag,
                dragRotation = if (isActiveDrag) dragRotation else 0f,
                onDragStart = {
                  val startIds = cleanOrderedIds
                  val startIndex = startIds.indexOf(item.id)
                  if (startIndex == -1) return@CategoryItemCard
                  coroutineScope.launch { settleOffset.stop() }
                  draggingItemId = item.id
                  dragStartIds = startIds
                  dragTargetIndex = startIndex
                  dragStartTopLeft =
                    dragGridSlotOffset(
                      index = startIndex,
                      columns = columnCount,
                      cardWidthPx = cardWidthPx,
                      cardHeightPx = cardHeightPx,
                      spacingPx = spacingPx,
                    )
                  dragTopLeft = dragStartTopLeft
                  dragRotation = 0f
                  isSettling = false
                  settleFrameReady = false
                },
                onDrag = { dragAmount ->
                  if (draggingItemId != item.id || isSettling) return@CategoryItemCard
                  val nextTopLeft = dragTopLeft + dragAmount
                  dragTopLeft = nextTopLeft
                  val draggedCenter = nextTopLeft + Offset(cardWidthPx / 2f, cardHeightPx / 2f)
                  dragTargetIndex =
                    canvasSlotIndexForDrag(
                      draggedCenter = draggedCenter,
                      itemCount = cleanOrderedIds.size,
                      columns = columnCount,
                      cardWidthPx = cardWidthPx,
                      cardHeightPx = cardHeightPx,
                      spacingPx = spacingPx,
                    )
                  dragRotation = (((nextTopLeft.x - dragStartTopLeft.x) / cardWidthPx) * 4f).coerceIn(-4f, 4f)
                },
                onDragEnd = {
                  val activeId = draggingItemId ?: return@CategoryItemCard
                  val baseIds = dragStartIds.ifEmpty { cleanOrderedIds }
                  val finalIds =
                    buildDragPreviewIds(
                      baseIds = baseIds,
                      draggedId = activeId,
                      targetIndex = dragTargetIndex,
                    )
                  val finalIndex = finalIds.indexOf(activeId)
                  if (finalIndex == -1) {
                    draggingItemId = null
                    dragStartIds = emptyList()
                    isSettling = false
                    return@CategoryItemCard
                  }
                  settleStartTopLeft = dragTopLeft
                  settleTargetTopLeft =
                    dragGridSlotOffset(
                      index = finalIndex,
                      columns = columnCount,
                      cardWidthPx = cardWidthPx,
                      cardHeightPx = cardHeightPx,
                      spacingPx = spacingPx,
                    )
                  onDraftOrderChanged(finalIds)
                  isSettling = true
                  settleFrameReady = false
                  settleAnimationKey += 1
                },
                onItemSelected = { onItemSelected(item) },
                onEditItem = { onEditItem(item) },
                onDelete = { onDelete(item) },
              )
            }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CategoryItemCard(
  modifier: Modifier = Modifier,
  item: ClothingItem,
  reorderMode: Boolean,
  selectMode: Boolean = false,
  isSelected: Boolean = false,
  isDragging: Boolean,
  dragRotation: Float,
  onDragStart: (Offset) -> Unit,
  onDrag: (Offset) -> Unit,
  onDragEnd: () -> Unit,
  onItemSelected: () -> Unit,
  onSelectionToggle: () -> Unit = {},
  onEditItem: () -> Unit,
  onDelete: () -> Unit,
) {
  val liftScale by animateFloatAsState(
    targetValue = if (isDragging) 1.06f else 1f,
    animationSpec = spring(dampingRatio = 0.82f, stiffness = 520f),
    label = "cardLiftScale",
  )
  val liftElevation by animateDpAsState(
    targetValue = if (isDragging) 14.dp else 2.dp,
    animationSpec = spring(dampingRatio = 0.9f, stiffness = 520f),
    label = "cardLiftElevation",
  )
  val rotation by animateFloatAsState(
    targetValue = if (isDragging) dragRotation else 0f,
    animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
    label = "cardDragRotation",
  )

  ElevatedCard(
    modifier =
      modifier
        .fillMaxWidth()
        .zIndex(if (isDragging) 1f else 0f)
        .graphicsLayer {
          scaleX = liftScale
          scaleY = liftScale
          rotationZ = rotation
        }
        .then(
          if (reorderMode) {
            Modifier.pointerInput(item.id) {
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                onDragStart(down.position)
                val pointerId = down.id
                while (true) {
                  val event = awaitPointerEvent()
                  val change = event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()
                  if (change == null || change.changedToUpIgnoreConsumed()) {
                    onDragEnd()
                    break
                  }
                  val dragAmount = change.positionChange()
                  if (dragAmount != Offset.Zero) {
                    change.consume()
                    onDrag(dragAmount)
                  }
                }
              }
            }
          } else {
            Modifier
          },
        ),
    shape = RoundedCornerShape(8.dp),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor =
          if (selectMode && isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
          } else {
            MaterialTheme.colorScheme.surface
          },
      ),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = liftElevation),
  ) {
    Column {
      LocalClothingImage(
        imagePath = item.imagePath,
        modifier =
          Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .then(
              when {
                reorderMode -> Modifier
                selectMode -> Modifier.clickable(onClick = onSelectionToggle)
                else -> Modifier.clickable(onClick = onItemSelected)
              },
            ),
        sampleSize = 900,
        contentScale = ContentScale.Crop,
      )
      Column(modifier = Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 8.dp, vertical = 6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = storageLocationDisplay(item),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (selectMode) {
            IconButton(onClick = onSelectionToggle, modifier = Modifier.size(32.dp)) {
              Icon(
                imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = if (isSelected) "取消选择" else "选择衣服",
              )
            }
          } else {
            Row {
              IconButton(onClick = onEditItem, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Outlined.Edit, contentDescription = "编辑衣服")
              }
              IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Outlined.Delete, contentDescription = "删除衣服")
              }
            }
          }
        }
        Text(
          text = purchaseDateDisplay(item),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

private fun buildDragPreviewIds(
  baseIds: List<String>,
  draggedId: String,
  targetIndex: Int,
): List<String> {
  val uniqueIds = baseIds.distinct()
  if (draggedId !in uniqueIds) return uniqueIds
  val remainingIds = uniqueIds.filterNot { it == draggedId }
  val insertIndex = targetIndex.coerceIn(0, remainingIds.size)
  return remainingIds.toMutableList().apply { add(insertIndex, draggedId) }
}

private fun dragGridSlotOffset(
  index: Int,
  columns: Int,
  cardWidthPx: Float,
  cardHeightPx: Float,
  spacingPx: Float,
): Offset {
  val safeColumns = max(1, columns)
  val row = index / safeColumns
  val column = index % safeColumns
  return Offset(
    x = column * (cardWidthPx + spacingPx),
    y = row * (cardHeightPx + spacingPx),
  )
}

private fun canvasSlotIndexForDrag(
  draggedCenter: Offset,
  itemCount: Int,
  columns: Int,
  cardWidthPx: Float,
  cardHeightPx: Float,
  spacingPx: Float,
): Int {
  if (itemCount <= 1) return 0
  val safeColumns = max(1, columns)
  val stepX = cardWidthPx + spacingPx
  val stepY = cardHeightPx + spacingPx
  val column = (draggedCenter.x / stepX).roundToInt().coerceIn(0, safeColumns - 1)
  val row = (draggedCenter.y / stepY).roundToInt().coerceAtLeast(0)
  return (row * safeColumns + column).coerceIn(0, itemCount - 1)
}

@Composable
private fun CanvasBoard(
  lanes: List<CanvasLane>,
  categories: List<WardrobeCategory>,
  items: List<ClothingItem>,
  targetItemIds: Map<String, String>,
  onReorderLanes: (List<String>) -> Unit,
  onOpenCategoryItems: (WardrobeCategory) -> Unit,
  onPreviewImage: (ClothingItem) -> Unit,
) {
  if (lanes.isEmpty()) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Text(
        text = "还没有可搭配的衣服",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
      )
    }
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(0.dp),
  ) {
    lazyItems(lanes, key = { it.id }) { lane ->
      val laneItems = items.filter { it.categoryId == lane.categoryId }
      CanvasLaneSection(
	        lane = lane,
	        laneItems = laneItems,
	        categories = categories,
	        targetItemId = targetItemIds[lane.categoryId],
	        canMoveUp = lanes.indexOf(lane) > 0,
	        canMoveDown = lanes.indexOf(lane) < lanes.lastIndex,
	        onMove = { offset ->
          val fromIndex = lanes.indexOfFirst { it.categoryId == lane.categoryId }
          val toIndex = (fromIndex + offset).coerceIn(0, lanes.lastIndex)
          if (fromIndex != -1 && fromIndex != toIndex) {
	            onReorderLanes(lanes.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }.map { it.categoryId })
	          }
	        },
	        onOpenCategoryItems = onOpenCategoryItems,
	        onPreviewImage = onPreviewImage,
	      )
    }
  }
}

@Composable
private fun CanvasLaneSection(
  lane: CanvasLane,
  laneItems: List<ClothingItem>,
  categories: List<WardrobeCategory>,
  targetItemId: String?,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  onMove: (Int) -> Unit,
  onOpenCategoryItems: (WardrobeCategory) -> Unit,
  onPreviewImage: (ClothingItem) -> Unit,
) {
  val category = categories.firstOrNull { it.id == lane.categoryId }
  val categoryName = category?.name ?: "未分类"
  val dragThreshold = with(LocalDensity.current) { 44.dp.toPx() }
  var dragDistance by remember(lane.id) { mutableStateOf(0f) }

  Row(
    modifier = Modifier.fillMaxWidth().height(178.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier
          .width(68.dp)
          .fillMaxHeight()
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .pointerInput(lane.id, canMoveUp, canMoveDown) {
            detectVerticalDragGestures(
              onDragStart = { dragDistance = 0f },
              onDragEnd = { dragDistance = 0f },
              onDragCancel = { dragDistance = 0f },
              onVerticalDrag = { change, dragAmount ->
                change.consume()
                dragDistance += dragAmount
                when {
                  dragDistance <= -dragThreshold && canMoveUp -> {
                    onMove(-1)
                    dragDistance = 0f
                  }
                  dragDistance >= dragThreshold && canMoveDown -> {
                    onMove(1)
                    dragDistance = 0f
                  }
                }
              },
            )
          }
          .padding(horizontal = 6.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        IconButton(
          onClick = { onMove(-1) },
          enabled = canMoveUp,
          modifier = Modifier.size(30.dp),
        ) {
          Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "上移$categoryName")
        }
	        Text(
	          text = categoryName,
	          style = MaterialTheme.typography.labelMedium,
	          fontWeight = FontWeight.SemiBold,
	          maxLines = 2,
	          overflow = TextOverflow.Ellipsis,
	        )
	        IconButton(
	          onClick = { onMove(1) },
	          enabled = canMoveDown,
          modifier = Modifier.size(30.dp),
        ) {
          Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "下移$categoryName")
        }
      }
    }
    if (laneItems.isEmpty()) {
      Box(
        modifier = Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
      ) {
        Text("这个分类没有可展示的衣服", color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      CanvasLaneViewAllButton(
        enabled = category != null,
        onClick = { if (category != null) onOpenCategoryItems(category) },
      )
    } else {
      val pagerState = rememberPagerState(pageCount = { laneItems.size })
      LaunchedEffect(targetItemId, laneItems) {
        val targetIndex = laneItems.indexOfFirst { it.id == targetItemId }
        if (targetIndex >= 0 && targetIndex != pagerState.currentPage) {
          pagerState.animateScrollToPage(targetIndex)
        }
      }
      HorizontalPager(
        state = pagerState,
        modifier = Modifier.weight(1f).fillMaxHeight(),
        pageSpacing = 0.dp,
      ) { page ->
        val item = laneItems[page]
        Box(
          modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
          contentAlignment = Alignment.Center,
        ) {
          LocalClothingImage(
            imagePath = item.imagePath,
            modifier = Modifier.fillMaxSize().clickable { onPreviewImage(item) },
            sampleSize = 1200,
            contentScale = ContentScale.Fit,
          )
        }
      }
      CanvasLaneViewAllButton(
        enabled = category != null,
        onClick = { if (category != null) onOpenCategoryItems(category) },
      )
    }
  }
}

@Composable
private fun CanvasLaneViewAllButton(
  enabled: Boolean,
  onClick: () -> Unit,
) {
  TextButton(
    onClick = onClick,
    enabled = enabled,
    modifier =
      Modifier
        .width(64.dp)
        .fillMaxHeight()
        .background(MaterialTheme.colorScheme.surfaceVariant),
    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
  ) {
    Text(
      text = "查看\n全部",
      textAlign = TextAlign.Center,
      style = MaterialTheme.typography.labelMedium,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun EmptyState(
  hasFilter: Boolean,
) {
  Column(
    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Text(
      text = if (hasFilter) "这个分类还没有衣服" else "还没有记录衣服",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun ImageSourceDialog(
  onDismiss: () -> Unit,
  onPickGallery: () -> Unit,
  onTakePhoto: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("添加衣服") },
    text = {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(modifier = Modifier.weight(1f), onClick = onPickGallery) {
          Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("相册")
        }
        Button(modifier = Modifier.weight(1f), onClick = onTakePhoto) {
          Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("拍照")
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消")
      }
    },
  )
}

@Composable
private fun AddClothingDialog(
  imagePath: String,
  categories: List<WardrobeCategory>,
  initialCategoryId: String?,
  storageLocationTags: List<StorageLocationTag>,
  defaultPurchaseDateMillis: Long?,
  onDismiss: () -> Unit,
  onAddStorageLocationTag: (String) -> Unit,
  onRotateImage: (degrees: Int, onComplete: (Boolean) -> Unit) -> Unit,
  onSave: (categoryId: String, note: String, storageLocation: String, purchaseDateMillis: Long?) -> Unit,
) {
  var selectedCategoryId by rememberSaveable(imagePath, initialCategoryId) {
    mutableStateOf(initialCategoryId?.takeIf { categoryId -> categories.any { it.id == categoryId } } ?: categories.firstOrNull()?.id.orEmpty())
  }
  var note by rememberSaveable(imagePath) { mutableStateOf("") }
  var storageLocation by rememberSaveable(imagePath) { mutableStateOf("") }
  var purchaseDateText by rememberSaveable(imagePath) { mutableStateOf(defaultPurchaseDateMillis?.let(::formatFullDate).orEmpty()) }
  var imageRefreshKey by rememberSaveable(imagePath) { mutableStateOf(0) }
  var isRotatingImage by rememberSaveable(imagePath) { mutableStateOf(false) }
  val purchaseDateMillis = parseDateInput(purchaseDateText)
  val isPurchaseDateValid = purchaseDateText.isBlank() || purchaseDateMillis != null

  LaunchedEffect(categories, selectedCategoryId) {
    if (categories.none { it.id == selectedCategoryId }) {
      selectedCategoryId = categories.firstOrNull()?.id.orEmpty()
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("选择分类") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        LocalClothingImage(
          imagePath = imagePath,
          refreshKey = imageRefreshKey,
          modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(8.dp)),
        )
        ImageRotationControls(
          enabled = !isRotatingImage,
          onRotateImage = { degrees ->
            isRotatingImage = true
            onRotateImage(degrees) { success ->
              if (success) imageRefreshKey += 1
              isRotatingImage = false
            }
          },
        )
        CategorySelector(
          categories = categories,
          selectedCategoryId = selectedCategoryId,
          onCategorySelected = { selectedCategoryId = it },
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          modifier = Modifier.fillMaxWidth(),
          label = { Text("备注（可选）") },
          minLines = 2,
        )
        StorageLocationInput(
          value = storageLocation,
          tags = storageLocationTags,
          onValueChange = { storageLocation = it },
          onAddTag = onAddStorageLocationTag,
        )
        DateInputField(
          label = "购买时间（可选）",
          value = purchaseDateText,
          onValueChange = { purchaseDateText = it },
          isError = !isPurchaseDateValid,
        )
      }
    },
    confirmButton = {
      Button(
        enabled = selectedCategoryId.isNotBlank() && isPurchaseDateValid,
        onClick = { onSave(selectedCategoryId, note, storageLocation, purchaseDateMillis) },
      ) {
        Text("保存")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消")
      }
    },
  )
}

@Composable
private fun ClothingDetailDialog(
  item: ClothingItem,
  categories: List<WardrobeCategory>,
  storageLocationTags: List<StorageLocationTag>,
  onDismiss: () -> Unit,
  onAddStorageLocationTag: (String) -> Unit,
  onSave: (categoryId: String, note: String, storageLocation: String, purchaseDateMillis: Long?) -> Unit,
  onDelete: () -> Unit,
  onRotateImage: (degrees: Int, onComplete: (Boolean) -> Unit) -> Unit,
) {
  var selectedCategoryId by rememberSaveable(item.id) { mutableStateOf(item.categoryId) }
  var note by rememberSaveable(item.id) { mutableStateOf(item.note) }
  var storageLocation by rememberSaveable(item.id) { mutableStateOf(item.storageLocation) }
  var purchaseDateText by rememberSaveable(item.id) { mutableStateOf(item.purchaseDateMillis?.let(::formatFullDate).orEmpty()) }
  var imageRefreshKey by rememberSaveable(item.id) { mutableStateOf(0) }
  var isRotatingImage by rememberSaveable(item.id) { mutableStateOf(false) }
  val purchaseDateMillis = parseDateInput(purchaseDateText)
  val isPurchaseDateValid = purchaseDateText.isBlank() || purchaseDateMillis != null

  LaunchedEffect(categories, selectedCategoryId) {
    if (categories.none { it.id == selectedCategoryId }) {
      selectedCategoryId = categories.firstOrNull()?.id.orEmpty()
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("衣服详情") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        LocalClothingImage(
          imagePath = item.imagePath,
          refreshKey = imageRefreshKey,
          modifier = Modifier.fillMaxWidth().height(360.dp).clip(RoundedCornerShape(8.dp)),
          sampleSize = 1600,
        )
        ImageRotationControls(
          enabled = !isRotatingImage,
          onRotateImage = { degrees ->
            isRotatingImage = true
            onRotateImage(degrees) { success ->
              if (success) imageRefreshKey += 1
              isRotatingImage = false
            }
          },
        )
        CategorySelector(
          categories = categories,
          selectedCategoryId = selectedCategoryId,
          onCategorySelected = { selectedCategoryId = it },
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          modifier = Modifier.fillMaxWidth(),
          label = { Text("备注（可选）") },
          minLines = 3,
        )
        StorageLocationInput(
          value = storageLocation,
          tags = storageLocationTags,
          onValueChange = { storageLocation = it },
          onAddTag = onAddStorageLocationTag,
        )
        DateInputField(
          label = "购买时间（可选）",
          value = purchaseDateText,
          onValueChange = { purchaseDateText = it },
          isError = !isPurchaseDateValid,
        )
      }
    },
    confirmButton = {
      Button(
        enabled = selectedCategoryId.isNotBlank() && isPurchaseDateValid,
        onClick = { onSave(selectedCategoryId, note, storageLocation, purchaseDateMillis) },
      ) {
        Text("保存")
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = onDelete) {
          Text("删除")
        }
        TextButton(onClick = onDismiss) {
          Text("关闭")
        }
      }
    },
  )
}

@Composable
private fun BatchEditDialog(
  selectedCount: Int,
  storageLocationTags: List<StorageLocationTag>,
  onDismiss: () -> Unit,
  onAddStorageLocationTag: (String) -> Unit,
  onDeleteAll: () -> Unit,
  onApply: (
    updateStorageLocation: Boolean,
    storageLocation: String,
    updatePurchaseDate: Boolean,
    purchaseDateMillis: Long?,
  ) -> Unit,
) {
  var updateStorageLocation by rememberSaveable { mutableStateOf(false) }
  var storageLocation by rememberSaveable { mutableStateOf("") }
  var updatePurchaseDate by rememberSaveable { mutableStateOf(false) }
  var purchaseDateText by rememberSaveable { mutableStateOf("") }
  var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
  val purchaseDateMillis = parseDateInput(purchaseDateText)
  val isPurchaseDateValid = !updatePurchaseDate || purchaseDateText.isBlank() || purchaseDateMillis != null
  val canApply = selectedCount > 0 && (updateStorageLocation || updatePurchaseDate) && isPurchaseDateValid

  if (showDeleteConfirm) {
    ConfirmDeleteDialog(
      title = "全部删除",
      message = "确定删除已选择的 $selectedCount 件衣服吗？删除后记录和 App 内图片都会被移除。",
      onDismiss = { showDeleteConfirm = false },
      onConfirm = {
        showDeleteConfirm = false
        onDeleteAll()
      },
    )
    return
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("批量编辑") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "已选择 $selectedCount 件衣服",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Checkbox(
            checked = updateStorageLocation,
            onCheckedChange = { updateStorageLocation = it },
          )
          Text("修改收纳位置", style = MaterialTheme.typography.bodyLarge)
        }
        if (updateStorageLocation) {
          StorageLocationInput(
            value = storageLocation,
            tags = storageLocationTags,
            onValueChange = { storageLocation = it },
            onAddTag = onAddStorageLocationTag,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Checkbox(
            checked = updatePurchaseDate,
            onCheckedChange = { updatePurchaseDate = it },
          )
          Text("修改购买时间", style = MaterialTheme.typography.bodyLarge)
        }
        if (updatePurchaseDate) {
          DateInputField(
            label = "购买时间（可选）",
            value = purchaseDateText,
            onValueChange = { purchaseDateText = it },
            isError = !isPurchaseDateValid,
          )
        }
      }
    },
    confirmButton = {
      Button(
        enabled = canApply,
        onClick = {
          onApply(updateStorageLocation, storageLocation, updatePurchaseDate, purchaseDateMillis)
        },
      ) {
        Text("应用")
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(
          enabled = selectedCount > 0,
          onClick = { showDeleteConfirm = true },
        ) {
          Text("全部删除")
        }
        TextButton(onClick = onDismiss) {
          Text("取消")
        }
      }
    },
  )
}

@Composable
private fun ConfirmDeleteDialog(
  title: String,
  message: String,
  confirmText: String = "确认删除",
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = { Text(message) },
    confirmButton = {
      Button(onClick = onConfirm) {
        Text(confirmText)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消")
      }
    },
  )
}

@Composable
private fun ImageRotationControls(
  enabled: Boolean = true,
  onRotateImage: (Int) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Button(
      modifier = Modifier.weight(1f),
      enabled = enabled,
      onClick = { onRotateImage(-90) },
    ) {
      Icon(Icons.AutoMirrored.Outlined.RotateLeft, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text("左转")
    }
    Button(
      modifier = Modifier.weight(1f),
      enabled = enabled,
      onClick = { onRotateImage(90) },
    ) {
      Icon(Icons.AutoMirrored.Outlined.RotateRight, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text("右转")
    }
  }
}

@Composable
private fun StorageLocationInput(
  value: String,
  tags: List<StorageLocationTag>,
  onValueChange: (String) -> Unit,
  onAddTag: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      modifier = Modifier.fillMaxWidth(),
      label = { Text("收纳位置（可选）") },
      singleLine = true,
    )
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      tags.forEach { tag ->
        AssistChip(
          onClick = { onValueChange(tag.name) },
          label = { Text(tag.name) },
        )
      }
      AssistChip(
        enabled = value.trim().isNotBlank() && tags.none { it.name == value.trim() },
        onClick = { onAddTag(value) },
        leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
        label = { Text("存为标签") },
      )
    }
  }
}

@Composable
private fun ImportExportDialog(
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onExport: () -> Unit,
  onImport: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("数据迁移") },
    text = {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
          modifier = Modifier.weight(1f),
          enabled = !isBusy,
          onClick = onExport,
        ) {
          Icon(Icons.Outlined.FileDownload, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("导出")
        }
        Button(
          modifier = Modifier.weight(1f),
          enabled = !isBusy,
          onClick = onImport,
        ) {
          Icon(Icons.Outlined.FileUpload, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("导入")
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("关闭")
      }
    },
  )
}

@Composable
private fun PurchaseFilterDialog(
  filter: PurchaseDateFilter,
  storageLocationFilter: StorageLocationFilter,
  storageLocationTags: List<StorageLocationTag>,
  items: List<ClothingItem>,
  onDismiss: () -> Unit,
  onApply: (PurchaseDateFilter, StorageLocationFilter) -> Unit,
) {
  var modeName by rememberSaveable(filter.mode) { mutableStateOf(filter.mode.name) }
  var startText by rememberSaveable(filter.startMillis) { mutableStateOf(filter.startMillis?.let(::formatFullDate).orEmpty()) }
  var endText by rememberSaveable(filter.endMillis) { mutableStateOf(filter.endMillis?.let(::formatFullDate).orEmpty()) }
  var storageModeName by rememberSaveable(storageLocationFilter.mode, storageLocationFilter.location) {
    mutableStateOf(storageLocationFilter.mode.name)
  }
  var storageLocationText by rememberSaveable(storageLocationFilter.mode, storageLocationFilter.location) {
    mutableStateOf(storageLocationFilter.location)
  }
  val mode = PurchaseDateFilterMode.valueOf(modeName)
  val storageMode = StorageLocationFilterMode.valueOf(storageModeName)
  val startMillis = parseDateInput(startText)
  val endMillis = parseDateInput(endText)
  val storageLocationOptions =
    remember(storageLocationTags, items) {
      (storageLocationTags.map { it.name } + items.map { it.storageLocation })
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
    }
  val isDateValid =
    when (mode) {
      PurchaseDateFilterMode.ALL,
      PurchaseDateFilterMode.EMPTY,
      -> true
      PurchaseDateFilterMode.BETWEEN -> startMillis != null && endMillis != null
      PurchaseDateFilterMode.BEFORE -> endMillis != null
      PurchaseDateFilterMode.AFTER -> startMillis != null
    }
  val isStorageValid = storageMode != StorageLocationFilterMode.EXACT || storageLocationText.trim().isNotBlank()
  val isValid = isDateValid && isStorageValid

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("筛选") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("购买时间", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PurchaseDateFilterMode.entries.forEach { candidate ->
            FilterChip(
              selected = mode == candidate,
              onClick = { modeName = candidate.name },
              label = { Text(filterModeLabel(candidate)) },
            )
          }
        }
        when (mode) {
          PurchaseDateFilterMode.BETWEEN -> {
            DateInputField(
              label = "开始日期",
              value = startText,
              onValueChange = { startText = it },
              isError = startText.isNotBlank() && startMillis == null,
            )
            DateInputField(
              label = "结束日期",
              value = endText,
              onValueChange = { endText = it },
              isError = endText.isNotBlank() && endMillis == null,
            )
          }
          PurchaseDateFilterMode.BEFORE ->
            DateInputField(
              label = "早于或等于",
              value = endText,
              onValueChange = { endText = it },
              isError = endText.isNotBlank() && endMillis == null,
            )
          PurchaseDateFilterMode.AFTER ->
            DateInputField(
              label = "晚于或等于",
              value = startText,
              onValueChange = { startText = it },
              isError = startText.isNotBlank() && startMillis == null,
            )
          PurchaseDateFilterMode.ALL,
          PurchaseDateFilterMode.EMPTY,
          -> Unit
        }
        Text("收纳位置", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = storageMode == StorageLocationFilterMode.ALL,
            onClick = {
              storageModeName = StorageLocationFilterMode.ALL.name
              storageLocationText = ""
            },
            label = { Text("全部") },
          )
          FilterChip(
            selected = storageMode == StorageLocationFilterMode.EMPTY,
            onClick = {
              storageModeName = StorageLocationFilterMode.EMPTY.name
              storageLocationText = ""
            },
            label = { Text("未填写") },
          )
          storageLocationOptions.forEach { location ->
            FilterChip(
              selected = storageMode == StorageLocationFilterMode.EXACT && storageLocationText == location,
              onClick = {
                storageModeName = StorageLocationFilterMode.EXACT.name
                storageLocationText = location
              },
              label = { Text(location) },
            )
          }
        }
        OutlinedTextField(
          value = storageLocationText,
          onValueChange = {
            storageLocationText = it
            storageModeName =
              if (it.isBlank()) StorageLocationFilterMode.ALL.name else StorageLocationFilterMode.EXACT.name
          },
          modifier = Modifier.fillMaxWidth(),
          label = { Text("收纳位置") },
          placeholder = { Text("可手动输入") },
          enabled = storageMode != StorageLocationFilterMode.EMPTY,
          singleLine = true,
          isError = storageMode == StorageLocationFilterMode.EXACT && storageLocationText.isBlank(),
        )
      }
    },
    confirmButton = {
      Button(
        enabled = isValid,
        onClick = {
	          onApply(
	            when (mode) {
	              PurchaseDateFilterMode.ALL -> PurchaseDateFilter()
              PurchaseDateFilterMode.EMPTY -> PurchaseDateFilter(mode = PurchaseDateFilterMode.EMPTY)
              PurchaseDateFilterMode.BETWEEN ->
                PurchaseDateFilter(mode = mode, startMillis = startMillis, endMillis = endMillis)
              PurchaseDateFilterMode.BEFORE ->
                PurchaseDateFilter(mode = mode, endMillis = endMillis)
	              PurchaseDateFilterMode.AFTER ->
	                PurchaseDateFilter(mode = mode, startMillis = startMillis)
	            },
	            when (storageMode) {
	              StorageLocationFilterMode.ALL -> StorageLocationFilter()
	              StorageLocationFilterMode.EMPTY -> StorageLocationFilter(mode = StorageLocationFilterMode.EMPTY)
	              StorageLocationFilterMode.EXACT ->
	                StorageLocationFilter(mode = StorageLocationFilterMode.EXACT, location = storageLocationText)
	            },
	          )
	        },
      ) {
        Text("应用")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消")
      }
    },
  )
}

@Composable
private fun DefaultPurchaseDateDialog(
  purchaseDateMillis: Long?,
  onDismiss: () -> Unit,
  onApply: (Long?) -> Unit,
) {
  var dateText by rememberSaveable(purchaseDateMillis) { mutableStateOf(purchaseDateMillis?.let(::formatFullDate).orEmpty()) }
  val parsedDate = parseDateInput(dateText)
  val isValid = dateText.isBlank() || parsedDate != null

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("默认购买时间") },
    text = {
      DateInputField(
        label = "默认购买时间",
        value = dateText,
        onValueChange = { dateText = it },
        isError = !isValid,
      )
    },
    confirmButton = {
      Button(
        enabled = isValid,
        onClick = { onApply(parsedDate) },
      ) {
        Text("保存")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消")
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateInputField(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  isError: Boolean,
) {
  var showPicker by rememberSaveable { mutableStateOf(false) }
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      modifier = Modifier.weight(1f),
      label = { Text(label) },
      placeholder = { Text("yyyy-MM-dd") },
      isError = isError,
      singleLine = true,
      supportingText = {
        if (isError) Text("日期格式应为 yyyy-MM-dd")
      },
    )
    IconButton(onClick = { showPicker = true }) {
      Icon(Icons.Outlined.CalendarToday, contentDescription = "选择日期")
    }
    TextButton(onClick = { onValueChange("") }) {
      Text("清空")
    }
  }

  if (showPicker) {
    val state = rememberDatePickerState(initialSelectedDateMillis = parseDateInput(value) ?: todayStartMillis())
    DatePickerDialog(
      onDismissRequest = { showPicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            state.selectedDateMillis?.let { onValueChange(formatFullDate(normalizeDateMillis(it))) }
            showPicker = false
          },
        ) {
          Text("确定")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPicker = false }) {
          Text("取消")
        }
      },
    ) {
      DatePicker(state = state)
    }
  }
}

@Composable
private fun FullImageDialog(
  imagePath: String,
  onDismiss: () -> Unit,
  onSave: () -> Unit,
) {
  var scale by remember(imagePath) { mutableStateOf(1f) }
  var offsetX by remember(imagePath) { mutableStateOf(0f) }
  var offsetY by remember(imagePath) { mutableStateOf(0f) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize(),
      color = MaterialTheme.colorScheme.background,
    ) {
      Box(Modifier.fillMaxSize()) {
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .pointerInput(imagePath) {
                detectTransformGestures { _, pan, zoom, _ ->
                  val nextScale = (scale * zoom).coerceIn(1f, 8f)
                  scale = nextScale
                  if (nextScale == 1f) {
                    offsetX = 0f
                    offsetY = 0f
                  } else {
                    offsetX += pan.x
                    offsetY += pan.y
                  }
                }
              },
          contentAlignment = Alignment.Center,
        ) {
          LocalClothingImage(
            imagePath = imagePath,
            modifier =
              Modifier
                .fillMaxSize()
                .graphicsLayer(
                  scaleX = scale,
                  scaleY = scale,
                  translationX = offsetX,
                  translationY = offsetY,
                ),
            sampleSize = 2400,
            contentScale = ContentScale.Fit,
          )
        }
        Row(
          modifier =
            Modifier
              .fillMaxWidth()
              .safeDrawingPadding()
              .padding(8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), RoundedCornerShape(8.dp)),
          ) {
            Icon(Icons.Outlined.Close, contentDescription = "关闭")
          }
          IconButton(
            onClick = onSave,
            modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), RoundedCornerShape(8.dp)),
          ) {
            Icon(Icons.Outlined.Save, contentDescription = "保存图片")
          }
        }
      }
    }
  }
}

@Composable
private fun CategorySelector(
  categories: List<WardrobeCategory>,
  selectedCategoryId: String,
  onCategorySelected: (String) -> Unit,
) {
  if (categories.isEmpty()) {
    Text("请先添加分类")
    return
  }
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    categories.forEach { category ->
      FilterChip(
        selected = selectedCategoryId == category.id,
        onClick = { onCategorySelected(category.id) },
        label = { Text(category.name) },
      )
    }
  }
}

@Composable
private fun CategoryManagerDialog(
  categories: List<WardrobeCategory>,
  storageLocationTags: List<StorageLocationTag>,
  purchaseDateFilter: PurchaseDateFilter,
  storageLocationFilter: StorageLocationFilter,
  defaultPurchaseDateMillis: Long?,
  onDismiss: () -> Unit,
  onOpenPurchaseFilter: () -> Unit,
  onOpenDefaultPurchaseDate: () -> Unit,
  onApplyManagementChanges: (List<WardrobeCategory>, List<StorageLocationTag>) -> Unit,
) {
  var newCategoryName by rememberSaveable { mutableStateOf("") }
  var newStorageLocationName by rememberSaveable { mutableStateOf("") }
  var draftCategories by remember(categories) { mutableStateOf(categories) }
  var draftStorageLocationTags by remember(storageLocationTags) { mutableStateOf(storageLocationTags) }
  var deletedCategoryIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
  var deletedStorageLocationTagIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
  var pendingCategoryDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
  var pendingStorageLocationDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
  val deletedCategoryIdSet = deletedCategoryIds.toSet()
  val deletedStorageLocationTagIdSet = deletedStorageLocationTagIds.toSet()
  val remainingCategoryCount = draftCategories.count { it.id !in deletedCategoryIdSet }
  val activeDraftCategories = draftCategories.filter { it.id !in deletedCategoryIdSet }
  val activeDraftStorageLocationTags = draftStorageLocationTags.filter { it.id !in deletedStorageLocationTagIdSet }
  val cleanCategoryNames = activeDraftCategories.map { it.name.trim() }
  val cleanStorageLocationNames = activeDraftStorageLocationTags.map { it.name.trim() }
  val hasBlankCategory = cleanCategoryNames.any { it.isBlank() }
  val hasDuplicateCategory = cleanCategoryNames.distinct().size != cleanCategoryNames.size
  val hasBlankStorageLocation = cleanStorageLocationNames.any { it.isBlank() }
  val hasDuplicateStorageLocation = cleanStorageLocationNames.distinct().size != cleanStorageLocationNames.size
  val canApply =
    activeDraftCategories.isNotEmpty() &&
      !hasBlankCategory &&
      !hasDuplicateCategory &&
      !hasBlankStorageLocation &&
      !hasDuplicateStorageLocation

  LaunchedEffect(draftCategories) {
    val currentCategoryIds = draftCategories.map { it.id }.toSet()
    deletedCategoryIds = deletedCategoryIds.filter { it in currentCategoryIds }
  }

  LaunchedEffect(draftStorageLocationTags) {
    val currentTagIds = draftStorageLocationTags.map { it.id }.toSet()
    deletedStorageLocationTagIds = deletedStorageLocationTagIds.filter { it in currentTagIds }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("设置") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text("筛选与默认", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        SettingsActionRow(
          title = "筛选",
          subtitle = filterSummaryLabel(purchaseDateFilter, storageLocationFilter),
          onClick = onOpenPurchaseFilter,
        )
        SettingsActionRow(
          title = "默认购买时间",
          subtitle = defaultPurchaseDateMillis?.let(::formatFullDate) ?: "空",
          onClick = onOpenDefaultPurchaseDate,
        )
        Text("分类", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = newCategoryName,
            onValueChange = { newCategoryName = it },
            modifier = Modifier.weight(1f),
            label = { Text("新增分类") },
            singleLine = true,
          )
          Button(
            enabled =
              newCategoryName.trim().isNotBlank() &&
                activeDraftCategories.none { it.name.trim() == newCategoryName.trim() },
            onClick = {
              draftCategories = draftCategories + WardrobeCategory(name = newCategoryName.trim())
              newCategoryName = ""
            },
          ) {
            Text("添加")
          }
        }
        if (activeDraftCategories.isEmpty()) {
          Text(
            text = "至少保留一个分类",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        } else if (hasBlankCategory || hasDuplicateCategory) {
          Text(
            text = if (hasBlankCategory) "分类名称不能为空" else "分类名称不能重复",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
        draftCategories.forEachIndexed { index, category ->
          val isMarkedForDelete = category.id in deletedCategoryIdSet
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = category.name,
                onValueChange = { value ->
                  draftCategories =
                    draftCategories.map { draft ->
                      if (draft.id == category.id) draft.copy(name = value) else draft
                    }
                },
                modifier = Modifier.weight(1f),
                label = { Text("分类名称") },
                enabled = !isMarkedForDelete,
                singleLine = true,
              )
              Column {
                IconButton(
                  onClick = {
                    draftCategories = draftCategories.moved(fromIndex = index, toIndex = index - 1)
                  },
                  enabled = !isMarkedForDelete && index > 0,
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "上移${category.name}")
                }
                IconButton(
                  onClick = {
                    draftCategories = draftCategories.moved(fromIndex = index, toIndex = index + 1)
                  },
                  enabled = !isMarkedForDelete && index < draftCategories.lastIndex,
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "下移${category.name}")
                }
              }
              IconButton(
                enabled = isMarkedForDelete || remainingCategoryCount > 1,
                onClick = {
                  if (isMarkedForDelete) {
                    deletedCategoryIds = deletedCategoryIds.filterNot { it == category.id }
                  } else {
                    pendingCategoryDeleteId = category.id
                  }
                },
              ) {
                Icon(
                  imageVector = if (isMarkedForDelete) Icons.Outlined.Close else Icons.Outlined.Delete,
                  contentDescription = if (isMarkedForDelete) "取消删除${category.name}" else "删除${category.name}",
                )
              }
            }
            if (isMarkedForDelete) {
              Text(
                text = "已标记删除，点击完成后生效",
                modifier = Modifier.align(Alignment.End),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
        Text("收纳位置", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = newStorageLocationName,
            onValueChange = { newStorageLocationName = it },
            modifier = Modifier.weight(1f),
            label = { Text("新增收纳位置") },
            singleLine = true,
          )
          Button(
            enabled =
              newStorageLocationName.trim().isNotBlank() &&
                activeDraftStorageLocationTags.none { it.name.trim() == newStorageLocationName.trim() },
            onClick = {
              draftStorageLocationTags = draftStorageLocationTags + StorageLocationTag(name = newStorageLocationName.trim())
              newStorageLocationName = ""
            },
          ) {
            Text("添加")
          }
        }
        if (draftStorageLocationTags.isEmpty()) {
          Text(
            text = "暂无收纳位置",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (hasBlankStorageLocation || hasDuplicateStorageLocation) {
          Text(
            text = if (hasBlankStorageLocation) "收纳位置不能为空" else "收纳位置不能重复",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
        draftStorageLocationTags.forEach { tag ->
          val isMarkedForDelete = tag.id in deletedStorageLocationTagIdSet
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = tag.name,
                onValueChange = { value ->
                  draftStorageLocationTags =
                    draftStorageLocationTags.map { draft ->
                      if (draft.id == tag.id) draft.copy(name = value) else draft
                    }
                },
                modifier = Modifier.weight(1f),
                label = { Text("收纳位置") },
                enabled = !isMarkedForDelete,
                singleLine = true,
              )
              IconButton(
                onClick = {
                  if (isMarkedForDelete) {
                    deletedStorageLocationTagIds = deletedStorageLocationTagIds.filterNot { it == tag.id }
                  } else {
                    pendingStorageLocationDeleteId = tag.id
                  }
                },
              ) {
                Icon(
                  imageVector = if (isMarkedForDelete) Icons.Outlined.Close else Icons.Outlined.Delete,
                  contentDescription = if (isMarkedForDelete) "取消删除${tag.name}" else "删除${tag.name}",
                )
              }
            }
            if (isMarkedForDelete) {
              Text(
                text = "已标记删除，点击完成后生效",
                modifier = Modifier.align(Alignment.End),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        enabled = canApply,
        onClick = {
          onApplyManagementChanges(activeDraftCategories, activeDraftStorageLocationTags)
          onDismiss()
        },
      ) {
        Text("完成")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("取消")
      }
    },
  )

  pendingCategoryDeleteId?.let { categoryId ->
    draftCategories.firstOrNull { it.id == categoryId }?.let { category ->
      ConfirmDeleteDialog(
        title = "删除分类",
        message = "确定删除“${category.name}”吗？这个分类下的衣服会移动到剩余第一个分类。确认后会先标记删除，点击设置里的完成后才会生效。",
        onDismiss = { pendingCategoryDeleteId = null },
        onConfirm = {
          deletedCategoryIds = (deletedCategoryIds + category.id).distinct()
          pendingCategoryDeleteId = null
        },
      )
    } ?: run {
      pendingCategoryDeleteId = null
    }
  }

  pendingStorageLocationDeleteId?.let { tagId ->
    draftStorageLocationTags.firstOrNull { it.id == tagId }?.let { tag ->
      ConfirmDeleteDialog(
        title = "删除收纳位置",
        message = "确定删除“${tag.name}”吗？完全匹配这个位置的衣服会清空收纳位置。确认后会先标记删除，点击设置里的完成后才会生效。",
        onDismiss = { pendingStorageLocationDeleteId = null },
        onConfirm = {
          deletedStorageLocationTagIds = (deletedStorageLocationTagIds + tag.id).distinct()
          pendingStorageLocationDeleteId = null
        },
      )
    } ?: run {
      pendingStorageLocationDeleteId = null
    }
  }
}

@Composable
private fun SettingsActionRow(
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun LocalClothingImage(
  imagePath: String,
  refreshKey: Int = 0,
  modifier: Modifier = Modifier,
  sampleSize: Int = 900,
  contentScale: ContentScale = ContentScale.Crop,
) {
  val imageModifiedAt = File(imagePath).lastModified()
  val imageBitmap by produceState<ImageBitmap?>(initialValue = null, imagePath, imageModifiedAt, refreshKey, sampleSize) {
    value = withContext(Dispatchers.IO) { decodeSampledBitmap(imagePath, sampleSize, sampleSize)?.asImageBitmap() }
  }

  if (imageBitmap != null) {
    Image(
      bitmap = imageBitmap!!,
      contentDescription = null,
      modifier = modifier,
      contentScale = contentScale,
    )
  } else {
    Box(
      modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center,
    ) {
      Text("图片")
    }
  }
}

private fun decodeSampledBitmap(
  imagePath: String,
  reqWidth: Int,
  reqHeight: Int,
): Bitmap? {
  val bounds =
    BitmapFactory.Options().apply {
      inJustDecodeBounds = true
      BitmapFactory.decodeFile(imagePath, this)
    }
  val decodeOptions =
    BitmapFactory.Options().apply {
      inSampleSize = calculateInSampleSize(bounds, reqWidth, reqHeight)
    }
  return BitmapFactory.decodeFile(imagePath, decodeOptions)
}

private fun calculateInSampleSize(
  options: BitmapFactory.Options,
  reqWidth: Int,
  reqHeight: Int,
): Int {
  val height = options.outHeight
  val width = options.outWidth
  var inSampleSize = 1

  if (height <= 0 || width <= 0) return inSampleSize

  if (height > reqHeight || width > reqWidth) {
    var halfHeight = height / 2
    var halfWidth = width / 2
    while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
      inSampleSize *= 2
    }
  }
  return inSampleSize
}

private fun filterSummaryLabel(
  dateFilter: PurchaseDateFilter,
  storageLocationFilter: StorageLocationFilter,
): String {
  val dateLabel = purchaseFilterLabel(dateFilter)
  val storageLabel = storageLocationFilterLabel(storageLocationFilter)
  return if (dateFilter.mode == PurchaseDateFilterMode.ALL && storageLocationFilter.mode == StorageLocationFilterMode.ALL) {
    "筛选 全部"
  } else {
    "$dateLabel / $storageLabel"
  }
}

private fun purchaseFilterLabel(filter: PurchaseDateFilter): String =
  when (filter.mode) {
    PurchaseDateFilterMode.ALL -> "购买时间 全部"
    PurchaseDateFilterMode.EMPTY -> "购买时间 未填写"
    PurchaseDateFilterMode.BETWEEN -> "购买 ${filter.startMillis?.let(::formatFullDate).orEmpty()} 至 ${filter.endMillis?.let(::formatFullDate).orEmpty()}"
    PurchaseDateFilterMode.BEFORE -> "购买 ${filter.endMillis?.let(::formatFullDate).orEmpty()} 以前"
    PurchaseDateFilterMode.AFTER -> "购买 ${filter.startMillis?.let(::formatFullDate).orEmpty()} 以后"
  }

private fun storageLocationFilterLabel(filter: StorageLocationFilter): String =
  when (filter.mode) {
    StorageLocationFilterMode.ALL -> "位置 全部"
    StorageLocationFilterMode.EMPTY -> "位置 未填写"
    StorageLocationFilterMode.EXACT -> "位置 ${filter.location}"
  }

private fun <T> List<T>.moved(
  fromIndex: Int,
  toIndex: Int,
): List<T> {
  if (fromIndex !in indices || toIndex !in indices || fromIndex == toIndex) return this
  return toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
}

private fun storageLocationDisplay(item: ClothingItem): String =
  item.storageLocation.takeIf { it.isNotBlank() }?.let { "位置 $it" } ?: "位置未填"

private fun purchaseDateDisplay(item: ClothingItem): String =
  item.purchaseDateMillis?.let { "购买 ${formatFullDate(it)}" } ?: "购买时间未填"

private fun filterModeLabel(mode: PurchaseDateFilterMode): String =
  when (mode) {
    PurchaseDateFilterMode.ALL -> "全部"
    PurchaseDateFilterMode.BETWEEN -> "时间段"
    PurchaseDateFilterMode.BEFORE -> "早于"
    PurchaseDateFilterMode.AFTER -> "晚于"
    PurchaseDateFilterMode.EMPTY -> "未填写"
  }

private fun formatFullDate(timestamp: Long): String =
  dateFormat().format(Date(timestamp))

private fun parseDateInput(value: String): Long? =
  runCatching {
    val cleanValue = value.trim()
    if (cleanValue.isBlank()) {
      null
    } else {
      dateFormat().parse(cleanValue)?.time?.let(::normalizeDateMillis)
    }
  }.getOrNull()

private fun normalizeDateMillis(timestamp: Long): Long {
  val calendar =
    Calendar.getInstance(Locale.CHINA).apply {
      timeInMillis = timestamp
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
  return calendar.timeInMillis
}

private fun todayStartMillis(): Long = normalizeDateMillis(System.currentTimeMillis())

private fun suggestArchiveFileName(): String =
  "试衣间衣橱导出_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.CHINA).format(Date())}.zip"

private fun dateFormat(): SimpleDateFormat =
  SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).apply {
    isLenient = false
  }

@Preview(showBackground = true)
@Composable
private fun WardrobePreview() {
  val categories = defaultWardrobeCategories()
  ShiyijianTheme(dynamicColor = false) {
    WardrobeContent(
      uiState =
        WardrobeUiState(
          items =
            listOf(
              ClothingItem(
                categoryId = categories.first().id,
                imagePath = "",
                note = "白色棉质，通勤",
                purchaseDateMillis = todayStartMillis(),
              ),
            ),
          categories = categories,
          totalCount = 1,
          categoryCounts = categories.map { CategoryCount(it, if (it == categories.first()) 1 else 0) },
        ),
      onCategorySelected = {},
      onCanvasSelected = {},
      onPurchaseFilterClicked = {},
      onManageCategories = {},
      onMigrationClicked = {},
      onAddClicked = {},
      onPreviewImage = {},
      onEditItem = {},
      onDelete = {},
      onReorderCanvasLanes = {},
      snackbarHostState = SnackbarHostState(),
    )
  }
}
