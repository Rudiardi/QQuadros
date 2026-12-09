package br.com.qquadros.ui.designer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.qquadros.domain.model.BoardElement

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    size: Int = 38
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(size.dp)
            .background(MaterialTheme.colorScheme.surface, CircleShape),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = if (enabled) tint else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Icon(icon, contentDescription, modifier = Modifier.size((size * 0.5).dp))
    }
}

@Composable
fun AutoSaveDot(saved: Boolean, modifier: Modifier = Modifier) {
    val color = if (saved) Color(0xFF4CAF50) else Color(0xFFFF9800)
    Box(modifier = modifier.size(10.dp).background(color, CircleShape))
}

@Composable
fun SelectionPanel(
    element: BoardElement,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onRotate: () -> Unit,
    onLock: () -> Unit,
    onDelete: () -> Unit,
    onDeselect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            element.label.ifBlank { element.kind?.title ?: element.category.title }.take(18),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.width(90.dp).padding(start = 4.dp),
            maxLines = 1
        )
        Spacer(Modifier.width(4.dp))
        CircleIconButton(Icons.Default.Edit, "Editar", onEdit, size = 34)
        CircleIconButton(Icons.Default.ContentCopy, "Duplicar", onDuplicate, size = 34)
        CircleIconButton(Icons.Default.RotateRight, "Girar", onRotate, size = 34)
        CircleIconButton(if (element.locked) Icons.Default.Lock else Icons.Default.LockOpen, "Bloquear", onLock, size = 34)
        CircleIconButton(Icons.Default.Delete, "Excluir", onDelete, size = 34, tint = MaterialTheme.colorScheme.error)
        CircleIconButton(Icons.Default.Close, "Fechar", onDeselect, size = 34)
    }
}

@Composable
fun MultiSelectPanel(
    count: Int,
    onLockAll: () -> Unit,
    onDelete: () -> Unit,
    onDeselect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("$count sel.", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 4.dp))
        Spacer(Modifier.width(4.dp))
        CircleIconButton(Icons.Default.LockClock, "Bloquear tudo", onLockAll, size = 34)
        CircleIconButton(Icons.Default.Delete, "Excluir", onDelete, size = 34, tint = MaterialTheme.colorScheme.error)
        CircleIconButton(Icons.Default.Close, "Fechar", onDeselect, size = 34)
    }
}

@Composable
fun WireControlsBar(
    color: String,
    onColor: (String) -> Unit,
    section: String,
    onSection: (String) -> Unit,
    selected: Boolean = false,
    pathEditMode: Boolean = false,
    onEditPath: () -> Unit = {},
    onDelete: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (selected) "Editar fio" else "Fiação", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(8.dp))
            if (selected) {
                CircleIconButton(Icons.Default.Edit, if (pathEditMode) "Concluir trajeto" else "Editar trajeto", onEditPath, size = 30, tint = if (pathEditMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                CircleIconButton(Icons.Default.Delete, "Excluir fio", onDelete, size = 30, tint = MaterialTheme.colorScheme.error)
            }
            CircleIconButton(Icons.Default.Close, "Fechar", onClose, size = 30)
        }
        Spacer(Modifier.height(6.dp))
        Text("Cor", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("#2875C7", "#8B5A2B", "#20252B", "#68717C", "#1976D2", "#D32F2F", "#2E7D32", "#E0A000", "#000000").forEach { hex ->
                val selected = color == hex
                Box(
                    Modifier.size(if (selected) 26.dp else 22.dp).background(
                        Color(android.graphics.Color.parseColor(hex)),
                        if (color == hex) CircleShape else androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                    ).clickable { onColor(hex) }
                ) { if (color == hex) Box(Modifier.size(8.dp).background(Color.White, CircleShape)) }
                Spacer(Modifier.width(2.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Seção (mm²)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("0,75", "1,0", "1,5", "2,5", "4", "6", "10", "16", "25").forEach { s ->
                val selected = section == s
                Box(
                    Modifier.background(
                        if (section == s) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        androidx.compose.foundation.shape.RoundedCornerShape(6.dp)
                    ).clickable { onSection(s) }.padding(horizontal = 8.dp, vertical = 4.dp)
                ) { Text(s, color = if (section == s) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 11.sp) }
            }
        }
    }
}
