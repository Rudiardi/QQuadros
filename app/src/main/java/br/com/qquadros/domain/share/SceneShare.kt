package br.com.qquadros.domain.share

import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.SceneCodec
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Base64

/**
 * Compartilhamento de cenas em pacote .qquadros e QR em partes.
 *
 * Formato do pacote .qquadros: JSON com metadata + cena codificada.
 * Formato QR em partes: QQ1|<total>|<parte>|<base64-payload> para multiplos QRs.
 *
 * Logica pura — sem android.*.
 */
object SceneShare {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Serializable
    data class QQuadrosPackage(
        val format: String = "qquadros",
        val version: Int = 1,
        val name: String = "",
        val createdAt: Long = System.currentTimeMillis(),
        val sceneJson: String = ""
    )

    /** Codifica a cena em um pacote .qquadros (JSON). */
    fun encode(scene: BoardScene, name: String = ""): String {
        val pkg = QQuadrosPackage(
            name = name,
            sceneJson = SceneCodec.encode(scene)
        )
        return json.encodeToString(QQuadrosPackage.serializer(), pkg)
    }

    /** Decodifica um pacote .qquadros; retorna null se invalido. */
    fun decode(raw: String): BoardScene? {
        if (raw.isBlank()) return null
        val pkg = runCatching { json.decodeFromString(QQuadrosPackage.serializer(), raw) }.getOrNull() ?: return null
        if (pkg.format != "qquadros") return null
        return SceneCodec.decodeOrNull(pkg.sceneJson)
    }

    /**
     * Divide o payload em partes QR no formato QQ1|<total>|<parte>|<base64>.
     * Cada QR cabe ~800 chars de payload util.
     */
    fun splitForQr(payload: String, maxPayloadPerQr: Int = 800): List<String> {
        if (payload.length <= maxPayloadPerQr) {
            return listOf("QQ1|1|1|${Base64.getEncoder().encodeToString(payload.toByteArray())}")
        }
        val total = (payload.length + maxPayloadPerQr - 1) / maxPayloadPerQr
        val parts = mutableListOf<String>()
        for (i in 0 until total) {
            val start = i * maxPayloadPerQr
            val end = minOf(start + maxPayloadPerQr, payload.length)
            val chunk = payload.substring(start, end)
            val encoded = Base64.getEncoder().encodeToString(chunk.toByteArray())
            parts.add("QQ1|$total|${i + 1}|$encoded")
        }
        return parts
    }

    /** Reconstroi o payload a partir das partes QR. Retorna null se incompleto ou invalido. */
    fun reassembleFromQr(parts: List<String>): String? {
        if (parts.isEmpty()) return null
        val parsed = parts.mapNotNull { parseQrPart(it) }
        if (parsed.isEmpty()) return null
        val total = parsed[0].first
        if (parsed.size != total) return null
        // Ordenar por numero da parte
        val sorted = parsed.sortedBy { it.second }
        val base64 = sorted.joinToString("") { it.third }
        return runCatching {
            String(Base64.getDecoder().decode(base64))
        }.getOrNull()
    }

    private fun parseQrPart(raw: String): Triple<Int, Int, String>? {
        val parts = raw.split("|")
        if (parts.size != 4) return null
        if (parts[0] != "QQ1") return null
        val total = parts[1].toIntOrNull() ?: return null
        val partNum = parts[2].toIntOrNull() ?: return null
        return Triple(total, partNum, parts[3])
    }

    /** Verifica se uma string escaneada e uma parte QR do QQuadros. */
    fun isQqPart(raw: String): Boolean = raw.startsWith("QQ1|")
}
