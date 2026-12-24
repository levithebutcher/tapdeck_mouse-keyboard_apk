package dev.levithebutcher.tapdeck

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import dev.levithebutcher.tapdeck.i18n.LanguagePreferences

/** AndroidX applies the app locale consistently to every Compose activity. */
open class TapDeckActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LanguagePreferences.migrateLegacyPreference(this)
    }
}
