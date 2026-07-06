package com.example.shiyijian.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class PendingCameraImage(
  val uri: Uri,
  val imagePath: String,
)

interface WardrobeRepository {
  val items: StateFlow<List<ClothingItem>>
  val categories: StateFlow<List<WardrobeCategory>>
  val canvasLanes: StateFlow<List<CanvasLane>>
  val storageLocationTags: StateFlow<List<StorageLocationTag>>
  val settings: StateFlow<WardrobeSettings>

  suspend fun addItem(categoryId: String, imagePath: String, note: String, storageLocation: String, purchaseDateMillis: Long?)
  suspend fun updateItem(id: String, categoryId: String, note: String, storageLocation: String, purchaseDateMillis: Long?)
  suspend fun updateItemsBatch(
    itemIds: List<String>,
    updateStorageLocation: Boolean,
    storageLocation: String,
    updatePurchaseDate: Boolean,
    purchaseDateMillis: Long?,
  )
  suspend fun deleteItem(id: String)
  suspend fun deleteItems(ids: List<String>)
  suspend fun reorderItems(itemIds: List<String>)
  suspend fun addCategory(name: String): WardrobeCategory?
  suspend fun renameCategory(id: String, name: String): Boolean
  suspend fun deleteCategory(id: String): Boolean
  suspend fun reorderCategories(categoryIds: List<String>)
  suspend fun applyManagementChanges(
    categories: List<WardrobeCategory>,
    storageLocationTags: List<StorageLocationTag>,
  )
  suspend fun reorderCanvasLanes(categoryIds: List<String>)
  suspend fun addStorageLocationTag(name: String): StorageLocationTag?
  suspend fun renameStorageLocationTag(id: String, name: String): Boolean
  suspend fun deleteStorageLocationTag(id: String): Boolean
  suspend fun setDefaultPurchaseDate(purchaseDateMillis: Long?)
  suspend fun exportArchive(uri: Uri): WardrobeArchiveSummary
  suspend fun importArchive(uri: Uri): WardrobeArchiveSummary
  suspend fun importImage(uri: Uri): String
  suspend fun rotateImage(imagePath: String, degrees: Int)
  suspend fun saveImageToGallery(imagePath: String): Uri
  fun createCameraImage(): PendingCameraImage
  fun deleteImage(imagePath: String)
}

class FileWardrobeRepository(context: Context) : WardrobeRepository {
  private val appContext = context.applicationContext
  private val imageDir = File(appContext.filesDir, IMAGE_DIR).also { it.mkdirs() }
  private val itemFile = File(appContext.filesDir, ITEM_FILE)
  private val categoryFile = File(appContext.filesDir, CATEGORY_FILE)
  private val canvasFile = File(appContext.filesDir, CANVAS_FILE)
  private val storageLocationTagFile = File(appContext.filesDir, STORAGE_LOCATION_TAG_FILE)
  private val settingsFile = File(appContext.filesDir, SETTINGS_FILE)
  private val _categories = MutableStateFlow(loadCategories())
  private val _items = MutableStateFlow(loadItems(_categories.value))
  private val _canvasLanes = MutableStateFlow(loadCanvasLanes(_categories.value))
  private val _storageLocationTags = MutableStateFlow(loadStorageLocationTags())
  private val _settings = MutableStateFlow(loadSettings())

  override val items: StateFlow<List<ClothingItem>> = _items.asStateFlow()
  override val categories: StateFlow<List<WardrobeCategory>> = _categories.asStateFlow()
  override val canvasLanes: StateFlow<List<CanvasLane>> = _canvasLanes.asStateFlow()
  override val storageLocationTags: StateFlow<List<StorageLocationTag>> = _storageLocationTags.asStateFlow()
  override val settings: StateFlow<WardrobeSettings> = _settings.asStateFlow()

  init {
    if (!categoryFile.exists()) saveCategories(_categories.value)
    if (!canvasFile.exists()) saveCanvasLanes(_canvasLanes.value)
    if (!storageLocationTagFile.exists()) saveStorageLocationTags(_storageLocationTags.value)
    if (!settingsFile.exists()) saveSettings(_settings.value)
    saveItems(_items.value)
  }

  override suspend fun addItem(
    categoryId: String,
    imagePath: String,
    note: String,
    storageLocation: String,
    purchaseDateMillis: Long?,
  ) {
    withContext(Dispatchers.IO) {
      val targetCategoryId = validCategoryId(categoryId)
      val item =
        ClothingItem(
          categoryId = targetCategoryId,
          imagePath = imagePath,
          note = note.trim(),
          storageLocation = storageLocation.trim(),
          purchaseDateMillis = purchaseDateMillis,
        )
      val nextItems = listOf(item) + _items.value
      saveItems(nextItems)
      _items.value = nextItems
    }
  }

