package br.com.qquadros

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Undo
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import br.com.qquadros.domain.*
import br.com.qquadros.ui.BoardCanvasView
import kotlinx.coroutines.delay
import java.util.UUID

private data class LocalProject(val id:String=UUID.randomUUID().toString(),val name:String,val scene:String="[]",val updated:Long=System.currentTimeMillis())

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        val prefs=getSharedPreferences("qquadros",MODE_PRIVATE)
        setContent {
            MaterialTheme(colorScheme=lightColorScheme(primary=Color(0xFF1769AA),secondary=Color(0xFF00A389),surface=Color(0xFFF7F9FC))){
                var projects by remember { mutableStateOf(runCatching{
                    val a=org.json.JSONArray(prefs.getString("projects","[]"))
                    (0 until a.length()).map{val j=a.getJSONObject(it);LocalProject(j.getString("id"),j.getString("name"),j.optString("scene","[]"),j.optLong("updated"))}
                }.getOrDefault(emptyList())) }
                var active by remember { mutableStateOf(projects.firstOrNull()) }
                var screen by remember { mutableStateOf("Projetos") }
                var selectedCategory by remember { mutableStateOf(DeviceCategory.ALL) }
                var pending by remember { mutableStateOf<DeviceKind?>(null) }
                var canvas by remember { mutableStateOf<BoardCanvasView?>(null) }
                var saved by remember { mutableStateOf(true) }
                var showPalette by remember { mutableStateOf(false) }
                var showProperties by remember { mutableStateOf(false) }
                var selectedObject by remember { mutableStateOf<BoardObject?>(null) }
                var editLabel by remember { mutableStateOf("") }
                var editCurrent by remember { mutableStateOf("16") }
                var editPoles by remember { mutableStateOf("1") }
                var editCurve by remember { mutableStateOf(TripCurve.C) }
                var showNewProject by remember { mutableStateOf(false) }
                var projectName by remember { mutableStateOf("") }
                var wireMode by remember { mutableStateOf(false) }
                var wireColor by remember { mutableStateOf("#2875C7") }
                var wireSection by remember { mutableStateOf("2,5") }
                var search by remember { mutableStateOf("") }
                fun persist(){
                    val current=active?:return
                    val updated=current.copy(scene=encodeScene(canvas?.objects.orEmpty(),canvas?.wires.orEmpty()),updated=System.currentTimeMillis())
                    active=updated;projects=projects.map{if(it.id==updated.id)updated else it}
                    val arr=org.json.JSONArray();projects.forEach{arr.put(org.json.JSONObject().put("id",it.id).put("name",it.name).put("scene",it.scene).put("updated",it.updated))}
                    prefs.edit().putString("projects",arr.toString()).putString("scene",updated.scene).apply();saved=true
                }
                LaunchedEffect(saved,active?.id,canvas?.objects?.size,canvas?.wires?.size){
                    if(!saved){delay(650);persist()}
                }
                Scaffold(
                    topBar={TopAppBar(
                        title={Column{Text("QQuadros",style=MaterialTheme.typography.titleLarge);Text(if(screen=="Quadro") active?.name?: "Novo quadro" else "Projetos e ferramentas",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}},
                        navigationIcon={if(screen=="Quadro")IconButton(onClick={ { persist(); screen="Projetos" } }){Icon(Icons.Default.ArrowBack,"Voltar")}},
                        actions={if(screen=="Quadro"){Text(if(saved)"Salvo" else "Salvando…",style=MaterialTheme.typography.labelSmall);Spacer(Modifier.width(8.dp));TextButton(onClick={ { persist() } }){Text("Salvar")}}}
                    )}
                ){padding->
                    when(screen){
                        "Quadro"->Column(Modifier.fillMaxSize().padding(padding)){
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=8.dp, vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
                                AssistChip(onClick={showPalette=true},label={Text(if(pending==null)"Adicionar" else pending!!.title)},leadingIcon={Icon(Icons.Default.Add,null)})
                                Spacer(Modifier.width(6.dp))
                                FilterChip(selected=wireMode,onClick={wireMode=!wireMode;canvas?.wireMode=wireMode;pending=null},label={Text("Fiação")})
                                TextButton(onClick={canvas?.let{it.undo();saved=false}}){Icon(Icons.Default.Undo,null);Text("Desfazer")}
                                TextButton(onClick={canvas?.let{it.redo();saved=false}}){Icon(Icons.Default.Redo,null);Text("Refazer")}
                                TextButton(onClick={canvas?.duplicateSelected();saved=false}){Text("Duplicar")}
                                IconButton(onClick={canvas?.deleteSelected();saved=false}){Icon(Icons.Default.Delete,"Excluir")}
                            }
                            Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
                                Text(if(wireMode)"Toque em dois componentes para conectá-los." else "Arraste para mover • pinça para zoom • toque para selecionar",style=MaterialTheme.typography.labelSmall,modifier=Modifier.weight(1f))
                                TextButton(onClick={canvas?.fitView()}){Text("Ajustar")}
                                TextButton(onClick={canvas?.let{it.showGrid=!it.showGrid}}){Text("Grade")}
                            }
                            if(wireMode) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
                                Text("Cor",style=MaterialTheme.typography.labelSmall)
                                listOf("#2875C7","#8B5A2B","#20252B","#68717C","#1976D2","#D32F2F","#2E7D32","#E0A000").forEach{hex->
                                    FilterChip(selected=wireColor==hex,onClick={wireColor=hex},label={Text("●",color=Color(android.graphics.Color.parseColor(hex)))},modifier=Modifier.padding(horizontal=2.dp))
                                }
                                Text("Seção",style=MaterialTheme.typography.labelSmall)
                                listOf("0,75","1,0","1,5","2,5","4","6","10","16","25").forEach{section->
                                    FilterChip(selected=wireSection==section,onClick={wireSection=section},label={Text(section)},modifier=Modifier.padding(horizontal=2.dp))
                                }
                            }
                            AndroidView(factory={ctx->BoardCanvasView(ctx).also{v->
                                canvas=v;active?.scene?.let{v.objects.addAll(decodeObjects(it));v.wires.addAll(decodeWires(it))}
                                v.wireColor=wireColor;v.wireSection=wireSection;v.onSceneChanged={saved=false};v.onSelectionChanged={obj->selectedObject=obj;if(obj!=null){editLabel=obj.label;editCurrent=obj.ratedCurrent.toString();editPoles=obj.poles.toString();editCurve=obj.tripCurve;showProperties=true}}
                            }},modifier=Modifier.weight(1f).fillMaxWidth(),update={v->canvas=v;v.pendingKind=pending;v.wireMode=wireMode;v.wireColor=wireColor;v.wireSection=wireSection})
                            Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween){
                                Text("${canvas?.objects?.size?:0} componentes • ${canvas?.wires?.size?:0} fios",style=MaterialTheme.typography.labelMedium)
                                Button(onClick={persist()}){Text("Salvar projeto")}
                            }
                        }
                        "Materiais"->MaterialsScreen(canvas)
                        "Legenda"->LegendScreen(canvas)
                        "Projetos"->Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)){
                            Row(verticalAlignment=Alignment.CenterVertically){Text("Seus projetos",style=MaterialTheme.typography.headlineSmall,modifier=Modifier.weight(1f));Button(onClick={projectName="";showNewProject=true}){Icon(Icons.Default.Add,null);Text("Novo")}}
                            OutlinedTextField(value=search,onValueChange={search=it},label={Text("Buscar projeto")},modifier=Modifier.fillMaxWidth())
                            Spacer(Modifier.height(12.dp))
                            if(projects.isEmpty())Text("Nenhum projeto salvo ainda. Crie seu primeiro quadro.",color=MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)){
                                items(projects.filter{it.name.contains(search,true)}){p->
                                    Card(onClick={active=p;screen="Quadro";saved=true},modifier=Modifier.fillMaxWidth()){
                                        Column(Modifier.padding(16.dp)){
                                            Text(p.name,style=MaterialTheme.typography.titleMedium)
                                            Text("${decodeObjects(p.scene).size} componentes • atualizado em ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm",java.util.Locale("pt","BR")).format(java.util.Date(p.updated))}",style=MaterialTheme.typography.bodySmall)
                                            Row(horizontalArrangement=Arrangement.End,modifier=Modifier.fillMaxWidth()){
                                                TextButton(onClick={active=p.copy(id=UUID.randomUUID().toString(),name=p.name+" (cópia)");projects=projects+active!!;screen="Quadro"}){Text("Duplicar")}
                                                TextButton(onClick={active=p;projectName=p.name;showNewProject=true}){Text("Renomear")}
                                                TextButton(onClick={projects=projects.filterNot{it.id==p.id};val a=org.json.JSONArray();projects.forEach{q->a.put(org.json.JSONObject().put("id",q.id).put("name",q.name).put("scene",q.scene).put("updated",q.updated))};prefs.edit().putString("projects",a.toString()).apply()}){Text("Excluir",color=MaterialTheme.colorScheme.error)}
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Offline • projetos salvos neste aparelho • sem anúncios",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        else->Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)){
                            Text("Ferramentas",style=MaterialTheme.typography.headlineSmall)
                            listOf("Projetos","Quadro","Materiais","Legenda").forEach{label->Button(onClick={if(label=="Quadro"&&active==null){projectName="Meu quadro";showNewProject=true}else screen=label},modifier=Modifier.fillMaxWidth().padding(vertical=4.dp)){Text(label)}}
                        }
                    }
                    if(showProperties && selectedObject!=null) AlertDialog(
                        onDismissRequest={showProperties=false},
                        title={Text("Propriedades do componente")},
                        text={
                            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                                Text(selectedObject!!.kind.title,style=MaterialTheme.typography.labelLarge)
                                OutlinedTextField(value=editLabel,onValueChange={editLabel=it},label={Text("Identificação / circuito")},singleLine=true)
                                OutlinedTextField(value=editCurrent,onValueChange={editCurrent=it.filter(Char::isDigit).take(3)},label={Text("Corrente nominal (A)")},singleLine=true)
                                OutlinedTextField(value=editPoles,onValueChange={editPoles=it.filter(Char::isDigit).take(1)},label={Text("Polos")},singleLine=true)
                                Text("Curva de disparo")
                                Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                                    listOf(TripCurve.NONE,TripCurve.A,TripCurve.B,TripCurve.C,TripCurve.D,TripCurve.K,TripCurve.Z).forEach{curve->
                                        FilterChip(selected=editCurve==curve,onClick={editCurve=curve},label={Text(if(curve==TripCurve.NONE)"—" else curve.name)})
                                    }
                                }
                                Text("1 módulo = 17,5 mm • largura: ${selectedObject!!.kind.modules} módulo(s)",style=MaterialTheme.typography.bodySmall)
                            }
                        },
                        confirmButton={TextButton(onClick={
                            selectedObject?.let{o->o.label=editLabel;o.ratedCurrent=editCurrent.toIntOrNull()?:16;o.poles=(editPoles.toIntOrNull()?:o.kind.poles).coerceIn(1,4);o.tripCurve=editCurve}
                            canvas?.invalidate();saved=false;showProperties=false
                        }){Text("Aplicar")}},
                        dismissButton={TextButton(onClick={showProperties=false}){Text("Cancelar")}}
                    )
                    if(showPalette)ModalBottomSheet(onDismissRequest={showPalette=false}){
                        Text("Catálogo de componentes",style=MaterialTheme.typography.titleLarge,modifier=Modifier.padding(16.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal=12.dp)){DeviceCategory.entries.forEach{cat->FilterChip(selected=selectedCategory==cat,onClick={selectedCategory=cat},label={Text(cat.title)},modifier=Modifier.padding(end=5.dp))}}
                        LazyColumn(Modifier.heightIn(max=480.dp)){
                            items(DeviceKind.entries.filter{selectedCategory==DeviceCategory.ALL||it.category==selectedCategory}){kind->
                                ListItem(headlineContent={Text(kind.title)},supportingContent={Text("${kind.modules} módulo(s) • ${kind.poles} polo(s)")},leadingContent={Text("▣")},trailingContent={Button(onClick={pending=kind;wireMode=false;canvas?.pendingKind=kind;showPalette=false}){Text("Inserir")}})
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                    }
                    if (showNewProject) {
                        AlertDialog(
                            onDismissRequest = { showNewProject = false },
                            title = { Text(if (active == null) "Novo projeto" else "Nome do projeto") },
                            text = {
                                OutlinedTextField(
                                    value = projectName,
                                    onValueChange = { projectName = it },
                                    label = { Text("Nome") },
                                    singleLine = true
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    if (projectName.isNotBlank()) {
                                        val existing = active?.let { current -> projects.any { it.id == current.id } } == true
                                        if (existing) {
                                            val renamed = active!!.copy(name = projectName)
                                            active = renamed
                                            projects = projects.map { if (it.id == renamed.id) renamed else it }
                                        } else {
                                            val created = LocalProject(name = projectName)
                                            active = created
                                            projects = projects + created
                                        }
                                        val json = org.json.JSONArray()
                                        projects.forEach { project ->
                                            json.put(org.json.JSONObject()
                                                .put("id", project.id)
                                                .put("name", project.name)
                                                .put("scene", project.scene)
                                                .put("updated", project.updated))
                                        }
                                        prefs.edit().putString("projects", json.toString()).apply()
                                        screen = "Quadro"
                                        saved = true
                                    }
                                    showNewProject = false
                                }) { Text("Confirmar") }
                            },
                            dismissButton = {
                                TextButton(onClick = { showNewProject = false }) { Text("Cancelar") }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable private fun MaterialsScreen(canvas:BoardCanvasView?){
    val objects=canvas?.objects?.toList().orEmpty()
    Text("Especificação preliminar de materiais",style=MaterialTheme.typography.titleLarge,modifier=Modifier.padding(16.dp))
    if(objects.isEmpty())Text("Adicione componentes no editor para gerar sugestões.",modifier=Modifier.padding(16.dp))
    LazyColumn{items(objects.groupBy{it.kind}.toList()){(kind,list)->ListItem(headlineContent={Text(kind.title)},supportingContent={Text("Quantidade: ${list.size} • ${list.sumOf{it.kind.modules}} módulos")})}}
}
@Composable private fun LegendScreen(canvas:BoardCanvasView?){
    Text("Legenda do quadro",style=MaterialTheme.typography.titleLarge,modifier=Modifier.padding(16.dp))
    val items=canvas?.objects?.filter{it.kind.category==DeviceCategory.BREAKERS||it.kind.category==DeviceCategory.RESIDUAL}.orEmpty()
    if(items.isEmpty())Text("Nenhum dispositivo de proteção no quadro.",modifier=Modifier.padding(16.dp))
    LazyColumn{items(items){o->ListItem(headlineContent={Text(o.label.ifBlank{o.kind.title})},supportingContent={Text("${o.ratedCurrent} A • ${o.poles}P • curva ${o.tripCurve.name}")})}}
}
