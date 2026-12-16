package com.trovelab.puddingdock

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.trovelab.puddingdock.ui.navigation.NavigationDock
import com.trovelab.puddingdock.ui.navigation.NavigationDockDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationDockSemanticsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun exposesTabsAndReportsReselection() {
        val selected = mutableIntStateOf(0)
        val selectedCalls = mutableListOf<Int>()
        val reselectedCalls = mutableListOf<Int>()

        compose.setContent {
            MaterialTheme {
                NavigationDock(
                    destinations = listOf(
                        NavigationDockDestination(Icons.Outlined.Home, "Home"),
                        NavigationDockDestination(Icons.Outlined.Search, "Search"),
                        NavigationDockDestination(Icons.Outlined.Settings, "Settings"),
                    ),
                    selectedIndex = selected.intValue,
                    onSelected = {
                        selectedCalls += it
                        selected.intValue = it
                    },
                    onReselected = { reselectedCalls += it },
                )
            }
        }

        val home = compose.onNodeWithContentDescription("Home")
        val search = compose.onNodeWithContentDescription("Search")

        home.assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            .assertHasClickAction()
        search.assertIsNotSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            .assertHasClickAction()

        // The accessibility click action on the selected destination should
        // fire onReselected, not onSelected.
        home.performClick()
        compose.runOnIdle {
            assertEquals(listOf(0), reselectedCalls)
            assertTrue(selectedCalls.isEmpty())
        }

        // Touch still goes through the dock's own gesture layer; tapping
        // another destination changes the selection.
        search.performTouchInput { click() }
        compose.waitForIdle()
        search.assertIsSelected()
        home.assertIsNotSelected()
        compose.runOnIdle {
            assertEquals(listOf(1), selectedCalls)
            assertEquals(listOf(0), reselectedCalls)
        }

        // Touching the current destination again fires onReselected without
        // firing onSelected again.
        search.performTouchInput { click() }
        compose.waitForIdle()
        compose.runOnIdle {
            assertEquals(listOf(0, 1), reselectedCalls)
            assertEquals(listOf(1), selectedCalls)
        }
    }
}