  override suspend fun updateItem(
    id: String,
    categoryId: String,
    note: String,
    storageLocation: String,
    purchaseDateMillis: Long?,
  ) {
    withContext(Dispatchers.IO) {
      val targetCategoryId = validCategoryId(categoryId)
      val nextItems =
        _items.value.map { item ->
          if (item.id == id) {
            item.copy(
              categoryId = targetCategoryId,
              note = note.trim(),
              storageLocation = storageLocation.trim(),
              purchaseDateMillis = purchaseDateMillis,
              updatedAt = System.currentTimeMillis(),
            )
          } else {
            item
          }
        }
      saveItems(nextItems)
      _items.value = nextItems
    }
  }

  override suspend fun updateItemsBatch(
    itemIds: List<String>,
    updateStorageLocation: Boolean,
    storageLocation: String,
    updatePurchaseDate: Boolean,
    purchaseDateMillis: Long?,
  ) {
    withContext(Dispatchers.IO) {
      val targetIds = itemIds.distinct().toSet()
      if (targetIds.isEmpty() || (!updateStorageLocation && !updatePurchaseDate)) return@withContext

      val cleanStorageLocation = storageLocation.trim()
      val now = System.currentTimeMillis()
      var changed = false
      val nextItems =
        _items.value.map { item ->
          if (item.id !in targetIds) {
            item
          } else {
            val nextStorageLocation = if (updateStorageLocation) cleanStorageLocation else item.storageLocation
            val nextPurchaseDateMillis = if (updatePurchaseDate) purchaseDateMillis else item.purchaseDateMillis
            if (nextStorageLocation == item.storageLocation && nextPurchaseDateMillis == item.purchaseDateMillis) {
              item
            } else {
              changed = true
              item.copy(
                storageLocation = nextStorageLocation,
                purchaseDateMillis = nextPurchaseDateMillis,
                updatedAt = now,
              )
            }
          }
        }
      if (!changed) return@withContext
      saveItems(nextItems)
      _items.value = nextItems
    }
  }

  override suspend fun deleteItem(id: String) {
    withContext(Dispatchers.IO) {
      val item = _items.value.firstOrNull { it.id == id }
      val nextItems = _items.value.filterNot { it.id == id }
      saveItems(nextItems)
      _items.value = nextItems
      item?.imagePath?.let(::deleteImage)
    }
  }

  override suspend fun deleteItems(ids: List<String>) {
    withContext(Dispatchers.IO) {
      val targetIds = ids.distinct().toSet()
      if (targetIds.isEmpty()) return@withContext

      val deletedItems = _items.value.filter { it.id in targetIds }
      if (deletedItems.isEmpty()) return@withContext

      val nextItems = _items.value.filterNot { it.id in targetIds }
      saveItems(nextItems)
      _items.value = nextItems
      deletedItems.forEach { item -> deleteImage(item.imagePath) }
    }
  }

  override suspend fun reorderItems(itemIds: List<String>) {
    withContext(Dispatchers.IO) {
      val currentItems = _items.value
      val itemById = currentItems.associateBy { it.id }
      val reorderedItems = itemIds.distinct().mapNotNull { itemById[it] }
      if (reorderedItems.size < 2) return@withContext

      val reorderedIds = reorderedItems.map { it.id }.toSet()
      var reorderedIndex = 0
      val nextItems =
        currentItems.map { item ->
          if (item.id in reorderedIds) {
            reorderedItems[reorderedIndex++]
          } else {
            item
          }
        }
      if (nextItems == currentItems) return@withContext
      saveItems(nextItems)
      _items.value = nextItems
    }
  }

  override suspend fun addCategory(name: String): WardrobeCategory? =
    withContext(Dispatchers.IO) {
      val cleanName = name.trim()
      if (cleanName.isBlank() || _categories.value.any { it.name == cleanName }) {
        return@withContext null
      }
      val category = WardrobeCategory(name = cleanName)
      val nextCategories = _categories.value + category
      saveCategories(nextCategories)
      _categories.value = nextCategories
      category
    }

  override suspend fun renameCategory(
    id: String,
    name: String,
  ): Boolean =
    withContext(Dispatchers.IO) {
      val cleanName = name.trim()
      if (cleanName.isBlank() || _categories.value.any { it.id != id && it.name == cleanName }) {
        return@withContext false
      }
      val nextCategories =
        _categories.value.map { category ->
          if (category.id == id) category.copy(name = cleanName) else category
        }
      if (nextCategories == _categories.value) return@withContext false
      saveCategories(nextCategories)
      _categories.value = nextCategories
      true
    }

  override suspend fun deleteCategory(id: String): Boolean =
    withContext(Dispatchers.IO) {
      val currentCategories = _categories.value
      if (currentCategories.size <= 1 || currentCategories.none { it.id == id }) {
        return@withContext false
      }
      val nextCategories = currentCategories.filterNot { it.id == id }
      val fallbackCategoryId = nextCategories.first().id
      val nextItems =
        _items.value.map { item ->
          if (item.categoryId == id) item.copy(categoryId = fallbackCategoryId, updatedAt = System.currentTimeMillis()) else item
        }
      val nextCanvasLanes = _canvasLanes.value.filterNot { it.categoryId == id }
      saveCategories(nextCategories)
      saveItems(nextItems)
      saveCanvasLanes(nextCanvasLanes)
      _categories.value = nextCategories
      _items.value = nextItems
      _canvasLanes.value = nextCanvasLanes
      true
    }

