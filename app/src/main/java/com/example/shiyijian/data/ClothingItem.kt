package com.example.shiyijian.data

import java.util.UUID

data class ClothingItem(
  val id: String = UUID.randomUUID().toString(),
  val categoryId: String,
  val imagePath: String,
  val note: String = "",
  val storageLocation: String = "",
  val purchaseDateMillis: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = createdAt,
)

data class WardrobeCategory(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val createdAt: Long = System.currentTimeMillis(),
)

data class CategoryCount(
  val category: WardrobeCategory,
  val count: Int,
)

data class CanvasLane(
  val id: String = UUID.randomUUID().toString(),
  val categoryId: String,
  val createdAt: Long = System.currentTimeMillis(),
)

data class WardrobeSettings(
  val defaultPurchaseDateMillis: Long? = null,
)

data class StorageLocationTag(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val createdAt: Long = System.currentTimeMillis(),
)

data class WardrobeArchiveSummary(
  val categoryCount: Int,
  val itemCount: Int,
  val canvasLaneCount: Int,
  val storageLocationTagCount: Int = 0,
)

fun defaultWardrobeCategories(): List<WardrobeCategory> =
  listOf(
    WardrobeCategory(id = "top", name = "上衣"),
    WardrobeCategory(id = "bottom", name = "下装"),
    WardrobeCategory(id = "shoes", name = "鞋子"),
    WardrobeCategory(id = "accessory", name = "配饰"),
  )

fun legacyCategoryId(id: String): String =
  when (id) {
    "TOP" -> "top"
    "BOTTOM" -> "bottom"
    "OUTERWEAR" -> "outerwear"
    "DRESS" -> "dress"
    "SHOES" -> "shoes"
    "ACCESSORY" -> "accessory"
    "OTHER" -> "other"
    else -> id.lowercase()
  }
