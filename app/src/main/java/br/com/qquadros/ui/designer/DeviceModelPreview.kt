package br.com.qquadros.ui.designer

import android.content.Context
import android.graphics.Color
import android.util.Log
import android.view.Choreographer
import android.view.TextureView
import android.view.View
import androidx.compose.ui.graphics.Color as ComposeColor
import com.google.android.filament.Camera
import com.google.android.filament.Renderer
import com.google.android.filament.View as FilamentView
import com.google.android.filament.EntityManager
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import br.com.qquadros.domain.geometry.BoardGeometry
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.cos
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.ElementType
import com.google.android.filament.Skybox
import com.google.android.filament.utils.ModelViewer
import com.google.android.filament.utils.Utils
import java.nio.ByteBuffer

/** Resolve o GLB correto para o tipo e a quantidade de polos do componente. */
object DeviceModelAssets {
    fun assetPath(element: BoardElement): String? {
        if (element.type != ElementType.DEVICE) return null
        val kind = element.kind ?: return null
        val onePlusNeutral = kind.name.endsWith("1PN")
        return when (kind.category) {
            DeviceCategory.BREAKERS -> {
                if (!kind.name.startsWith("BREAKER_")) return null
                val poles = if (onePlusNeutral) 2 else element.poles.coerceIn(1, 4)
                "models/disjuntor_ralv_${poles}p.glb"
            }
            DeviceCategory.SURGE -> {
                val poles = if (onePlusNeutral) 2 else element.poles.coerceIn(1, 4)
                "models/dps_ralv_${poles}p.glb"
            }
            DeviceCategory.RESIDUAL -> {
                val poles = if (onePlusNeutral) 2 else element.poles.coerceIn(2, 4)
                "models/dr_ralv_${poles}p.glb"
            }
            else -> null
        }
    }
}

/** Inicializa as bibliotecas nativas Filament uma única vez por processo. */
private object FilamentRuntime {
    @Volatile private var initialized = false

    @Synchronized
    fun ensureInitialized() {
        if (!initialized) {
            Utils.init()
            initialized = true
        }
    }
}

/**
 * Visualizador isolado de um GLB. A leitura do arquivo ocorre em thread secundária;
 * Filament e o ciclo de renderização permanecem na thread da interface.
 */
private class GlbModelPreviewView(
    context: Context,
    private val assetPath: String
) : FrameLayout(context) {
    private val textureView = TextureView(context)
    private var modelViewer: ModelViewer? = null
    private var loadThread: Thread? = null

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            val viewer = modelViewer ?: return
            viewer.render(frameTimeNanos)
            if (isAttachedToWindow) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    init {
        setBackgroundColor(Color.rgb(241, 244, 248))
        addView(textureView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        createViewer()
    }

    private fun createViewer() {
        if (modelViewer != null) return
        try {
            FilamentRuntime.ensureInitialized()
            val viewer = ModelViewer(textureView)
            modelViewer = viewer
            textureView.setOnTouchListener(viewer)
            viewer.scene.skybox = Skybox.Builder()
                .color(0.94f, 0.96f, 0.98f, 1.0f)
                .build(viewer.engine)

            loadThread = Thread({
                try {
                    val bytes = context.assets.open(assetPath).use { it.readBytes() }
                    post {
                        if (modelViewer === viewer && isAttachedToWindow) {
                            try {
                                viewer.loadModelGlb(ByteBuffer.wrap(bytes))
                                viewer.transformToUnitCube()
                            } catch (error: Exception) {
                                Log.e("QQuadros3D", "Falha ao carregar $assetPath", error)
                            }
                        }
                    }
                } catch (error: Exception) {
                    Log.e("QQuadros3D", "Não foi possível ler $assetPath", error)
                }
            }, "QQuadros-GLB-load").apply { start() }

            Choreographer.getInstance().postFrameCallback(frameCallback)
        } catch (error: Exception) {
            Log.e("QQuadros3D", "Falha ao iniciar o visualizador 3D", error)
        }
    }

    override fun onDetachedFromWindow() {
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        loadThread?.interrupt()
        loadThread = null
        // ModelViewer não expõe destroy(). A própria implementação do Filament
        // registra um listener no TextureView e libera engine, renderer, asset e
        // demais recursos nativos quando a TextureView é destacada da janela.
        modelViewer = null
        super.onDetachedFromWindow()
    }
}

/** Janela de inspeção do GLB com rotação e zoom por gestos. */
@Composable
fun DeviceModelPreviewDialog(
    assetPath: String,
    title: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                AndroidView(
                    factory = { context -> GlbModelPreviewView(context, assetPath) },
                    modifier = Modifier.fillMaxWidth().height(340.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Arraste para girar • use dois dedos para aproximar ou afastar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Fechar") }
                }
            }
        }
    }
}


/**
 * Inspeção 3D dos componentes que realmente estão no quadro.
 * Cada cartão carrega o GLB enviado no diretório assets/models, sem desenhar
 * uma representação substituta em Canvas.
 */
