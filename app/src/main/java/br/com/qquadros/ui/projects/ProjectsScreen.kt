package br.com.qquadros.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.qquadros.ui.common.ConfirmDialog
import br.com.qquadros.ui.common.QQuadrosTopBar
import br.com.qquadros.ui.common.TextInputDialog
import br.com.qquadros.ui.common.TextInputDialogData
import br.com.qquadros.ui.common.rememberTextInputDialogState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProjectsScreen(
    vm: ProjectsViewModel,
    onOpenProject: (String) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCustomDevices: () -> Unit,
    onOpenScanner: () -> Unit = {}, // mantido por compatibilidade, mas não exposto na UI
    pendingTemplateId: String = "",
    onTemplateConsumed: () -> Unit = {}
) {
    val projects by vm.projects.collectAsState()
    val search by vm.search.collectAsState()
    var showNew by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    var pendingRename by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingTemplateProject by remember { mutableStateOf<String?>(null) }
    val textDialog = rememberTextInputDialogState()
    var templateName by remember { mutableStateOf("") }

    if (pendingTemplateId.isNotBlank() && pendingTemplateProject == null) {
        textDialog.value = TextInputDialogData(
            title = "Criar projeto do template",
            label = "Nome do projeto",
            onConfirm = { name ->
                vm.createFromTemplate(name, pendingTemplateId) { project ->
                    onOpenProject(project.id)
                }
                onTemplateConsumed()
            }
        )
    }

    Scaffold(
        topBar = {
            QQuadrosTopBar(
                title = "QQuadros",
                subtitle = "Projetos e ferramentas",
                actions = {
                    IconButton(onClick = onOpenTemplates) {
                        Icon(Icons.Default.ViewQuilt, "Templates")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, "Configuracoes")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showNew = true }) {
                Icon(Icons.Default.Add, "Novo projeto")
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = vm::setSearch,
                label = { Text("Buscar projeto") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            AssistChip(
                onClick = onOpenCustomDevices,
                label = { Text("Dispositivos personalizados") }
            )
            Spacer(Modifier.height(8.dp))

            if (projects.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "Seu próximo quadro começa aqui",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Ainda não há projetos salvos. Toque no botão + para criar seu primeiro quadro elétrico.",
                            style = MaterialTheme.typography.bodyLarge,
                            lineHeight = 25.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(projects, key = { it.id }) { project ->
                        Card(
                            onClick = { onOpenProject(project.id) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        project.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (project.pinned) {
                                        Icon(
                                            Icons.Default.PushPin,
                                            "Fixado",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                val count = try {
                                    br.com.qquadros.domain.model.SceneCodec
                                        .decode(project.sceneJson).elements.size
                                } catch (_: Exception) {
                                    0
                                }
                                Text(
                                    "$count componentes - ${
                                        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))
                                            .format(Date(project.updatedAt))
                                    }",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.End,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    TextButton(onClick = { vm.togglePin(project.id) }) {
                                        Text(if (project.pinned) "Desafixar" else "Fixar")
                                    }
                                    TextButton(onClick = { vm.duplicate(project.id) }) {
                                        Icon(Icons.Default.ContentCopy, null)
                                        Text("Duplicar")
                                    }
                                    TextButton(onClick = {
                                        pendingRename = project.id to project.name
                                    }) {
                                        Icon(Icons.Default.Edit, null)
                                        Text("Renomear")
                                    }
                                    TextButton(onClick = {
                                        pendingTemplateProject = project.id
                                        templateName = project.name + " (template)"
                                    }) {
                                        Icon(Icons.Default.Save, null)
                                        Text("Template")
                                    }
                                    TextButton(onClick = { pendingDelete = project.id }) {
                                        Icon(Icons.Default.Delete, null)
                                        Text("Excluir", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Offline - projetos salvos neste aparelho - sem anuncios",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showNew) {
        textDialog.value = TextInputDialogData(
            title = "Novo projeto",
            label = "Nome do projeto",
            onConfirm = { name ->
                vm.createProject(name) { project ->
                    onOpenProject(project.id)
                }
            }
        )
        showNew = false
    }

    pendingTemplateProject?.let { pid ->
        textDialog.value = TextInputDialogData(
            title = "Salvar como template",
            initial = templateName,
            label = "Nome do template",
            onConfirm = { name -> vm.saveAsTemplate(pid, name, "Personalizado") }
        )
        pendingTemplateProject = null
    }

    pendingRename?.let { (id, name) ->
        textDialog.value = TextInputDialogData(
            title = "Renomear projeto",
            initial = name,
            label = "Nome",
            onConfirm = { newName -> vm.rename(id, newName) }
        )
        pendingRename = null
    }

    textDialog.value?.let { data ->
        TextInputDialog(data = data, onDismiss = { textDialog.value = null })
    }

    pendingDelete?.let { id ->
        ConfirmDialog(
            title = "Excluir projeto",
            message = "Tem certeza? Esta acao nao pode ser desfeita.",
            onConfirm = { vm.delete(id) },
            onDismiss = { pendingDelete = null }
        )
        pendingDelete = null
    }
}