  override suspend fun reorderCategories(categoryIds: List<String>) {
    withContext(Dispatchers.IO) {
      val currentCategories = _categories.value
      val categoryById = currentCategories.associateBy { it.id }
      val reorderedCategories = categoryIds.distinct().mapNotNull { categoryById[it] }
      if (reorderedCategories.size < 2) return@withContext

      val reorderedIds = reorderedCategories.map { it.id }.toSet()
      var reorderedIndex = 0
      val nextCategories =
        currentCategories.map { category ->
          if (category.id in reorderedIds) {
            reorderedCategories[reorderedIndex++]
          } else {
            category
          }
        }
      if (nextCategories == currentCategories) return@withContext
      saveCategories(nextCategories)
      _categories.value = nextCategories
    }
  }

  override suspend fun applyManagementChanges(
    categories: List<WardrobeCategory>,
    storageLocationTags: List<StorageLocationTag>,
  ) {
    withContext(Dispatchers.IO) {
      val currentStorageLocationTags = _storageLocationTags.value
      val currentTagsById = currentStorageLocationTags.associateBy { it.id }
      val nextCategories =
        categories
          .map { category -> category.copy(name = category.name.trim()) }
          .filter { it.name.isNotBlank() }
          .distinctBy { it.id }
      val nextStorageLocationTags =
        storageLocationTags
          .map { tag -> tag.copy(name = tag.name.trim()) }
          .filter { it.name.isNotBlank() }
          .distinctBy { it.id }
      if (nextCategories.isEmpty()) return@withContext

      val validCategoryIds = nextCategories.map { it.id }.toSet()
      val fallbackCategoryId = nextCategories.first().id
      val deletedTagNames =
        currentStorageLocationTags
          .filter { tag -> nextStorageLocationTags.none { it.id == tag.id } }
          .map { it.name }
          .toSet()
      val renamedTagsByOldName =
        nextStorageLocationTags.mapNotNull { tag ->
          val currentTag = currentTagsById[tag.id]
          if (currentTag != null && currentTag.name != tag.name) currentTag.name to tag.name else null
        }.toMap()
      val now = System.currentTimeMillis()
      val nextItems =
        _items.value.map { item ->
          val nextCategoryId = if (item.categoryId in validCategoryIds) item.categoryId else fallbackCategoryId
          val nextStorageLocation =
            when {
              item.storageLocation in deletedTagNames -> ""
              item.storageLocation in renamedTagsByOldName -> renamedTagsByOldName.getValue(item.storageLocation)
              else -> item.storageLocation
            }
          if (nextCategoryId == item.categoryId && nextStorageLocation == item.storageLocation) {
            item
          } else {
            item.copy(categoryId = nextCategoryId, storageLocation = nextStorageLocation, updatedAt = now)
          }
        }
      val nextCanvasLanes = _canvasLanes.value.filter { it.categoryId in validCategoryIds }

      saveCategories(nextCategories)
      saveStorageLocationTags(nextStorageLocationTags)
      saveItems(nextItems)
      saveCanvasLanes(nextCanvasLanes)
      _categories.value = nextCategories
      _storageLocationTags.value = nextStorageLocationTags
      _items.value = nextItems
      _canvasLanes.value = nextCanvasLanes
    }
  }

  override suspend fun reorderCanvasLanes(categoryIds: List<String>) {
    withContext(Dispatchers.IO) {
      val validCategoryIds = _categories.value.map { it.id }.toSet()
      val existingByCategory = _canvasLanes.value.associateBy { it.categoryId }
      val nextLanes =
        categoryIds
          .filter { it in validCategoryIds }
          .distinct()
          .map { categoryId ->
            existingByCategory[categoryId] ?: CanvasLane(id = "lane_$categoryId", categoryId = categoryId)
          }
      saveCanvasLanes(nextLanes)
      _canvasLanes.value = nextLanes
    }
  }

  override suspend fun addStorageLocationTag(name: String): StorageLocationTag? =
    withContext(Dispatchers.IO) {
      val cleanName = name.trim()
      if (cleanName.isBlank() || _storageLocationTags.value.any { it.name == cleanName }) {
        return@withContext null
      }
      val tag = StorageLocationTag(name = cleanName)
      val nextTags = _storageLocationTags.value + tag
      saveStorageLocationTags(nextTags)
      _storageLocationTags.value = nextTags
      tag
    }

  override suspend fun renameStorageLocationTag(
    id: String,
    name: String,
  ): Boolean =
    withContext(Dispatchers.IO) {
      val cleanName = name.trim()
      val currentTags = _storageLocationTags.value
      val targetTag = currentTags.firstOrNull { it.id == id } ?: return@withContext false
      if (cleanName.isBlank() || currentTags.any { it.id != id && it.name == cleanName }) {
        return@withContext false
      }
      if (targetTag.name == cleanName) return@withContext false

      val now = System.currentTimeMillis()
      val nextTags =
        currentTags.map { tag ->
          if (tag.id == id) tag.copy(name = cleanName) else tag
        }
      val nextItems =
        _items.value.map { item ->
          if (item.storageLocation == targetTag.name) {
            item.copy(storageLocation = cleanName, updatedAt = now)
          } else {
            item
          }
        }
      saveStorageLocationTags(nextTags)
      saveItems(nextItems)
      _storageLocationTags.value = nextTags
      _items.value = nextItems
      true
    }

