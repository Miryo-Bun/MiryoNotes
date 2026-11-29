package org.miryolove.miryonotes

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.miryolove.miryonotes.data.AppPreferences
import org.miryolove.miryonotes.data.ThemeMode
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Upgrading from 1.0.0 must not lose the theme choice: the old SharedPreferences value is
 * migrated into DataStore the first time the 1.1.0 build runs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppPreferencesTest {

    @Test
    fun themeFromVersion100IsAvailableAfterUpgrade() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("miryonotes_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("theme_mode", "dark")
            .commit()

        val preferences = AppPreferences(context)

        assertEquals(ThemeMode.DARK, preferences.themeMode.value)
    }
}
