package org.miryolove.miryonotes

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * End-to-end checks of the link feature inside the real editor:
 * typing, preview highlighting, tap/long-press actions, the 1.2.0 link editor
 * (address and display text), persistence after reopening, and returning to
 * editing without losing a single character.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = MiryoApp::class, qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EditorLinkFlowTest {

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


    private val body =
        "Сайт https://miryolove.org, почта hi@miryolove.org, тел. +7 (999) 123-45-67."

    private fun createNote(title: String, content: String) {
        compose.onNodeWithContentDescription("Создать заметку").performClick()
        compose.onNodeWithText("Текстовая заметка").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size >= 2
        }
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput(title)
        compose.onAllNodes(hasSetTextAction())[1].performTextInput(content)
    }

    private fun createNoteWithLinks() = createNote("Ссылки", body)

    private fun showPreview() {
        compose.onNodeWithContentDescription("Просмотр").performClick()
        compose.waitForIdle()
    }

    private fun showEditor() {
        compose.onNodeWithContentDescription("Редактирование").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size >= 2
        }
    }

    private fun invokeCustomAction(text: String, label: String) {
        val node = compose.onNodeWithText(text).fetchSemanticsNode()
        val actions = node.config[SemanticsActions.CustomActions]
        val action = actions.firstOrNull { it.label == label }
            ?: error("No action <$label> in ${actions.map { it.label }}")
        compose.runOnUiThread { action.action() }
        compose.waitForIdle()
    }

    /** The dialog is the only place with text fields while the note is in preview mode. */
    private fun editAddress(value: String) {
        compose.onAllNodes(hasSetTextAction())[0].performTextReplacement(value)
        compose.waitForIdle()
    }

    private fun editLabel(value: String) {
        compose.onAllNodes(hasSetTextAction())[1].performTextReplacement(value)
        compose.waitForIdle()
    }

    private fun openLinkEditorFromMenu() {
        invokeCustomAction(body, "Действия со ссылкой")
        compose.onNodeWithText("Редактировать ссылку").performClick()
        compose.waitForIdle()
    }

    @Test
    fun linksAreHighlightedAndActionableInPreviewAndEditingKeepsText() {
        createNoteWithLinks()

        // Preview mode: the text is rendered read-only with tappable links.
        showPreview()
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText(body)).fetchSemanticsNodes().isNotEmpty()
        }

        // "Открыть ссылку" must start a standard ACTION_VIEW intent.
        invokeCustomAction(body, "Открыть ссылку")
        compose.activityRule.scenario.onActivity { activity ->
            val intent = shadowOf(activity).nextStartedActivity
            assertNotNull("Expected a browser Intent", intent)
            assertEquals(Intent.ACTION_VIEW, intent.action)
            assertEquals("https://miryolove.org", intent.data.toString())
        }

        // Long press menu: open / edit / copy / share.
        invokeCustomAction(body, "Действия со ссылкой")
        compose.onNodeWithText("Открыть").assertExists()
        compose.onNodeWithText("Редактировать ссылку").assertExists()
        compose.onNodeWithText("Копировать ссылку").assertExists()
        compose.onNodeWithText("Поделиться ссылкой").assertExists()

        compose.onNodeWithText("Копировать ссылку").performClick()
        compose.waitForIdle()

        compose.activityRule.scenario.onActivity { activity ->
            val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            assertEquals(
                "https://miryolove.org",
                clipboard.primaryClip?.getItemAt(0)?.text.toString()
            )
        }

        // Back to editing: the note content is byte-for-byte the same.
        showEditor()
        compose.onNodeWithText(body).assertExists()
        compose.onNodeWithText("Ссылки").assertExists()
    }

    @Test
    fun editingTheAddressUpdatesTheNoteAndNeverOpensTheLink() {
        createNoteWithLinks()
        showPreview()

        openLinkEditorFromMenu()
        // The dialog is pre-filled with the current address and label.
        compose.onNodeWithText("Редактировать ссылку").assertExists()
        editAddress("https://miryolove.org/new")
        compose.onNodeWithText("Сохранить").performClick()
        compose.waitForIdle()

        // A save must not start any activity.
        compose.activityRule.scenario.onActivity { activity ->
            assertNull("Saving a link must not open it", shadowOf(activity).nextStartedActivity)
        }

        val expected = body.replace("https://miryolove.org", "https://miryolove.org/new")
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText(expected)).fetchSemanticsNodes().isNotEmpty()
        }

        // The stored note text contains exactly the new address, once.
        showEditor()
        compose.onNodeWithText(expected).assertExists()
        compose.onNodeWithText("https://miryolove.org,", substring = true).assertDoesNotExist()
    }

    @Test
    fun editingTheDisplayTextIsShownCollapsedInTheNote() {
        createNoteWithLinks()
        showPreview()

        openLinkEditorFromMenu()
        editLabel("MiryoLove")
        compose.onNodeWithText("Сохранить").performClick()
        compose.waitForIdle()

        // Preview collapses [MiryoLove](url) to MiryoLove.
        val collapsed = body.replace("https://miryolove.org", "MiryoLove")
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText(collapsed)).fetchSemanticsNodes().isNotEmpty()
        }

        // The note itself stays plain text with a Markdown inline link.
        showEditor()
        compose.onNodeWithText("[MiryoLove](https://miryolove.org)", substring = true).assertExists()
    }

    @Test
    fun editedNoteSurvivesClosingAndReopening() {
        createNoteWithLinks()
        showPreview()

        openLinkEditorFromMenu()
        editAddress("https://example.com/page")
        compose.onNodeWithText("Сохранить").performClick()
        compose.waitForIdle()

        // Leave the editor (forces a save) and open the note again from the list.
        compose.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("Ссылки")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Ссылки").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size >= 2
        }

        val expected = body.replace("https://miryolove.org", "https://example.com/page")
        compose.onNodeWithText(expected).assertExists()
    }

    @Test
    fun markdownLinkCopyUsesTheAddressNotTheMarkdownSyntax() {
        createNote("Сайт", "[MiryoLove](https://miryolove.org) — мой сайт")
        showPreview()

        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText("MiryoLove — мой сайт")).fetchSemanticsNodes().isNotEmpty()
        }

        invokeCustomAction("MiryoLove — мой сайт", "Действия со ссылкой")
        compose.onNodeWithText("Копировать ссылку").performClick()
        compose.waitForIdle()

        compose.activityRule.scenario.onActivity { activity ->
            val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            assertEquals(
                "https://miryolove.org",
                clipboard.primaryClip?.getItemAt(0)?.text.toString()
            )
        }

        // Opening the same link goes to the address, and a tap never modifies the note.
        invokeCustomAction("MiryoLove — мой сайт", "Открыть ссылку")
        compose.activityRule.scenario.onActivity { activity ->
            val intent = shadowOf(activity).nextStartedActivity
            assertNotNull(intent)
            assertEquals("https://miryolove.org", intent.data.toString())
        }
        showEditor()
        compose.onNodeWithText("[MiryoLove](https://miryolove.org) — мой сайт").assertExists()
    }

    @Test
    fun unicodeLinkOpensAsPunycodeAndTextStaysUntouched() {
        val note = "Сайт https://пример.рф/путь работает"
        createNote("Unicode", note)
        showPreview()

        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText(note)).fetchSemanticsNodes().isNotEmpty()
        }

        invokeCustomAction(note, "Открыть ссылку")
        compose.activityRule.scenario.onActivity { activity ->
            val intent = shadowOf(activity).nextStartedActivity
            assertNotNull(intent)
            assertEquals(Intent.ACTION_VIEW, intent.action)
            assertTrue(
                "Host must be converted to punycode, was ${intent.data}",
                intent.data.toString().contains("xn--")
            )
        }

        showEditor()
        compose.onNodeWithText(note).assertExists()
    }

    @Test
    fun phoneSchemeOpensTheDialerInsteadOfABrowser() {
        val note = "Звонок tel:+79991234567 сегодня"
        createNote("Телефон", note)
        showPreview()

        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText(note)).fetchSemanticsNodes().isNotEmpty()
        }

        invokeCustomAction(note, "Открыть ссылку")
        compose.activityRule.scenario.onActivity { activity ->
            val intent = shadowOf(activity).nextStartedActivity
            assertNotNull(intent)
            assertEquals(Intent.ACTION_DIAL, intent.action)
            assertEquals("tel:+79991234567", intent.data.toString())
        }
    }
}