  override suspend fun deleteStorageLocationTag(id: String): Boolean =
    withContext(Dispatchers.IO) {
      val currentTags = _storageLocationTags.value
      val targetTag = currentTags.firstOrNull { it.id == id } ?: return@withContext false
      val now = System.currentTimeMillis()
      val nextTags = currentTags.filterNot { it.id == id }
      val nextItems =
        _items.value.map { item ->
          if (item.storageLocation == targetTag.name) {
            item.copy(storageLocation = "", updatedAt = now)
          } else {
            item
          }
        }
      saveStorageLocationTags(nextTags)
      saveItems(nextItems)
      _storageLocationTags.value = nextTags
      _items.value = nextItems
      true
    }

  override suspend fun setDefaultPurchaseDate(purchaseDateMillis: Long?) {
    withContext(Dispatchers.IO) {
      val settings = WardrobeSettings(defaultPurchaseDateMillis = purchaseDateMillis)
      saveSettings(settings)
      _settings.value = settings
    }
  }

  override suspend fun exportArchive(uri: Uri): WardrobeArchiveSummary =
    withContext(Dispatchers.IO) {
      val items = _items.value
      val categories = _categories.value
      val canvasLanes = _canvasLanes.value
      val storageLocationTags = _storageLocationTags.value
      val settings = _settings.value
      val manifest = buildExportManifest(categories, items, canvasLanes, storageLocationTags, settings)

      appContext.contentResolver.openOutputStream(uri).use { rawOutput ->
        requireNotNull(rawOutput) { "无法写入导出文件" }
        ZipOutputStream(rawOutput.buffered()).use { zip ->
          putTextEntry(
            zip = zip,
            name = README_ENTRY,
            text = "试衣间迁移文件\n\nwardrobe_manifest.json 是可读的数据清单，images/ 目录保存衣服图片。\n",
          )
          putTextEntry(zip = zip, name = MANIFEST_ENTRY, text = manifest.toString(2))
          items.forEach { item ->
            val imageFile = File(item.imagePath)
            if (imageFile.isFile) {
              val imageEntry = imageEntryName(item)
              zip.putNextEntry(ZipEntry(imageEntry))
              imageFile.inputStream().use { input -> input.copyTo(zip) }
              zip.closeEntry()
            }
          }
        }
      }

      WardrobeArchiveSummary(
        categoryCount = categories.size,
        itemCount = items.count { File(it.imagePath).isFile },
        canvasLaneCount = canvasLanes.size,
        storageLocationTagCount = storageLocationTags.size,
      )
    }

  override suspend fun importArchive(uri: Uri): WardrobeArchiveSummary =
    withContext(Dispatchers.IO) {
      val tempDir = File(appContext.cacheDir, "wardrobe_import_${System.currentTimeMillis()}").also { it.mkdirs() }
      var manifestText: String? = null
      val imageEntries = mutableMapOf<String, File>()
      try {
        appContext.contentResolver.openInputStream(uri).use { rawInput ->
          requireNotNull(rawInput) { "无法读取导入文件" }
          ZipInputStream(rawInput.buffered()).use { zip ->
            while (true) {
              val entry = zip.nextEntry ?: break
              if (!entry.isDirectory) {
                when {
                  entry.name == MANIFEST_ENTRY -> manifestText = zip.readBytes().toString(Charsets.UTF_8)
                  entry.name.startsWith("images/") -> {
                    val tempImage = File(tempDir, UUID.randomUUID().toString())
                    tempImage.outputStream().use { output -> zip.copyTo(output) }
                    imageEntries[entry.name] = tempImage
                  }
                }
              }
              zip.closeEntry()
            }
          }
        }

        val manifest = JSONObject(requireNotNull(manifestText) { "导入文件缺少数据清单" })
        importManifest(manifest, imageEntries)
      } finally {
        tempDir.deleteRecursively()
      }
    }

  override suspend fun importImage(uri: Uri): String =
    withContext(Dispatchers.IO) {
      imageDir.mkdirs()
      val extension = extensionFor(uri)
      val target = File(imageDir, "gallery_${System.currentTimeMillis()}_${UUID.randomUUID()}.$extension")
      appContext.contentResolver.openInputStream(uri).use { input ->
        requireNotNull(input) { "无法读取所选图片" }
        target.outputStream().use { output -> input.copyTo(output) }
      }
      target.absolutePath
    }

