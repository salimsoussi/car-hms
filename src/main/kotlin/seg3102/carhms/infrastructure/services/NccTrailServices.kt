package seg3102.carhms.infrastructure.services

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.ResourceLoader
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import seg3102.carhms.application.services.NccTrailService
import seg3102.carhms.domain.common.Difficulty
import seg3102.carhms.domain.common.Season
import seg3102.carhms.domain.trail.valueobjects.GeoPoint
import seg3102.carhms.domain.trail.valueobjects.TrailData
import seg3102.carhms.domain.trail.valueobjects.TrailRoute
import java.net.URI
import java.text.Normalizer

/**
 * Couche anticorruption vers les données « Sentiers récréatifs » publiées par la CCN (service ArcGIS, GeoJSON).
 * La CCN publie un segment par entité ; les segments sont regroupés par nom de sentier.
 * Si l'API ne répond pas, on utilise une réplique locale de ces données (classpath). Si les deux échouent,
 * une exception est levée et le cas d'utilisation garde la copie locale en base (H12).
 */
@Component
class NccTrailServiceAdapter(
    @Value("\${ncc.api-url}") private val apiUrl: String,
    @Value("\${ncc.replica}") private val replicaLocation: String,
    private val resourceLoader: ResourceLoader,
    private val objectMapper: ObjectMapper,
) : NccTrailService {

    private val log = LoggerFactory.getLogger(javaClass)
    private val client = RestClient.builder().requestFactory(timeouts()).build()

    override fun fetchTrails(): List<TrailData> {
        val features = try {
            fetchFromApi()
        } catch (e: Exception) {
            log.warn("API de la CCN indisponible ({}), utilisation de la réplique locale", e.message)
            fetchFromReplica()
        }
        return NccTrailTranslator.translate(features)
    }

    private fun fetchFromApi(): List<JsonNode> {
        val features = mutableListOf<JsonNode>()
        var offset = 0
        while (true) {
            val uri = URI.create(
                "$apiUrl/query?where=1%3D1&outFields=TRAIL_NAME,TRAIL_NAME_FR,TRAIL_NUMB,TRAIL_TYPE,SURFACE," +
                    "PARKING,SEASON,DIFFICULTY,SECTOR,HIKING&outSR=4326&geometryPrecision=5" +
                    "&maxAllowableOffset=0.0003&f=geojson&resultOffset=$offset&resultRecordCount=1000"
            )
            val page = client.get().uri(uri).retrieve().body(JsonNode::class.java)
                ?: throw IllegalStateException("réponse vide de la CCN")
            if (page.has("error")) throw IllegalStateException("erreur CCN : ${page.path("error")}")
            val batch = page.path("features").toList()
            features += batch
            val more = page.path("properties").path("exceededTransferLimit").asBoolean(false) ||
                page.path("exceededTransferLimit").asBoolean(false)
            if (batch.isEmpty() || !more) break
            offset += batch.size
        }
        if (features.isEmpty()) throw IllegalStateException("aucun sentier reçu de la CCN")
        return features
    }

    private fun fetchFromReplica(): List<JsonNode> =
        resourceLoader.getResource(replicaLocation).inputStream.use { stream ->
            objectMapper.readTree(stream).path("features").toList()
        }
}

/** Traduction du modèle de la CCN vers le modèle du domaine. */
internal object NccTrailTranslator {

    fun translate(features: List<JsonNode>): List<TrailData> =
        features
            .filter { trailName(it.path("properties")) != null }
            .groupBy { trailName(it.path("properties"))!! }
            .map { (name, segments) -> toTrailData(name, segments) }
            .sortedBy { it.name }

