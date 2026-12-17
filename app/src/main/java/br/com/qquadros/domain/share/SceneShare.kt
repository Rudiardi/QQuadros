package br.com.qquadros.domain.share

import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.SceneCodec
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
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
        require(maxPayloadPerQr > 0) { "maxPayloadPerQr deve ser maior que zero" }
        val encoded = Base64.getEncoder().encodeToString(payload.toByteArray(StandardCharsets.UTF_8))
        if (encoded.length <= maxPayloadPerQr) return listOf("QQ1|1|1|$encoded")
        val total = (encoded.length + maxPayloadPerQr - 1) / maxPayloadPerQr
        return (0 until total).map { index ->
            val start = index * maxPayloadPerQr
            val end = minOf(start + maxPayloadPerQr, encoded.length)
            "QQ1|$total|${index + 1}|${encoded.substring(start, end)}"
        }
    }

    /** Reconstroi o payload; retorna null se houver parte ausente, duplicada ou invalida. */
    fun reassembleFromQr(parts: List<String>): String? {
        if (parts.isEmpty()) return null
        val parsed = parts.map { parseQrPart(it) ?: return null }
        val total = parsed.first().first
        if (total <= 0 || parsed.size != total || parsed.any { it.first != total }) return null
        val byNumber = parsed.associateBy { it.second }
        if (byNumber.size != total || (1..total).any { it !in byNumber }) return null
        val base64 = (1..total).joinToString("") { byNumber.getValue(it).third }
        return runCatching {
            String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    private fun parseQrPart(raw: String): Triple<Int, Int, String>? {
        val fields = raw.split("|", limit = 4)
        if (fields.size != 4 || fields[0] != "QQ1") return null
        val total = fields[1].toIntOrNull()?.takeIf { it > 0 } ?: return null
        val partNum = fields[2].toIntOrNull()?.takeIf { it in 1..total } ?: return null
        if (fields[3].isEmpty()) return null
        return Triple(total, partNum, fields[3])
    }
    /** Verifica se uma string escaneada e uma parte QR do QQuadros. */
    fun isQqPart(raw: String): Boolean = raw.startsWith("QQ1|")
}
