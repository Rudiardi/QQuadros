package br.com.qquadros.ui.projects

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import br.com.qquadros.R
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
    onOpenScanner: () -> Unit = {},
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            QQuadrosTopBar(
                title = "QQuadros",
                subtitle = stringResource(R.string.home_subtitle),
                actions = {
                    IconButton(onClick = onOpenTemplates) {
                        Icon(Icons.Default.ViewQuilt, "Templates", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, "Configurações")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNew = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.new_project)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.workspace_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                stringResource(R.string.workspace_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = vm::setSearch,
                    placeholder = { Text(stringResource(R.string.search_project)) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))
            AssistChip(
                onClick = onOpenCustomDevices,
                label = { Text(stringResource(R.string.custom_devices)) },
                leadingIcon = { Icon(Icons.Default.Settings, null, modifier = Modifier.size(18.dp)) }
            )
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.recent_boards),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.weight(1f))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape
                ) {
                    Text(
                        projects.size.toString(),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (projects.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(76.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            stringResource(R.string.empty_next_board),
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.empty_description),
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 24.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(projects, key = { it.id }) { project ->
                        val count = try {
                            br.com.qquadros.domain.model.SceneCodec.decode(project.sceneJson).elements.size
                        } catch (_: Exception) {
                            0
                        }
                        Card(
                            onClick = { onOpenProject(project.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.ViewQuilt,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                project.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (project.pinned) {
                                                Icon(Icons.Default.PushPin, "Fixado", tint = MaterialTheme.colorScheme.secondary)
                                            }
                                        }
                                        Text(
                                            stringResource(R.string.updated_at, SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(project.updatedAt))),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 3.dp)
                                        )
                                    }
                                    Icon(
                                        Icons.Default.ArrowForward,
                                        contentDescription = stringResource(R.string.open_project),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = Color(0xFFDDF8EE),
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            stringResource(R.string.components_count, count),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            color = Color(0xFF087A56),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        stringResource(R.string.open_project),
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.End,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    TextButton(onClick = { vm.togglePin(project.id) }) {
                                        Text(if (project.pinned) "Desafixar" else "Fixar")
                                    }
                                    TextButton(onClick = { vm.duplicate(project.id) }) {
                                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                                        Text("Duplicar")
                                    }
                                    TextButton(onClick = { pendingRename = project.id to project.name }) {
                                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                                        Text("Renomear")
                                    }
                                    TextButton(onClick = {
                                        pendingTemplateProject = project.id
                                        templateName = project.name + " (template)"
                                    }) {
                                        Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                                        Text("Template")
                                    }
                                    TextButton(onClick = { pendingDelete = project.id }) {
                                        Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                                        Text("Excluir", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text(
                "Offline  •  Projetos salvos neste aparelho",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp, bottom = 8.dp)
            )
        }
    }

    if (showNew) {
        textDialog.value = TextInputDialogData(
            title = "Novo projeto",
            label = "Nome do projeto",
            onConfirm = { name ->
                vm.createProject(name) { project -> onOpenProject(project.id) }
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
            message = "Tem certeza? Esta ação não pode ser desfeita.",
            onConfirm = { vm.delete(id); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}