    private fun toTrailData(name: String, segments: List<JsonNode>): TrailData {
        val props = segments.map { it.path("properties") }
        val start = segments.firstNotNullOfOrNull { firstCoordinate(it.path("geometry")) } ?: (45.5 to -75.85)
        val sector = props.map { text(it, "SECTOR") }.firstOrNull { it.isNotBlank() } ?: ""
        return TrailData(
            trailId = "CCN-" + slug(name),
            name = name,
            type = trailType(props.first().path("TRAIL_TYPE").asInt(-1)),
            surface = french(props.map { text(it, "SURFACE") }.firstOrNull { it.isNotBlank() } ?: ""),
            difficulty = props.map { difficulty(text(it, "DIFFICULTY")) }.maxByOrNull { it.ordinal } ?: Difficulty.MODERE,
            season = props.map { season(text(it, "SEASON")) }.firstOrNull { it != null } ?: Season.TOUTE_L_ANNEE,
            sector = sector,
            zone = sector,
            parkingAvailable = props.any { text(it, "PARKING") == "Y" },
            hikingAllowed = props.any { text(it, "HIKING") == "Y" },
            startPoint = GeoPoint(start.first, start.second, "Départ du sentier $name" +
                if (sector.isNotBlank()) " (secteur $sector)" else ""),
            route = TrailRoute(segments.flatMap { lines(it.path("geometry")) }),
        )
    }

    private fun trailName(props: JsonNode): String? {
        val fr = text(props, "TRAIL_NAME_FR")
        if (fr.isNotBlank() && fr != "N/A") return if (fr.all { it.isDigit() }) "Sentier $fr" else fr
        val number = text(props, "TRAIL_NUMB")
        return if (number.isNotBlank() && number != "N/A") "Sentier $number" else null
    }

    private fun text(props: JsonNode, field: String): String = props.path(field).asText("").trim()

    /** « Easy / Facile » -> « Facile ». */
    private fun french(value: String): String = value.substringAfter(" / ", value).trim()

    private fun difficulty(value: String): Difficulty {
        val v = value.lowercase()
        return when {
            v.contains("very") || v.contains("très") -> Difficulty.TRES_DIFFICILE
            v.contains("difficult") -> Difficulty.DIFFICILE
            v.contains("intermediate") || v.contains("moderate") || v.contains("interm") -> Difficulty.MODERE
            v.contains("easy") || v.contains("facile") -> Difficulty.FACILE
            else -> Difficulty.MODERE
        }
    }

    private fun season(value: String): Season? {
        val v = value.lowercase()
        return when {
            v.contains("year") || v.contains("toute") -> Season.TOUTE_L_ANNEE
            v.contains("winter") || v.contains("hiver") -> Season.HIVER
            v.contains("summer") || v.contains("été") -> Season.ETE
            else -> null
        }
    }

    private fun trailType(code: Int): String = when (code) {
        4 -> "Sentier polyvalent"
        7 -> "Sentier de randonnée"
        2 -> "Sentier informel"
        else -> "Sentier"
    }

    /** Segments d'une LineString ou d'une MultiLineString (GeoJSON : [longitude, latitude]). */
    private fun lines(geometry: JsonNode): List<List<GeoPoint>> {
        val coordinates = geometry.path("coordinates")
        val raw = when (geometry.path("type").asText()) {
            "LineString" -> listOf(coordinates)
            "MultiLineString" -> coordinates.toList()
            else -> emptyList()
        }
        return raw.map { line -> line.map { GeoPoint(it[1].asDouble(), it[0].asDouble(), "") } }
            .filter { it.size >= 2 }
    }

    /** Premier point (latitude, longitude) d'une LineString ou d'une MultiLineString. */
    private fun firstCoordinate(geometry: JsonNode): Pair<Double, Double>? {
        var node = geometry.path("coordinates")
        while (node.isArray && node.size() > 0 && node[0].isArray) node = node[0]
        if (!node.isArray || node.size() < 2) return null
        return node[1].asDouble() to node[0].asDouble()
    }

    private fun slug(name: String): String =
        Normalizer.normalize(name, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")
            .uppercase().replace(Regex("[^A-Z0-9]+"), "-").trim('-')
}
