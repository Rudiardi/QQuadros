package br.com.qquadros.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import br.com.qquadros.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.qquadros.data.prefs.AppPreferences
import br.com.qquadros.ui.common.QQuadrosTopBar
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(prefs: AppPreferences, onBack: () -> Unit) {
    val settings by prefs.settings.collectAsState(initial = br.com.qquadros.data.prefs.AppSettings())
    val scope = rememberCoroutineScope()
    Scaffold(topBar = { QQuadrosTopBar(title = stringResource(R.string.settings), onBack = onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.language), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("pt-BR" to "Português", "en" to "English", "es" to "Español").forEach { (code, label) ->
                    androidx.compose.material3.FilterChip(selected = settings.language == code,
                        onClick = {\n                            scope.launch {\n                                prefs.setLanguage(code)\n                                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))\n                            }\n                        }, label = { Text(label) })
                }
            }
            HorizontalDivider()
            SettingRow(stringResource(R.string.show_grid), settings.showGrid) { v -> scope.launch { prefs.setShowGrid(v) } }
            SettingRow(stringResource(R.string.snap_grid), settings.snapToGrid) { v -> scope.launch { prefs.setSnapGrid(v) } }
            SettingRow(stringResource(R.string.snap_rail), settings.snapToRail) { v -> scope.launch { prefs.setSnapRail(v) } }
            SettingRow(stringResource(R.string.auto_save), settings.autoSave) { v -> scope.launch { prefs.setAutoSave(v) } }
            SettingRow(stringResource(R.string.haptic), settings.hapticFeedback) { v -> scope.launch { prefs.setHaptic(v) } }
            HorizontalDivider()
            Text(stringResource(R.string.default_canvas), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LIGHT" to stringResource(R.string.light), "DARK" to stringResource(R.string.dark), "BLUEPRINT" to stringResource(R.string.blueprint)).forEach { (code, label) ->
                    androidx.compose.material3.FilterChip(selected = settings.canvasTheme == code,
                        onClick = { scope.launch { prefs.setTheme(code) } }, label = { Text(label) })
                }
            }
            HorizontalDivider()
            Text(stringResource(R.string.default_wire_color, settings.defaultWireColor), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.default_wire_section, settings.defaultWireSection), style = MaterialTheme.typography.bodyMedium)
            HorizontalDivider()
            Text("QQuadros v1.1.0 - opensource MIT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Projeto independente - nao contem codigo do Electrical Panel Designer", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable
private fun SettingRow(title: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}
