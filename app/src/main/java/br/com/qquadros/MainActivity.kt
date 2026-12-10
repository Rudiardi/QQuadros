package br.com.qquadros

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
            // O tema escolhido nas Configurações controla o MaterialTheme global,
            // não apenas o canvas do editor.
            val darkTheme = settings.canvasTheme == "DARK" ||
                settings.canvasTheme == "BLUEPRINT"
            QQuadrosTheme(darkTheme = darkTheme) {
                QQuadrosNavGraph()
            }
        }
    }
}
