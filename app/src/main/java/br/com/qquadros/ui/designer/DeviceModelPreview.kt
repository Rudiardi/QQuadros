package br.com.qquadros.ui.designer

import android.content.Context
import android.graphics.Color
import android.util.Log
import android.view.Choreographer
import android.view.TextureView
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
        return when (kind.category) {
            DeviceCategory.BREAKERS -> {
                if (!kind.name.startsWith("BREAKER_")) return null
                "models/disjuntor_ralv_${element.poles.coerceIn(1, 4)}p.glb"
            }
            DeviceCategory.SURGE ->
                "models/dps_ralv_${element.poles.coerceIn(1, 4)}p.glb"
            DeviceCategory.RESIDUAL ->
                "models/dr_ralv_${element.poles.coerceIn(2, 4)}p.glb"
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
