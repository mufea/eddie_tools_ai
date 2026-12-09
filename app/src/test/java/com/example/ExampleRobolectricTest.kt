package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Prof Eddie", appName)
  }

  @Test
  fun testViewModelInitialization() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    AppContextProvider.init(context)
    val viewModel = com.example.ui.chat.ChatViewModel()
    val state = viewModel.uiState.value
    assert(state.selectedModel.displayName.isNotEmpty())
  }

  @Test
  fun testTokenCalculations() {
    val state = com.example.ui.chat.ChatUiState(
      tokenUsages = listOf(
        com.example.data.db.TokenUsageEntity(
          id = "test-usage-1",
          featureType = "Text Generation",
          detail = "Unit test usage",
          tokenCost = 99.0,
          timestamp = 0L,
          userEmail = "test@example.com"
        )
      )
    )
    assertEquals("99", state.getFormattedConsumedTokens())
    val formattedSpent = state.getFormattedConsumedTokens()
    assertEquals("99", formattedSpent)
  }

  @Test
  fun testMainActivityLifecycle() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    AppContextProvider.init(context)
    val activityController = Robolectric.buildActivity(MainActivity::class.java)
    activityController.create().start().resume()
    assert(activityController.get() != null)
  }
}
