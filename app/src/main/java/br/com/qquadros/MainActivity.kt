package br.com.qquadros

import android.content.res.Configuration
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import br.com.qquadros.data.prefs.AppSettings
import br.com.qquadros.ui.nav.QQuadrosNavGraph
import br.com.qquadros.ui.theme.QQuadrosTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = QQuadrosApp.instance
        setContent {
            val settings by app.preferences.settings.collectAsState(initial = AppSettings())
            val systemConfiguration = LocalConfiguration.current
            val localizedConfiguration = remember(systemConfiguration, settings.language) {
                Configuration(systemConfiguration).apply {
                    setLocales(LocaleList.forLanguageTags(settings.language))
                }
            }
            val darkTheme = settings.canvasTheme == "DARK" || settings.canvasTheme == "BLUEPRINT"
            CompositionLocalProvider(LocalConfiguration provides localizedConfiguration) {
                QQuadrosTheme(darkTheme = darkTheme) {
                    QQuadrosNavGraph()
                }
            }
        }
    }
}
