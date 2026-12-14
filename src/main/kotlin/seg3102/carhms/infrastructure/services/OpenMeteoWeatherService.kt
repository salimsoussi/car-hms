package seg3102.carhms.infrastructure.services

import com.fasterxml.jackson.databind.JsonNode
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import seg3102.carhms.application.services.WeatherService
import seg3102.carhms.domain.trail.valueobjects.GeoPoint
import seg3102.carhms.domain.weather.valueobjects.Precipitation
import seg3102.carhms.domain.weather.valueobjects.WeatherForecast
import java.net.URI
import java.time.LocalDate

/**
 * Prévisions quotidiennes d'Open-Meteo (gratuit, sans clé). Lève une exception si le service est injoignable ;
 * le cas d'utilisation envoie alors le rappel sans avertissement.
 */
@Component
class OpenMeteoWeatherService(
    @Value("\${weather.base-url}") private val baseUrl: String,
) : WeatherService {

    private val client = RestClient.builder().requestFactory(timeouts()).build()

    override fun forecast(location: GeoPoint, date: LocalDate): WeatherForecast {
        val uri = URI.create(
            "$baseUrl?latitude=${location.latitude}&longitude=${location.longitude}" +
                "&daily=rain_sum,snowfall_sum,precipitation_sum&timezone=America%2FToronto" +
                "&start_date=$date&end_date=$date"
        )
        val body = client.get().uri(uri).retrieve().body(JsonNode::class.java)
            ?: throw IllegalStateException("réponse météo vide")
        val daily = body.path("daily")
        val snow = daily.path("snowfall_sum").path(0).asDouble(0.0)
        val rain = daily.path("rain_sum").path(0).asDouble(0.0)
        val precipitation = when {
            snow > 0.0 -> Precipitation.NEIGE
            rain > 0.0 -> Precipitation.PLUIE
            else -> Precipitation.AUCUNE
        }
        return WeatherForecast(date, precipitation)
    }
}

internal fun timeouts() = org.springframework.http.client.SimpleClientHttpRequestFactory().apply {
    setConnectTimeout(3000)
    setReadTimeout(10000)
}
