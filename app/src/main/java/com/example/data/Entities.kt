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
        // North America
        CityPreset("Honolulu", "USA", "Pacific/Honolulu", 21.3069, -157.8583),
        CityPreset("Anchorage", "USA", "America/Anchorage", 61.2181, -149.9003),
        CityPreset("San Francisco", "USA", "America/Los_Angeles", 37.7749, -122.4194),
        CityPreset("Los Angeles", "USA", "America/Los_Angeles", 34.0522, -118.2437),
        CityPreset("Seattle", "USA", "America/Los_Angeles", 47.6062, -122.3321),
        CityPreset("Vancouver", "Canada", "America/Vancouver", 49.2827, -123.1207),
        CityPreset("Las Vegas", "USA", "America/Los_Angeles", 36.1699, -115.1398),
        CityPreset("Phoenix", "USA", "America/Phoenix", 33.4484, -112.0740),
        CityPreset("Denver", "USA", "America/Denver", 39.7392, -104.9903),
        CityPreset("Calgary", "Canada", "America/Edmonton", 51.0447, -114.0719),
        CityPreset("Chicago", "USA", "America/Chicago", 41.8781, -87.6298),
        CityPreset("Dallas", "USA", "America/Chicago", 32.7767, -96.7970),
        CityPreset("Houston", "USA", "America/Chicago", 29.7604, -95.3698),
        CityPreset("Mexico City", "Mexico", "America/Mexico_City", 19.4326, -99.1332),
        CityPreset("New York", "USA", "America/New_York", 40.7128, -74.0060),
        CityPreset("Miami", "USA", "America/New_York", 25.7617, -80.1918),
        CityPreset("Boston", "USA", "America/New_York", 42.3601, -71.0589),
        CityPreset("Atlanta", "USA", "America/New_York", 33.7490, -84.3880),
        CityPreset("Toronto", "Canada", "America/Toronto", 43.6532, -79.3832),
        CityPreset("Montreal", "Canada", "America/Toronto", 45.5017, -73.5673),
        CityPreset("Havana", "Cuba", "America/Havana", 23.1136, -82.3666),
        CityPreset("Halifax", "Canada", "America/Halifax", 44.6488, -63.5752),
        CityPreset("St. John's", "Canada", "America/St_Johns", 47.5615, -52.7126),

        // Central & South America
        CityPreset("San José", "Costa Rica", "America/Costa_Rica", 9.9281, -84.0907),
        CityPreset("Panama City", "Panama", "America/Panama", 8.9824, -79.5199),
        CityPreset("Bogotá", "Colombia", "America/Bogota", 4.7110, -74.0721),
        CityPreset("Lima", "Peru", "America/Lima", -12.0464, -77.0428),
        CityPreset("Quito", "Ecuador", "America/Guayaquil", -0.1807, -78.4678),
        CityPreset("Caracas", "Venezuela", "America/Caracas", 10.4806, -66.9036),
        CityPreset("Santiago", "Chile", "America/Santiago", -33.4489, -70.6693),
        CityPreset("São Paulo", "Brazil", "America/Sao_Paulo", -23.5505, -46.6333),
        CityPreset("Rio de Janeiro", "Brazil", "America/Sao_Paulo", -22.9068, -43.1729),
        CityPreset("Buenos Aires", "Argentina", "America/Argentina/Buenos_Aires", -34.6037, -58.3816),
        CityPreset("Montevideo", "Uruguay", "America/Montevideo", -34.9011, -56.1645),

        // Europe
        CityPreset("Reykjavik", "Iceland", "Atlantic/Reykjavik", 64.1466, -21.9426),
        CityPreset("Dublin", "Ireland", "Europe/Dublin", 53.3498, -6.2603),
        CityPreset("Lisbon", "Portugal", "Europe/Lisbon", 38.7223, -9.1393),
        CityPreset("London", "UK", "Europe/London", 51.5072, -0.1276),
        CityPreset("Edinburgh", "UK", "Europe/London", 55.9533, -3.1883),
        CityPreset("Paris", "France", "Europe/Paris", 48.8566, 2.3522),
        CityPreset("Brussels", "Belgium", "Europe/Brussels", 50.8503, 4.3517),
        CityPreset("Amsterdam", "Netherlands", "Europe/Amsterdam", 52.3676, 4.9041),
        CityPreset("Madrid", "Spain", "Europe/Madrid", 40.4168, -3.7038),
        CityPreset("Barcelona", "Spain", "Europe/Madrid", 41.3874, 2.1686),
        CityPreset("Zurich", "Switzerland", "Europe/Zurich", 47.3769, 8.5417),
        CityPreset("Geneva", "Switzerland", "Europe/Zurich", 46.2044, 6.1432),
        CityPreset("Milan", "Italy", "Europe/Rome", 45.4642, 9.1900),
        CityPreset("Rome", "Italy", "Europe/Rome", 41.9028, 12.4964),
        CityPreset("Berlin", "Germany", "Europe/Berlin", 52.5200, 13.4050),
        CityPreset("Munich", "Germany", "Europe/Berlin", 48.1351, 11.5820),
        CityPreset("Vienna", "Austria", "Europe/Vienna", 48.2082, 16.3738),
        CityPreset("Prague", "Czechia", "Europe/Prague", 50.0755, 14.4378),
        CityPreset("Warsaw", "Poland", "Europe/Warsaw", 52.2297, 21.0122),
        CityPreset("Budapest", "Hungary", "Europe/Budapest", 47.4979, 19.0402),
        CityPreset("Copenhagen", "Denmark", "Europe/Copenhagen", 55.6761, 12.5683),
        CityPreset("Oslo", "Norway", "Europe/Oslo", 59.9139, 10.7522),
        CityPreset("Stockholm", "Sweden", "Europe/Stockholm", 59.3293, 18.0686),
        CityPreset("Helsinki", "Finland", "Europe/Helsinki", 60.1699, 24.9384),
        CityPreset("Athens", "Greece", "Europe/Athens", 37.9838, 23.7275),
        CityPreset("Bucharest", "Romania", "Europe/Bucharest", 44.4268, 26.1025),
        CityPreset("Kyiv", "Ukraine", "Europe/Kyiv", 50.4501, 30.5234),
        CityPreset("Istanbul", "Turkey", "Europe/Istanbul", 41.0082, 28.9784),
        CityPreset("Moscow", "Russia", "Europe/Moscow", 55.7558, 37.6173),

        // Africa
        CityPreset("Casablanca", "Morocco", "Africa/Casablanca", 33.5731, -7.5898),
        CityPreset("Accra", "Ghana", "Africa/Accra", 5.6037, -0.1870),
        CityPreset("Lagos", "Nigeria", "Africa/Lagos", 6.5244, 3.3792),
        CityPreset("Cairo", "Egypt", "Africa/Cairo", 30.0444, 31.2357),
        CityPreset("Johannesburg", "South Africa", "Africa/Johannesburg", -26.2041, 28.0473),
        CityPreset("Cape Town", "South Africa", "Africa/Johannesburg", -33.9249, 18.4241),
        CityPreset("Nairobi", "Kenya", "Africa/Nairobi", -1.2921, 36.8219),
        CityPreset("Addis Ababa", "Ethiopia", "Africa/Addis_Ababa", 8.9806, 38.7578),

        // Middle East
        CityPreset("Jerusalem", "Israel", "Asia/Jerusalem", 31.7683, 35.2137),
        CityPreset("Riyadh", "Saudi Arabia", "Asia/Riyadh", 24.7136, 46.6753),
        CityPreset("Doha", "Qatar", "Asia/Qatar", 25.2854, 51.5310),
        CityPreset("Tehran", "Iran", "Asia/Tehran", 35.6892, 51.3890),
        CityPreset("Dubai", "UAE", "Asia/Dubai", 25.2048, 55.2708),
        CityPreset("Abu Dhabi", "UAE", "Asia/Dubai", 24.4539, 54.3773),
        CityPreset("Muscat", "Oman", "Asia/Muscat", 23.5880, 58.3829),

        // South, Southeast & East Asia
        CityPreset("Karachi", "Pakistan", "Asia/Karachi", 24.8607, 67.0011),
        CityPreset("Tashkent", "Uzbekistan", "Asia/Tashkent", 41.2995, 69.2401),
        CityPreset("Mumbai", "India", "Asia/Kolkata", 19.0760, 72.8777),
        CityPreset("New Delhi", "India", "Asia/Kolkata", 28.6139, 77.2090),
        CityPreset("Bengaluru", "India", "Asia/Kolkata", 12.9716, 77.5946),
        CityPreset("Colombo", "Sri Lanka", "Asia/Colombo", 6.9271, 79.8612),
        CityPreset("Kathmandu", "Nepal", "Asia/Kathmandu", 27.7172, 85.3240),
        CityPreset("Dhaka", "Bangladesh", "Asia/Dhaka", 23.8103, 90.4125),
        CityPreset("Yangon", "Myanmar", "Asia/Yangon", 16.8409, 96.1735),
        CityPreset("Bangkok", "Thailand", "Asia/Bangkok", 13.7563, 100.5018),
        CityPreset("Hanoi", "Vietnam", "Asia/Ho_Chi_Minh", 21.0278, 105.8342),
        CityPreset("Ho Chi Minh City", "Vietnam", "Asia/Ho_Chi_Minh", 10.8231, 106.6297),
        CityPreset("Jakarta", "Indonesia", "Asia/Jakarta", -6.2088, 106.8456),
        CityPreset("Kuala Lumpur", "Malaysia", "Asia/Kuala_Lumpur", 3.1390, 101.6869),
        CityPreset("Singapore", "Singapore", "Asia/Singapore", 1.3521, 103.8198),
        CityPreset("Bali", "Indonesia", "Asia/Makassar", -8.3405, 115.0920),
        CityPreset("Hong Kong", "China", "Asia/Hong_Kong", 22.3193, 114.1694),
        CityPreset("Manila", "Philippines", "Asia/Manila", 14.5995, 120.9842),
        CityPreset("Taipei", "Taiwan", "Asia/Taipei", 25.0330, 121.5654),
        CityPreset("Beijing", "China", "Asia/Shanghai", 39.9042, 116.4074),
        CityPreset("Shanghai", "China", "Asia/Shanghai", 31.2304, 121.4737),
        CityPreset("Seoul", "South Korea", "Asia/Seoul", 37.5665, 126.9780),
        CityPreset("Tokyo", "Japan", "Asia/Tokyo", 35.6762, 139.6503),
        CityPreset("Osaka", "Japan", "Asia/Tokyo", 34.6937, 135.5023),

        // Oceania & Pacific
        CityPreset("Perth", "Australia", "Australia/Perth", -31.9505, 115.8605),
        CityPreset("Adelaide", "Australia", "Australia/Adelaide", -34.9285, 138.6007),
        CityPreset("Brisbane", "Australia", "Australia/Brisbane", -27.4705, 153.0260),
        CityPreset("Sydney", "Australia", "Australia/Sydney", -33.8688, 151.2093),
        CityPreset("Melbourne", "Australia", "Australia/Melbourne", -37.8136, 144.9631),
        CityPreset("Auckland", "New Zealand", "Pacific/Auckland", -36.8509, 174.7645),
        CityPreset("Wellington", "New Zealand", "Pacific/Auckland", -41.2865, 174.7762),
        CityPreset("Suva", "Fiji", "Pacific/Fiji", -18.1416, 178.4419)
    )
}
