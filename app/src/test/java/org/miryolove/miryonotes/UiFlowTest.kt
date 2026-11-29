package org.miryolove.miryonotes

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * End-to-end UI smoke test: create a note from the FAB, type a title and body,
 * leave the editor (which forces a save) and check that the note appears in the list.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = MiryoApp::class, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiFlowTest {

    private val compose = createAndroidComposeRule<MainActivity>()

    /** Each UI test needs a clean database: Room and AppGraph cache their instances statically. */
    private val cleanDatabase = object : org.junit.rules.ExternalResource() {
        override fun before() {
            val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            org.miryolove.miryonotes.data.db.MiryoDatabase.resetForTests(context)
            org.miryolove.miryonotes.AppGraph.resetForTests(context)
        }
    }

    @get:Rule
    val rules: org.junit.rules.TestRule =
        org.junit.rules.RuleChain.outerRule(cleanDatabase).around(compose)


    @Test
    fun createsNoteTypesTextAndAutosaves() {
        compose.onNodeWithText("Пока нет заметок").assertExists()

        compose.onNodeWithContentDescription("Создать заметку").performClick()
        compose.onNodeWithText("Текстовая заметка").performClick()

        compose.waitUntil(5_000) {
            compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size >= 2
        }

        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Моя заметка")
        compose.onAllNodes(hasSetTextAction())[1].performTextInput("Привет, MiryoNotes")

        compose.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }

        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("Моя заметка")).fetchSemanticsNodes().isNotEmpty()
        }

        assertTrue(
            compose.onAllNodes(hasText("Моя заметка")).fetchSemanticsNodes().isNotEmpty()
        )
        compose.onNodeWithText("Привет, MiryoNotes", substring = true).assertExists()

        // Re-open the note and archive it from the editor menu.
        compose.onNodeWithText("Моя заметка").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size >= 2
        }
        compose.onNodeWithContentDescription("Действия").performClick()
        compose.onNodeWithText("Архивировать").performClick()

        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("Пока нет заметок")).fetchSemanticsNodes().isNotEmpty()
        }

        // The archive tab must contain the note.
        compose.onNodeWithText("Архив").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("Моя заметка")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Моя заметка").assertExists()
    }
}