  override suspend fun rotateImage(
    imagePath: String,
    degrees: Int,
  ) {
    withContext(Dispatchers.IO) {
      val normalizedDegrees = degrees % 360
      if (normalizedDegrees == 0) return@withContext

      val imageFile = File(imagePath)
      val imageRoot = imageDir.canonicalPath
      val target = runCatching { imageFile.canonicalFile }.getOrNull()
      require(target != null && target.path.startsWith(imageRoot) && target.isFile) { "图片不存在" }

      val sourceBitmap = requireNotNull(BitmapFactory.decodeFile(target.path)) { "无法读取图片" }
      val rotatedBitmap =
        Bitmap.createBitmap(
          sourceBitmap,
          0,
          0,
          sourceBitmap.width,
          sourceBitmap.height,
          Matrix().apply { postRotate(normalizedDegrees.toFloat()) },
          true,
        )

      val tempFile = File(target.parentFile, "${target.name}.rotating")
      try {
        tempFile.outputStream().use { output ->
          check(rotatedBitmap.compress(compressFormatForPath(target.path), 95, output)) { "无法写入旋转后的图片" }
        }
        check(tempFile.renameTo(target)) { "无法替换原图片" }
      } finally {
        if (tempFile.exists()) tempFile.delete()
        if (rotatedBitmap != sourceBitmap) rotatedBitmap.recycle()
        sourceBitmap.recycle()
      }

      val nextItems =
        _items.value.map { item ->
          if (item.imagePath == target.path) item.copy(updatedAt = System.currentTimeMillis()) else item
        }
      if (nextItems != _items.value) {
        saveItems(nextItems)
        _items.value = nextItems
      }
    }
  }

  override suspend fun saveImageToGallery(imagePath: String): Uri =
    withContext(Dispatchers.IO) {
      val source = File(imagePath)
      require(source.isFile) { "图片不存在" }
      val extension = extensionForPath(source.path)
      val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "image/jpeg"
      val fileName = "试衣间图片_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(Date())}.$extension"
      val resolver = appContext.contentResolver
      val collection =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
          MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
      val values =
        ContentValues().apply {
          put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
          put(MediaStore.Images.Media.MIME_TYPE, mimeType)
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/试衣间")
            put(MediaStore.Images.Media.IS_PENDING, 1)
          }
        }
      val targetUri = requireNotNull(resolver.insert(collection, values)) { "无法创建相册图片" }
      try {
        resolver.openOutputStream(targetUri).use { rawOutput ->
          requireNotNull(rawOutput) { "无法写入相册图片" }
          source.inputStream().use { input -> input.copyTo(rawOutput) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          values.clear()
          values.put(MediaStore.Images.Media.IS_PENDING, 0)
          resolver.update(targetUri, values, null, null)
        }
        targetUri
      } catch (error: Throwable) {
        resolver.delete(targetUri, null, null)
        throw error
      }
    }

  override fun createCameraImage(): PendingCameraImage {
    imageDir.mkdirs()
    val target = File(imageDir, "camera_${System.currentTimeMillis()}_${UUID.randomUUID()}.jpg")
    target.createNewFile()
    val uri =
      FileProvider.getUriForFile(
        appContext,
        "${appContext.packageName}.fileprovider",
        target,
      )
    return PendingCameraImage(uri = uri, imagePath = target.absolutePath)
  }

  override fun deleteImage(imagePath: String) {
    val imageFile = File(imagePath)
    val imageRoot = imageDir.canonicalPath
    val target = runCatching { imageFile.canonicalFile }.getOrNull() ?: return
    if (target.path.startsWith(imageRoot) && target.isFile) {
      target.delete()
    }
  }

  private fun validCategoryId(categoryId: String): String =
    _categories.value.firstOrNull { it.id == categoryId }?.id ?: _categories.value.first().id

  private fun extensionFor(uri: Uri): String {
    val mimeType = appContext.contentResolver.getType(uri)
    return MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: "jpg"
  }

  private fun buildExportManifest(
    categories: List<WardrobeCategory>,
    items: List<ClothingItem>,
    canvasLanes: List<CanvasLane>,
    storageLocationTags: List<StorageLocationTag>,
    settings: WardrobeSettings,
  ): JSONObject =
    JSONObject()
      .put("format", ARCHIVE_FORMAT)
      .put("version", ARCHIVE_VERSION)
      .put("exportedAt", System.currentTimeMillis())
      .put(
        "categories",
        JSONArray(
          categories.map { category ->
            JSONObject()
              .put("id", category.id)
              .put("name", category.name)
              .put("createdAt", category.createdAt)
          },
        ),
      )
      .put(
        "items",
        JSONArray(
          items.map { item ->
            JSONObject()
              .put("id", item.id)
              .put("categoryId", item.categoryId)
              .put("categoryName", categories.firstOrNull { it.id == item.categoryId }?.name.orEmpty())
              .put("imageFile", if (File(item.imagePath).isFile) imageEntryName(item) else "")
              .put("note", item.note)
              .put("storageLocation", item.storageLocation)
              .put("purchaseDate", item.purchaseDateMillis?.let(::formatArchiveDate) ?: JSONObject.NULL)
              .put("purchaseDateMillis", item.purchaseDateMillis ?: JSONObject.NULL)
              .put("createdAt", item.createdAt)
              .put("updatedAt", item.updatedAt)
          },
        ),
      )
      .put(
        "canvasLanes",
        JSONArray(
          canvasLanes.map { lane ->
            JSONObject()
              .put("id", lane.id)
              .put("categoryId", lane.categoryId)
              .put("categoryName", categories.firstOrNull { it.id == lane.categoryId }?.name.orEmpty())
              .put("createdAt", lane.createdAt)
          },
        ),
      )
      .put(
        "storageLocationTags",
        JSONArray(
          storageLocationTags.map { tag ->
            JSONObject()
              .put("id", tag.id)
              .put("name", tag.name)
              .put("createdAt", tag.createdAt)
          },
        ),
      )
      .put(
        "settings",
        JSONObject()
          .put("defaultPurchaseDate", settings.defaultPurchaseDateMillis?.let(::formatArchiveDate) ?: JSONObject.NULL)
          .put("defaultPurchaseDateMillis", settings.defaultPurchaseDateMillis ?: JSONObject.NULL),
      )

