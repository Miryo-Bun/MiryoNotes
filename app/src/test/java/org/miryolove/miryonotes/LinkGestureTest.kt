package org.miryolove.miryonotes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Gesture contract of 1.2.0, checked inside the real reading view:
 * single tap opens the action menu, double tap goes straight to the link editor
 * and never opens the link.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = MiryoApp::class, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LinkGestureTest {

    private val compose = createAndroidComposeRule<MainActivity>()

    private val cleanDatabase = object : org.junit.rules.ExternalResource() {
        override fun before() {
            val context =
                androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            org.miryolove.miryonotes.data.db.MiryoDatabase.resetForTests(context)
            org.miryolove.miryonotes.AppGraph.resetForTests(context)
        }
    }

    @get:Rule
    val rules: org.junit.rules.TestRule =
        org.junit.rules.RuleChain.outerRule(cleanDatabase).around(compose)

    /** The whole note body is one link, so the left part of the paragraph is always the link. */
    private val link = "https://miryolove.org"

    /** A point inside the first characters of the paragraph. */
    private val insideLink = Offset(24f, 18f)

    private fun createNoteWithOnlyALink() {
        compose.onNodeWithContentDescription("Создать заметку").performClick()
        compose.onNodeWithText("Текстовая заметка").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size >= 2
        }
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Ссылка")
        compose.onAllNodes(hasSetTextAction())[1].performTextInput(link)
        compose.onNodeWithContentDescription("Просмотр").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText(link)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun singleTapOpensTheActionMenu() {
        createNoteWithOnlyALink()

        compose.onNodeWithText(link).performTouchInput { click(insideLink) }
        // A single tap is confirmed only after the double-tap window elapses.
        compose.waitUntil(4_000) {
            compose.onAllNodes(hasText("Открыть")).fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("Открыть").assertExists()
        compose.onNodeWithText("Редактировать ссылку").assertExists()
        compose.onNodeWithText("Копировать ссылку").assertExists()
        // A single tap must never leave the app.
        compose.activityRule.scenario.onActivity { activity ->
            assertNull(shadowOf(activity).nextStartedActivity)
        }
    }

    @Test
    fun doubleTapOpensTheLinkEditorAndNeverOpensTheLink() {
        createNoteWithOnlyALink()

        compose.onNodeWithText(link).performTouchInput { doubleClick(insideLink) }
        compose.waitForIdle()

        compose.onNodeWithText("Редактировать ссылку").assertExists()
        compose.onNodeWithText("Адрес ссылки").assertExists()
        compose.onNodeWithText("Отображаемый текст").assertExists()
        compose.activityRule.scenario.onActivity { activity ->
            assertNull("Double tap must not open the link", shadowOf(activity).nextStartedActivity)
        }
    }

    @Test
    fun cancelClosesTheEditorWithoutChangingTheNote() {
        createNoteWithOnlyALink()

        compose.onNodeWithText(link).performTouchInput { doubleClick(insideLink) }
        compose.waitForIdle()
        compose.onNodeWithText("Отмена").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Редактировать ссылку").assertDoesNotExist()
        compose.onNodeWithText(link).assertExists()
    }

    @Test
    fun systemBackClosesTheEditorFirst() {
        createNoteWithOnlyALink()

        compose.onNodeWithText(link).performTouchInput { doubleClick(insideLink) }
        compose.waitForIdle()
        compose.onNodeWithText("Адрес ссылки").assertExists()

        compose.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        compose.waitForIdle()

        // The panel is gone, but the note itself is still open.
        compose.onNodeWithText("Адрес ссылки").assertDoesNotExist()
        compose.onNodeWithText(link).assertExists()
    }
}
