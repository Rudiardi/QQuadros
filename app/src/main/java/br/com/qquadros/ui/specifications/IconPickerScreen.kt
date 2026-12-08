package br.com.qquadros.ui.specifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.qquadros.ui.common.QQuadrosTopBar

private val ICONS = listOf(
    "ic_breaker", "ic_rcd", "ic_spd", "ic_contactor", "ic_meter", "ic_indicator",
    "ic_rail", "ic_busbar", "ic_terminal", "ic_distribution", "ic_voltage_relay",
    "ic_phase_relay", "ic_timer", "ic_voltmeter", "ic_ammeter", "ic_switch",
    "ic_socket", "ic_wire", "ic_cable", "ic_conduit", "ic_ground", "ic_transformer",
    "ic_component", "ic_custom"
)

private val ICON_SYMBOLS = mapOf(
    "ic_breaker" to "|-|", "ic_rcd" to "|=|", "ic_spd" to "|>|", "ic_contactor" to "|o|",
    "ic_meter" to "|#|", "ic_indicator" to "(*)", "ic_rail" to "===", "ic_busbar" to "|||",
    "ic_terminal" to "[T]", "ic_distribution" to "[D]", "ic_voltage_relay" to "[V]",
    "ic_phase_relay" to "[F]", "ic_timer" to "[C]", "ic_voltmeter" to "(V)",
    "ic_ammeter" to "(A)", "ic_switch" to "o/", "ic_socket" to "(||)",
    "ic_wire" to "~~~", "ic_cable" to "===", "ic_conduit" to "[=]",
    "ic_ground" to "_/_", "ic_transformer" to "|=|", "ic_component" to "[]", "ic_custom" to "[+]"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPickerScreen(
    onBack: () -> Unit,
    onPick: (String) -> Unit
) {
    Scaffold(
        topBar = { QQuadrosTopBar(title = "Escolher icone", onBack = onBack) }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize().padding(padding).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ICONS) { icon ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onPick(icon) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(ICON_SYMBOLS[icon] ?: "[]", style = MaterialTheme.typography.headlineSmall)
                            Text(icon.removePrefix("ic_"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