  private fun importManifest(
    manifest: JSONObject,
    imageEntries: Map<String, File>,
  ): WardrobeArchiveSummary {
    val now = System.currentTimeMillis()
    val currentCategories = _categories.value.toMutableList()
    val currentItems = _items.value.toMutableList()
    val currentCanvasLanes = _canvasLanes.value.toMutableList()
    val currentStorageLocationTags = _storageLocationTags.value.toMutableList()
    val usedCategoryIds = currentCategories.map { it.id }.toMutableSet()
    val usedItemIds = currentItems.map { it.id }.toMutableSet()
    val usedLaneIds = currentCanvasLanes.map { it.id }.toMutableSet()
    val usedStorageLocationTagIds = currentStorageLocationTags.map { it.id }.toMutableSet()
    val categoryIdMap = mutableMapOf<String, String>()
    val importedCategories = manifest.optJSONArray("categories") ?: JSONArray()

    for (index in 0 until importedCategories.length()) {
      val categoryJson = importedCategories.optJSONObject(index) ?: continue
      val originalId = categoryJson.optString("id")
      val name = categoryJson.optString("name").trim()
      if (name.isBlank()) continue
      val existing = currentCategories.firstOrNull { it.name == name }
      if (existing != null) {
        if (originalId.isNotBlank()) categoryIdMap[originalId] = existing.id
      } else {
        val categoryId = uniqueId(originalId, usedCategoryIds)
        currentCategories +=
          WardrobeCategory(
            id = categoryId,
            name = name,
            createdAt = categoryJson.optLong("createdAt", now),
          )
        if (originalId.isNotBlank()) categoryIdMap[originalId] = categoryId
      }
    }

    val importedItems = manifest.optJSONArray("items") ?: JSONArray()
    var importedItemCount = 0
    for (index in 0 until importedItems.length()) {
      val itemJson = importedItems.optJSONObject(index) ?: continue
      val imageEntry = itemJson.optString("imageFile")
      val tempImage = imageEntries[imageEntry] ?: continue
      val categoryId =
        categoryIdMap[itemJson.optString("categoryId")]
          ?: currentCategories.firstOrNull { it.name == itemJson.optString("categoryName") }?.id
          ?: currentCategories.firstOrNull()?.id
          ?: continue
      val targetImage = File(imageDir, "import_${now}_${UUID.randomUUID()}.${extensionForPath(imageEntry)}")
      tempImage.copyTo(targetImage, overwrite = false)
      val originalId = itemJson.optString("id")
      val itemId = uniqueId(originalId, usedItemIds)
      currentItems +=
        ClothingItem(
          id = itemId,
          categoryId = categoryId,
          imagePath = targetImage.absolutePath,
          note = itemJson.optString("note").trim(),
          storageLocation = itemJson.optString("storageLocation").trim(),
          purchaseDateMillis = itemJson.optNullableLong("purchaseDateMillis") ?: parseArchiveDate(itemJson.optString("purchaseDate")),
          createdAt = itemJson.optLong("createdAt", now),
          updatedAt = itemJson.optLong("updatedAt", itemJson.optLong("createdAt", now)),
        )
      importedItemCount += 1
    }

    val importedCanvasLanes = manifest.optJSONArray("canvasLanes") ?: JSONArray()
    var importedLaneCount = 0
    for (index in 0 until importedCanvasLanes.length()) {
      val laneJson = importedCanvasLanes.optJSONObject(index) ?: continue
      val categoryId =
        categoryIdMap[laneJson.optString("categoryId")]
          ?: currentCategories.firstOrNull { it.name == laneJson.optString("categoryName") }?.id
          ?: currentCategories.firstOrNull()?.id
          ?: continue
      val laneId = uniqueId(laneJson.optString("id"), usedLaneIds)
      currentCanvasLanes +=
        CanvasLane(
          id = laneId,
          categoryId = categoryId,
          createdAt = laneJson.optLong("createdAt", now),
      )
      importedLaneCount += 1
    }

    val importedStorageLocationTags = manifest.optJSONArray("storageLocationTags") ?: JSONArray()
    for (index in 0 until importedStorageLocationTags.length()) {
      val tagJson = importedStorageLocationTags.optJSONObject(index) ?: continue
      val name = tagJson.optString("name").trim()
      if (name.isBlank() || currentStorageLocationTags.any { it.name == name }) continue
      currentStorageLocationTags +=
        StorageLocationTag(
          id = uniqueId(tagJson.optString("id"), usedStorageLocationTagIds),
          name = name,
          createdAt = tagJson.optLong("createdAt", now),
        )
    }

    val importedSettings = manifest.optJSONObject("settings")
    val nextSettings =
      importedSettings?.let {
        WardrobeSettings(
          defaultPurchaseDateMillis = it.optNullableLong("defaultPurchaseDateMillis") ?: parseArchiveDate(it.optString("defaultPurchaseDate")),
        )
      } ?: _settings.value

    val nextItems = currentItems.sortedByDescending { it.createdAt }
    saveCategories(currentCategories)
    saveItems(nextItems)
    saveCanvasLanes(currentCanvasLanes)
    saveStorageLocationTags(currentStorageLocationTags)
    saveSettings(nextSettings)
    _categories.value = currentCategories
    _items.value = nextItems
    _canvasLanes.value = currentCanvasLanes
    _storageLocationTags.value = currentStorageLocationTags
    _settings.value = nextSettings

    return WardrobeArchiveSummary(
      categoryCount = importedCategories.length(),
      itemCount = importedItemCount,
      canvasLaneCount = importedLaneCount,
      storageLocationTagCount = importedStorageLocationTags.length(),
    )
  }

