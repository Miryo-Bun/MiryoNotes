package org.miryolove.miryonotes

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.miryolove.miryonotes.data.AppPreferences
import org.miryolove.miryonotes.data.ThemeMode
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Boots the real Activity (theme, Compose content, Room database creation) and checks the
 * manifest integration, so runtime-only problems are caught without an emulator.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = MiryoApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivitySmokeTest {

    @Test
    fun appStartsAndAttachesContent() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()

        shadowOf(Looper.getMainLooper()).idle()

        assertNotNull(activity)
        assertNotNull(activity.window.decorView)
        assertTrue(activity.window.decorView.parent != null || activity.window.decorView.isAttachedToWindow)
    }

    @Test
    fun opensTxtAndMarkdownThroughIntentFilters() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val packageManager = context.packageManager

        fun resolves(mimeType: String): Boolean {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse("content://documents/document/42"), mimeType)
                addCategory(Intent.CATEGORY_DEFAULT)
            }
            return packageManager.queryIntentActivities(intent, 0)
                .any { it.activityInfo.packageName == context.packageName }
        }

        assertTrue("MiryoNotes must open text/plain (.txt)", resolves("text/plain"))
        assertTrue("MiryoNotes must open text/markdown (.md)", resolves("text/markdown"))
        assertTrue("MiryoNotes must open text/x-markdown (.md)", resolves("text/x-markdown"))
    }

    @Test
    fun themePreferenceIsPersisted() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = AppPreferences(context)

        preferences.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, preferences.themeMode.value)

        // A new instance (as after a restart) still reports the saved theme.
        val recreated = AppPreferences(context)
        val restored = runBlocking {
            withTimeout(5_000) { recreated.themeMode.first { it == ThemeMode.DARK } }
        }
        assertEquals(ThemeMode.DARK, restored)
    }
}
