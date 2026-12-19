package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val enabled: Boolean = true,
    /** Bitmask: bit 0 = Sunday, bit 1 = Monday, ..., bit 6 = Saturday. 0 = one-time alarm. */
    val repeatDaysMask: Int = 0,
    /** Empty string means use the global default ringtone from Settings. */
    val ringtoneUri: String = "",
    val ringtoneTitle: String = "Default Alarm",
    val isCustomAudio: Boolean = false,
    val vibrate: Boolean = true,
    /** Optional group label (e.g. "Morning", "Work") for grouping and toggling alarms together. */
    val groupName: String = ""
)

@Entity(tableName = "world_cities")
data class WorldCityEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val cityName: String,
    val country: String,
    val zoneId: String,
    val latitude: Double,
    val longitude: Double,
    val sortOrder: Int = 0
)

data class CityPreset(
    val cityName: String,
    val country: String,
    val zoneId: String,
    val latitude: Double,
    val longitude: Double
)

object WorldCityCatalog {
    val cities: List<CityPreset> = listOf(
        CityPreset("San Francisco", "USA", "America/Los_Angeles", 37.7749, -122.4194),
        CityPreset("New York", "USA", "America/New_York", 40.7128, -74.0060),
        CityPreset("Chicago", "USA", "America/Chicago", 41.8781, -87.6298),
        CityPreset("Denver", "USA", "America/Denver", 39.7392, -104.9903),
        CityPreset("Honolulu", "USA", "Pacific/Honolulu", 21.3069, -157.8583),
        CityPreset("Toronto", "Canada", "America/Toronto", 43.6532, -79.3832),
        CityPreset("Mexico City", "Mexico", "America/Mexico_City", 19.4326, -99.1332),
        CityPreset("São Paulo", "Brazil", "America/Sao_Paulo", -23.5505, -46.6333),
        CityPreset("Buenos Aires", "Argentina", "America/Argentina/Buenos_Aires", -34.6037, -58.3816),
        CityPreset("London", "UK", "Europe/London", 51.5072, -0.1276),
        CityPreset("Paris", "France", "Europe/Paris", 48.8566, 2.3522),
        CityPreset("Berlin", "Germany", "Europe/Berlin", 52.5200, 13.4050),
        CityPreset("Zurich", "Switzerland", "Europe/Zurich", 47.3769, 8.5417),
        CityPreset("Madrid", "Spain", "Europe/Madrid", 40.4168, -3.7038),
        CityPreset("Rome", "Italy", "Europe/Rome", 41.9028, 12.4964),
        CityPreset("Amsterdam", "Netherlands", "Europe/Amsterdam", 52.3676, 4.9041),
        CityPreset("Stockholm", "Sweden", "Europe/Stockholm", 59.3293, 18.0686),
        CityPreset("Istanbul", "Turkey", "Europe/Istanbul", 41.0082, 28.9784),
        CityPreset("Cairo", "Egypt", "Africa/Cairo", 30.0444, 31.2357),
        CityPreset("Lagos", "Nigeria", "Africa/Lagos", 6.5244, 3.3792),
        CityPreset("Johannesburg", "South Africa", "Africa/Johannesburg", -26.2041, 28.0473),
        CityPreset("Dubai", "UAE", "Asia/Dubai", 25.2048, 55.2708),
        CityPreset("Mumbai", "India", "Asia/Kolkata", 19.0760, 72.8777),
        CityPreset("Bangkok", "Thailand", "Asia/Bangkok", 13.7563, 100.5018),
        CityPreset("Singapore", "Singapore", "Asia/Singapore", 1.3521, 103.8198),
        CityPreset("Hong Kong", "China", "Asia/Hong_Kong", 22.3193, 114.1694),
        CityPreset("Shanghai", "China", "Asia/Shanghai", 31.2304, 121.4737),
        CityPreset("Seoul", "South Korea", "Asia/Seoul", 37.5665, 126.9780),
        CityPreset("Tokyo", "Japan", "Asia/Tokyo", 35.6762, 139.6503),
        CityPreset("Sydney", "Australia", "Australia/Sydney", -33.8688, 151.2093),
        CityPreset("Auckland", "New Zealand", "Pacific/Auckland", -36.8509, 174.7645),
        CityPreset("Reykjavik", "Iceland", "Atlantic/Reykjavik", 64.1466, -21.9426)
    )
}