@Composable
fun BoardGlbInspectionScreen(scene: BoardScene) {
    val models = remember(scene) {
        scene.elements.mapNotNull { element ->
            DeviceModelAssets.assetPath(element)?.let { path -> element to path }
        }
    }
    val otherCount = scene.elements.size - models.size

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(
            "Modelos 3D originais",
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            "Visualização dos arquivos GLB enviados e incluídos no aplicativo. Arraste cada modelo para girar e use dois dedos para aplicar zoom.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        if (models.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("Nenhum componente com modelo GLB neste quadro.")
                    Text(
                        "Os modelos disponíveis são disjuntores 1P a 4P, DPS 1P a 4P e DR 2P a 4P.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(models, key = { (element, _) -> element.id }) { (element, path) ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(8.dp)) {
                            Text(
                                element.label.ifBlank { element.kind?.title ?: "Componente" },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                            Text(
                                "${element.poles} polo(s) • ${element.modules} módulo(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            AndroidView(
                                factory = { context -> GlbModelPreviewView(context, path) },
                                modifier = Modifier.fillMaxWidth().height(190.dp)
                            )
                        }
                    }
                }
            }
        }
        if (otherCount > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                "$otherCount elemento(s) do quadro ainda não possuem arquivo GLB próprio; eles não serão substituídos por modelos falsos nesta visualização.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


/** Estado de câmera compartilhado com a projeção do quadro em Canvas. */
data class BoardGlbCameraState(
    val width: Int,
    val height: Int,
    val yaw: Float,
    val pitch: Float,
    val zoom: Float,
    val panX: Float,
    val panY: Float,
    val base: Float
)

/**
 * Renderiza todos os GLBs dos aparelhos em uma única cena Filament.
 * Cada instância recebe a posição e o envelope dimensional do elemento 2D;
 * não são criadas prévias/cartões individuais.
 */
class BoardGlbSceneRenderer(
    context: Context,
    private val cameraState: () -> BoardGlbCameraState
) : TextureView(context) {
    private data class PendingModel(val element: BoardElement, val path: String)
    private val loadedAssets = mutableListOf<FilamentAsset>()
    private var modelViewer: ModelViewer? = null
    private var assetLoader: AssetLoader? = null
    private var resourceLoader: ResourceLoader? = null
    private var materialProvider: UbershaderProvider? = null
    private var loadThread: Thread? = null
    private var currentScene: BoardScene = BoardScene()
    private var generation = 0
    private val readyEntities = IntArray(128)

    var scene: BoardScene
        get() = currentScene
        set(value) {
            if (currentScene == value) return
            currentScene = value.toMutable()
            generation++
            if (isAttachedToWindow) loadSceneModels(generation)
        }

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            val viewer = modelViewer ?: return
            try {
                resourceLoader?.asyncUpdateLoad()
                loadedAssets.forEach { asset ->
                    var count = asset.popRenderables(readyEntities)
                    while (count > 0) {
                        viewer.scene.addEntities(readyEntities.copyOf(count))
                        count = asset.popRenderables(readyEntities)
                    }
                    if (asset.lightEntities.isNotEmpty()) viewer.scene.addEntities(asset.lightEntities)
                }
                updateCamera(viewer)
                viewer.render(frameTimeNanos)
            } catch (error: Exception) {
                Log.e("QQuadros3D", "Falha ao renderizar a montagem GLB", error)
            }
            if (isAttachedToWindow && modelViewer != null) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    init {
        isOpaque = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        try {
            FilamentRuntime.ensureInitialized()
            val viewer = ModelViewer(this, manipulator = null)
            modelViewer = viewer
            viewer.scene.skybox = null
            viewer.view.blendMode = FilamentView.BlendMode.TRANSLUCENT
            viewer.renderer.clearOptions = Renderer.ClearOptions().apply {
                clear = true
                clearColor = floatArrayOf(0f, 0f, 0f, 0f)
            }
            materialProvider = UbershaderProvider(viewer.engine)
            assetLoader = AssetLoader(viewer.engine, materialProvider!!, EntityManager.get())
            resourceLoader = ResourceLoader(viewer.engine, true)
            loadSceneModels(generation)
            Choreographer.getInstance().postFrameCallback(frameCallback)
        } catch (error: Exception) {
            Log.e("QQuadros3D", "Não foi possível iniciar a cena 3D com GLB", error)
        }
    }

    private fun loadSceneModels(requestGeneration: Int) {
        loadThread?.interrupt()
        val pending = currentScene.elements.mapNotNull { element ->
            DeviceModelAssets.assetPath(element)?.let { PendingModel(element.copy(), it) }
        }
        if (pending.isEmpty()) {
            clearAssets()
            return
        }
        loadThread = Thread({
            val data = pending.mapNotNull { item ->
                try {
                    val bytes = context.assets.open(item.path).use { it.readBytes() }
                    Triple(item, bytes, requestGeneration)
                } catch (error: Exception) {
                    Log.e("QQuadros3D", "GLB não encontrado: ${item.path}", error)
                    null
                }
            }
            post {
                if (!isAttachedToWindow || requestGeneration != generation) return@post
                clearAssets()
                val viewer = modelViewer ?: return@post
                val loader = assetLoader ?: return@post
                val resources = resourceLoader ?: return@post
                data.forEach { (item, bytes, _) ->
                    try {
                        val asset = loader.createAsset(ByteBuffer.wrap(bytes)) ?: return@forEach
                        applyBoardTransform(viewer, asset, item.element)
                        // Cada GLB precisa terminar o carregamento de materiais/texturas
                        // antes de iniciar o próximo; asyncBeginLoad repetido no mesmo
                        // ResourceLoader deixava instâncias sem recursos e invisíveis.
                        resources.loadResources(asset)
                        asset.releaseSourceData()
                        var count = asset.popRenderables(readyEntities)
                        while (count > 0) {
                            viewer.scene.addEntities(readyEntities.copyOf(count))
                            count = asset.popRenderables(readyEntities)
                        }
                        if (asset.lightEntities.isNotEmpty()) {
                            viewer.scene.addEntities(asset.lightEntities)
                        }
                        loadedAssets += asset
                    } catch (error: Exception) {
                        Log.e("QQuadros3D", "Erro ao montar ${item.path} no quadro", error)
                    }
                }
            }
        }, "QQuadros-Board-GLB").apply { start() }
    }

    private fun applyBoardTransform(viewer: ModelViewer, asset: FilamentAsset, element: BoardElement) {
        val box = asset.boundingBox
        val center = box.center
        val half = box.halfExtent
        val hx = max(0.0001f, half[0])
        val hy = max(0.0001f, half[1])
        val hz = max(0.0001f, half[2])
        val width = max(1, element.modules).toFloat()
        val depth = 4.6f
        val height = 0.78f
        // GLB: X = largura, Y = altura, Z = profundidade.
        // Quadro: X = largura, Y = profundidade, Z = altura.
        val sx = width / (2f * hx)
        val sy = depth / (2f * hz)
        val sz = height / (2f * hy)
        val x = element.x / BoardGeometry.MODULE_PX + width / 2f
        val y = element.y / BoardGeometry.MODULE_PX + depth / 2f
        val z = 0.36f + height / 2f
        val transform = floatArrayOf(
            sx, 0f, 0f, 0f,
            0f, 0f, sz, 0f,
            0f, -sy, 0f, 0f,
            x - sx * center[0], y + sy * center[2], z - sz * center[1], 1f
        )
        val tm = viewer.engine.transformManager
        val instance = tm.getInstance(asset.root)
        if (instance != 0) tm.setTransform(instance, transform)
    }

    private fun updateCamera(viewer: ModelViewer) {
        val state = cameraState()
        if (state.width <= 0 || state.height <= 0 || state.base <= 0f) return
        val scale = state.base * state.zoom
        val worldWidth = state.width / scale
        val worldHeight = state.height / scale
        val left = -worldWidth / 2f - state.panX / scale
        val right = worldWidth / 2f - state.panX / scale
        val top = (state.height * 0.56f + state.panY) / scale
        val bottom = top - worldHeight
        val distance = 100.0
        val sy = sin(state.yaw.toDouble())
        val cy = cos(state.yaw.toDouble())
        val sp = sin(state.pitch.toDouble())
        val cp = cos(state.pitch.toDouble())
        val eyeX = sy * sp * distance
        val eyeY = cy * sp * distance
        val eyeZ = cp * distance
        val upX = -sy * cp
        val upY = -cy * cp
        val upZ = sp
        viewer.camera.lookAt(eyeX, eyeY, eyeZ, 0.0, 0.0, 0.0, upX, upY, upZ)
        viewer.camera.setProjection(Camera.Projection.ORTHO, left.toDouble(), right.toDouble(),
            bottom.toDouble(), top.toDouble(), 0.1, 300.0)
    }

    private fun clearAssets() {
        val viewer = modelViewer ?: return
        val loader = assetLoader ?: return
        loadedAssets.toList().forEach { asset ->
            runCatching { viewer.scene.removeEntities(asset.entities) }
            runCatching { loader.destroyAsset(asset) }
        }
        loadedAssets.clear()
        runCatching { resourceLoader?.evictResourceData() }
    }

    override fun onDetachedFromWindow() {
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        loadThread?.interrupt()
        loadThread = null
        clearAssets()
        runCatching { resourceLoader?.destroy() }
        runCatching { assetLoader?.destroy() }
        runCatching { materialProvider?.destroyMaterials() }
        runCatching { materialProvider?.destroy() }
        resourceLoader = null
        assetLoader = null
        materialProvider = null
        // ModelViewer's TextureView attach listener releases its Filament engine.
        modelViewer = null
        super.onDetachedFromWindow()
    }
}
