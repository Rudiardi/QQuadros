package br.com.qquadros.ui.specifications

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bathtub
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Fence
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.Microwave
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.ToggleOn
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.FlowRow
import br.com.qquadros.ui.common.QQuadrosTopBar

data class IconEntry(val name: String, val icon: ImageVector, val label: String)

private val COMPONENT_ICONS = listOf(
    IconEntry("ic_breaker", Icons.Rounded.Bolt, "Disjuntor"),
    IconEntry("ic_rcd", Icons.Rounded.Shield, "DR/RCBO"),
    IconEntry("ic_spd", Icons.Rounded.Bolt, "DPS"),
    IconEntry("ic_contactor", Icons.Rounded.SwapHoriz, "Contator"),
    IconEntry("ic_meter", Icons.Rounded.Speed, "Medidor"),
    IconEntry("ic_indicator", Icons.Rounded.Lightbulb, "Indicador"),
    IconEntry("ic_rail", Icons.Rounded.ViewAgenda, "Trilho"),
    IconEntry("ic_busbar", Icons.Rounded.ViewColumn, "Barramento"),
    IconEntry("ic_terminal", Icons.Rounded.Power, "Terminal"),
    IconEntry("ic_distribution", Icons.Rounded.Hub, "Distribuicao"),
    IconEntry("ic_voltage_relay", Icons.Rounded.Tune, "Relé tensão"),
    IconEntry("ic_phase_relay", Icons.Rounded.Tune, "Relé fase"),
    IconEntry("ic_timer", Icons.Rounded.Schedule, "Temporizador"),
    IconEntry("ic_voltmeter", Icons.Rounded.Speed, "Voltímetro"),
    IconEntry("ic_ammeter", Icons.Rounded.Speed, "Amperímetro"),
    IconEntry("ic_switch", Icons.Rounded.ToggleOn, "Interruptor"),
    IconEntry("ic_wire", Icons.Rounded.Cable, "Fio"),
    IconEntry("ic_cable", Icons.Rounded.Cable, "Cabo"),
    IconEntry("ic_ground", Icons.Rounded.GppGood, "Aterramento"),
    IconEntry("ic_transformer", Icons.Rounded.Transform, "Trafo"),
    IconEntry("ic_component", Icons.Rounded.Widgets, "Componente"),
    IconEntry("ic_custom", Icons.Rounded.AddCircle, "Custom")
)

private val OBJECT_ICONS = listOf(
    IconEntry("ic_obj_light", Icons.Rounded.Lightbulb, "Luminária"),
    IconEntry("ic_obj_socket", Icons.Rounded.Power, "Tomada"),
    IconEntry("ic_obj_air_conditioner", Icons.Rounded.AcUnit, "Ar-cond."),
    IconEntry("ic_obj_bedroom", Icons.Rounded.Bed, "Quarto"),
    IconEntry("ic_obj_kitchen", Icons.Rounded.Kitchen, "Cozinha"),
    IconEntry("ic_obj_bathroom", Icons.Rounded.Bathtub, "Banheiro"),
    IconEntry("ic_obj_tv", Icons.Rounded.Tv, "TV"),
    IconEntry("ic_obj_refrigerator", Icons.Rounded.Kitchen, "Geladeira"),
    IconEntry("ic_obj_washing_machine", Icons.Rounded.LocalLaundryService, "Máquina lava"),
    IconEntry("ic_obj_oven", Icons.Rounded.Microwave, "Forno"),
    IconEntry("ic_obj_boiler", Icons.Rounded.WaterDrop, "Aquecedor"),
    IconEntry("ic_obj_motor", Icons.Rounded.PrecisionManufacturing, "Motor"),
    IconEntry("ic_obj_computer", Icons.Rounded.Computer, "Computador"),
    IconEntry("ic_obj_camera", Icons.Rounded.Videocam, "Câmera"),
    IconEntry("ic_obj_alarm", Icons.Rounded.NotificationsActive, "Alarme"),
    IconEntry("ic_obj_house", Icons.Rounded.Home, "Casa"),
    IconEntry("ic_obj_garage", Icons.Rounded.Garage, "Garagem"),
    IconEntry("ic_obj_gate", Icons.Rounded.Fence, "Portão"),
    IconEntry("ic_obj_intercom", Icons.Rounded.Call, "Interfone"),
    IconEntry("ic_obj_router", Icons.Rounded.Router, "Roteador"),
    IconEntry("ic_obj_ventilation", Icons.Rounded.Air, "Ventilação"),
    IconEntry("ic_obj_ground", Icons.Rounded.GppGood, "Terra"),
    IconEntry("ic_obj_toilet", Icons.Rounded.Wc, "Sanitário"),
    IconEntry("ic_obj_hall", Icons.Rounded.MeetingRoom, "Sala")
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
                                Icon(entry.icon, contentDescription = entry.label, modifier = Modifier.padding(4.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(entry.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