  private fun putTextEntry(
    zip: ZipOutputStream,
    name: String,
    text: String,
  ) {
    zip.putNextEntry(ZipEntry(name))
    zip.write(text.toByteArray(Charsets.UTF_8))
    zip.closeEntry()
  }

  private fun imageEntryName(item: ClothingItem): String =
    "images/${item.id}.${extensionForPath(item.imagePath)}"

  private fun extensionForPath(path: String): String =
    File(path).extension
      .lowercase()
      .filter { it.isLetterOrDigit() }
      .ifBlank { "jpg" }

  private fun compressFormatForPath(path: String): Bitmap.CompressFormat =
    when (extensionForPath(path)) {
      "png" -> Bitmap.CompressFormat.PNG
      "webp" ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          Bitmap.CompressFormat.WEBP_LOSSLESS
        } else {
          @Suppress("DEPRECATION")
          Bitmap.CompressFormat.WEBP
        }
      else -> Bitmap.CompressFormat.JPEG
    }

  private fun uniqueId(
    preferred: String,
    usedIds: MutableSet<String>,
  ): String {
    val cleanPreferred = preferred.trim()
    if (cleanPreferred.isNotBlank() && usedIds.add(cleanPreferred)) return cleanPreferred
    while (true) {
      val generated = UUID.randomUUID().toString()
      if (usedIds.add(generated)) return generated
    }
  }

  private fun loadCategories(): List<WardrobeCategory> {
    if (!categoryFile.exists()) return defaultWardrobeCategories()
    return runCatching {
      val array = JSONArray(categoryFile.readText())
      buildList {
        for (index in 0 until array.length()) {
          val category = array.getJSONObject(index)
          val name = category.optString("name").trim()
          if (name.isNotBlank()) {
            add(
              WardrobeCategory(
                id = category.optString("id", UUID.randomUUID().toString()),
                name = name,
                createdAt = category.optLong("createdAt", System.currentTimeMillis()),
              ),
            )
          }
        }
      }.distinctBy { it.id }.ifEmpty { defaultWardrobeCategories() }
    }.getOrDefault(defaultWardrobeCategories())
  }

  private fun loadItems(categories: List<WardrobeCategory>): List<ClothingItem> {
    if (!itemFile.exists()) return emptyList()
    val categoryIds = categories.map { it.id }.toSet()
    val fallbackCategoryId = categories.first().id
    return runCatching {
      val array = JSONArray(itemFile.readText())
      buildList {
        for (index in 0 until array.length()) {
          val item = array.getJSONObject(index)
          val rawCategoryId =
            item.optString("categoryId").ifBlank {
              legacyCategoryId(item.optString("category"))
            }
          val categoryId = rawCategoryId.takeIf { it in categoryIds } ?: fallbackCategoryId
          val legacyNote =
            listOf(item.optString("name"), item.optString("color"))
              .map { it.trim() }
              .filter { it.isNotBlank() }
              .joinToString(" ")
          val note = item.optString("note").ifBlank { legacyNote }
          add(
            ClothingItem(
              id = item.optString("id", UUID.randomUUID().toString()),
              categoryId = categoryId,
              imagePath = item.optString("imagePath"),
              note = note,
              storageLocation = item.optString("storageLocation").trim(),
              purchaseDateMillis = item.optNullableLong("purchaseDateMillis"),
              createdAt = item.optLong("createdAt", System.currentTimeMillis()),
              updatedAt = item.optLong("updatedAt", item.optLong("createdAt", System.currentTimeMillis())),
            ),
          )
        }
      }.filter { it.imagePath.isNotBlank() }
    }.getOrDefault(emptyList())
  }

  private fun saveItems(items: List<ClothingItem>) {
    val array =
      JSONArray(
        items.map { item ->
          JSONObject()
            .put("id", item.id)
            .put("categoryId", item.categoryId)
            .put("imagePath", item.imagePath)
            .put("note", item.note)
            .put("storageLocation", item.storageLocation)
            .put("purchaseDateMillis", item.purchaseDateMillis ?: JSONObject.NULL)
            .put("createdAt", item.createdAt)
            .put("updatedAt", item.updatedAt)
        },
      )
    itemFile.writeText(array.toString())
  }

  private fun saveCategories(categories: List<WardrobeCategory>) {
    val array =
      JSONArray(
        categories.map { category ->
          JSONObject()
            .put("id", category.id)
            .put("name", category.name)
            .put("createdAt", category.createdAt)
        },
      )
    categoryFile.writeText(array.toString())
  }

  private fun loadCanvasLanes(categories: List<WardrobeCategory>): List<CanvasLane> {
    if (!canvasFile.exists()) return emptyList()
    val categoryIds = categories.map { it.id }.toSet()
    val fallbackCategoryId = categories.firstOrNull()?.id ?: return emptyList()
    return runCatching {
      val array = JSONArray(canvasFile.readText())
      buildList {
        for (index in 0 until array.length()) {
          val lane = array.getJSONObject(index)
          val categoryId = lane.optString("categoryId").takeIf { it in categoryIds } ?: fallbackCategoryId
          add(
            CanvasLane(
              id = lane.optString("id", UUID.randomUUID().toString()),
              categoryId = categoryId,
              createdAt = lane.optLong("createdAt", System.currentTimeMillis()),
            ),
          )
        }
      }.distinctBy { it.id }
    }.getOrDefault(emptyList())
  }

  private fun saveCanvasLanes(canvasLanes: List<CanvasLane>) {
    val array =
      JSONArray(
        canvasLanes.map { lane ->
          JSONObject()
            .put("id", lane.id)
            .put("categoryId", lane.categoryId)
            .put("createdAt", lane.createdAt)
        },
      )
    canvasFile.writeText(array.toString())
  }

  private fun loadStorageLocationTags(): List<StorageLocationTag> {
    if (!storageLocationTagFile.exists()) return emptyList()
    return runCatching {
      val array = JSONArray(storageLocationTagFile.readText())
      buildList {
        for (index in 0 until array.length()) {
          val tag = array.getJSONObject(index)
          val name = tag.optString("name").trim()
          if (name.isNotBlank()) {
            add(
              StorageLocationTag(
                id = tag.optString("id", UUID.randomUUID().toString()),
                name = name,
                createdAt = tag.optLong("createdAt", System.currentTimeMillis()),
              ),
            )
          }
        }
      }.distinctBy { it.name }
    }.getOrDefault(emptyList())
  }

  private fun saveStorageLocationTags(tags: List<StorageLocationTag>) {
    val array =
      JSONArray(
        tags.map { tag ->
          JSONObject()
            .put("id", tag.id)
            .put("name", tag.name)
            .put("createdAt", tag.createdAt)
        },
      )
    storageLocationTagFile.writeText(array.toString())
  }

  private fun loadSettings(): WardrobeSettings {
    if (!settingsFile.exists()) return WardrobeSettings()
    return runCatching {
      val json = JSONObject(settingsFile.readText())
      WardrobeSettings(defaultPurchaseDateMillis = json.optNullableLong("defaultPurchaseDateMillis"))
    }.getOrDefault(WardrobeSettings())
  }

  private fun saveSettings(settings: WardrobeSettings) {
    settingsFile.writeText(
      JSONObject()
        .put("defaultPurchaseDateMillis", settings.defaultPurchaseDateMillis ?: JSONObject.NULL)
        .toString(),
    )
  }

  private companion object {
    const val ITEM_FILE = "wardrobe_items.json"
    const val CATEGORY_FILE = "wardrobe_categories.json"
    const val CANVAS_FILE = "wardrobe_canvas_lanes.json"
    const val STORAGE_LOCATION_TAG_FILE = "wardrobe_storage_location_tags.json"
    const val SETTINGS_FILE = "wardrobe_settings.json"
    const val IMAGE_DIR = "wardrobe_images"
    const val ARCHIVE_FORMAT = "shiyijian-wardrobe-export"
    const val ARCHIVE_VERSION = 1
    const val README_ENTRY = "README.txt"
    const val MANIFEST_ENTRY = "wardrobe_manifest.json"
  }
}

private fun JSONObject.optNullableLong(name: String): Long? =
  if (has(name) && !isNull(name)) optLong(name) else null

private fun formatArchiveDate(timestamp: Long): String =
  SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(timestamp))

private fun parseArchiveDate(value: String): Long? =
  runCatching {
    if (value.isBlank() || value == "null") null else SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).parse(value)?.time
  }.getOrNull()
