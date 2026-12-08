package br.com.qquadros.ui.specifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.FlowRow
import br.com.qquadros.R
import br.com.qquadros.ui.common.QQuadrosTopBar

data class IconEntry(val name: String, val resId: Int, val label: String)

private val COMPONENT_ICONS = listOf(
    IconEntry("ic_breaker", R.drawable.ic_breaker, "Disjuntor"),
    IconEntry("ic_rcd", R.drawable.ic_rcd, "DR/RCBO"),
    IconEntry("ic_rcbo", R.drawable.ic_rcbo, "RCBO"),
    IconEntry("ic_afdd", R.drawable.ic_afdd, "AFDD"),
    IconEntry("ic_spd", R.drawable.ic_spd, "DPS"),
    IconEntry("ic_contactor", R.drawable.ic_contactor, "Contator"),
    IconEntry("ic_impulse_relay", R.drawable.ic_impulse_relay, "Relé impulso"),
    IconEntry("ic_voltage_relay", R.drawable.ic_voltage_relay, "Relé tensão"),
    IconEntry("ic_guardmotor", R.drawable.ic_guardmotor, "Guardmotor"),
    IconEntry("ic_phase_relay", R.drawable.ic_phase_relay, "Relé fase"),
    IconEntry("ic_meter", R.drawable.ic_meter, "Medidor"),
    IconEntry("ic_timer", R.drawable.ic_timer, "Temporizador"),
    IconEntry("ic_indicator", R.drawable.ic_indicator, "Indicador"),
    IconEntry("ic_indicator_blue", R.drawable.ic_indicator_blue, "Ind. azul"),
    IconEntry("ic_indicator_red", R.drawable.ic_indicator_red, "Ind. vermelho"),
    IconEntry("ic_indicator_green", R.drawable.ic_indicator_green, "Ind. verde"),
    IconEntry("ic_indicator_white", R.drawable.ic_indicator_white, "Ind. branco"),
    IconEntry("ic_indicator_yellow", R.drawable.ic_indicator_yellow, "Ind. amarelo"),
    IconEntry("ic_voltmeter", R.drawable.ic_voltmeter, "Voltímetro"),
    IconEntry("ic_ammeter", R.drawable.ic_ammeter, "Amperímetro"),
    IconEntry("ic_switch_disconnector", R.drawable.ic_switch_disconnector, "Seccionador"),
    IconEntry("ic_rail", R.drawable.ic_rail, "Trilho"),
    IconEntry("ic_busbar", R.drawable.ic_busbar, "Barramento"),
    IconEntry("ic_terminal", R.drawable.ic_terminal, "Terminal"),
    IconEntry("ic_distribution", R.drawable.ic_distribution, "Distribuição"),
    IconEntry("ic_component", R.drawable.ic_breaker, "Componente"),
    IconEntry("ic_custom", R.drawable.ic_obj_switch, "Custom")
)

private val OBJECT_ICONS = listOf(
    IconEntry("ic_obj_light", R.drawable.ic_obj_light, "Luminária"),
    IconEntry("ic_obj_socket", R.drawable.ic_obj_socket, "Tomada"),
    IconEntry("ic_obj_air_conditioner", R.drawable.ic_obj_air_conditioner, "Ar-cond."),
    IconEntry("ic_obj_bedroom", R.drawable.ic_obj_bedroom, "Quarto"),
    IconEntry("ic_obj_kitchen", R.drawable.ic_obj_kitchen, "Cozinha"),
    IconEntry("ic_obj_bathroom", R.drawable.ic_obj_bathroom, "Banheiro"),
    IconEntry("ic_obj_tv", R.drawable.ic_obj_tv, "TV"),
    IconEntry("ic_obj_refrigerator", R.drawable.ic_obj_refrigerator, "Geladeira"),
    IconEntry("ic_obj_washing_machine", R.drawable.ic_obj_washing_machine, "Máq. lava"),
    IconEntry("ic_obj_oven", R.drawable.ic_obj_oven, "Forno"),
    IconEntry("ic_obj_boiler", R.drawable.ic_obj_boiler, "Aquecedor"),
    IconEntry("ic_obj_motor", R.drawable.ic_obj_motor, "Motor"),
    IconEntry("ic_obj_computer", R.drawable.ic_obj_computer, "Computador"),
    IconEntry("ic_obj_camera", R.drawable.ic_obj_camera, "Câmera"),
    IconEntry("ic_obj_alarm", R.drawable.ic_obj_alarm, "Alarme"),
    IconEntry("ic_obj_house", R.drawable.ic_obj_house, "Casa"),
    IconEntry("ic_obj_garage", R.drawable.ic_obj_garage, "Garagem"),
    IconEntry("ic_obj_gate", R.drawable.ic_obj_gate, "Portão"),
    IconEntry("ic_obj_intercom", R.drawable.ic_obj_intercom, "Interfone"),
    IconEntry("ic_obj_router", R.drawable.ic_obj_router, "Roteador"),
    IconEntry("ic_obj_ventilation", R.drawable.ic_obj_ventilation, "Ventilação"),
    IconEntry("ic_obj_ground", R.drawable.ic_obj_ground, "Terra"),
    IconEntry("ic_obj_toilet", R.drawable.ic_obj_toilet, "Sanitário"),
    IconEntry("ic_obj_hall", R.drawable.ic_obj_hall, "Sala"),
    IconEntry("ic_obj_switch", R.drawable.ic_obj_switch, "Interruptor")
)

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun IconPickerScreen(
    onBack: () -> Unit,
    onPick: (String) -> Unit
) {
    var tab by remember { mutableStateOf(0) }
    val icons = if (tab == 0) COMPONENT_ICONS else OBJECT_ICONS
    Scaffold(
        topBar = { QQuadrosTopBar(title = "Escolher ícone", onBack = onBack) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            FlowRow(Modifier.fillMaxWidth().padding(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Componentes") }, modifier = Modifier.padding(end = 4.dp))
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Cargas / Objetos") }, modifier = Modifier.padding(end = 4.dp))
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxSize().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(icons) { entry ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        onClick = { onPick(entry.name) }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    painter = painterResource(entry.resId),
                                    contentDescription = entry.label,
                                    modifier = Modifier.size(32.dp).padding(4.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(entry.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
