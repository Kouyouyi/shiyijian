package com.example.shiyijian.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.shiyijian.data.defaultWardrobeCategories
import com.example.shiyijian.theme.ShiyijianTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class MainScreenTest {
  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Before
  fun setup() {
    composeTestRule.setContent {
      ShiyijianTheme(dynamicColor = false) {
        WardrobeContent(
          uiState = WardrobeUiState(categories = defaultWardrobeCategories()),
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
  }

  @Test
  fun title_exists() {
    composeTestRule.onNodeWithText("试衣间").assertExists()
  }
}
