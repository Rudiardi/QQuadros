package br.com.qquadros

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import br.com.qquadros.domain.DeviceKind
import br.com.qquadros.domain.decodeScene
import br.com.qquadros.domain.encodeScene
import br.com.qquadros.ui.BoardCanvasView

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("qquadros", MODE_PRIVATE)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF1769AA))) {
                var saved by remember { mutableStateOf(true) }
                var selected by remember { mutableStateOf<DeviceKind?>(null) }
                var board by remember { mutableStateOf<BoardCanvasView?>(null) }
                Scaffold(topBar = {
                    TopAppBar(title = { Text("QQuadros") }, actions = {
                        Text(if (saved) "Salvo" else "Editando", modifier = Modifier.padding(end = 16.dp))
                    })
                }) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding)) {
                        Text("EDITOR DE QUADRO", style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                            DeviceKind.entries.forEach { kind ->
                                FilterChip(selected = selected == kind, onClick = {
                                    selected = if (selected == kind) null else kind
                                    board?.pendingKind = selected
                                }, label = { Text(kind.title) }, modifier = Modifier.padding(end = 6.dp))
                            }
                        }
                        Text(
                            if (selected == null) "Selecione um componente e toque no quadro para inserir."
                            else "Toque no quadro para posicionar: ${selected!!.title}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                        AndroidView(
                            factory = { context ->
                                BoardCanvasView(context).also { view ->
                                    board = view
                                    view.objects.addAll(decodeScene(prefs.getString("scene", "[]") ?: "[]"))
                                    view.pendingKind = selected
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            update = { view ->
                                board = view
                                view.pendingKind = selected
                            }
                        )
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            OutlinedButton(onClick = {
                                board?.objects?.clear()
                                board?.invalidate()
                                saved = false
                            }) { Text("Limpar quadro") }
                            Button(onClick = {
                                prefs.edit().putString("scene", encodeScene(board?.objects.orEmpty())).apply()
                                saved = true
                            }) { Text("Salvar projeto") }
                        }
                    }
                }
            }
        }
    }
}
