package com.example.theoraclesplate.data.repository

import com.example.theoraclesplate.domain.repository.GeocodingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.osmdroid.util.GeoPoint
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject

class GeocodingRepositoryImpl @Inject constructor() : GeocodingRepository {

    override suspend fun getCoordinatesFromAddress(address: String): GeoPoint? {
        return withContext(Dispatchers.IO) {
            try {
                val encoded = URLEncoder.encode(address, "UTF-8")
                val url = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=1"
                val connection = URL(url).openConnection()
                connection.setRequestProperty("User-Agent", "OraclesPlateApp/1.0")
                val response = connection.getInputStream().bufferedReader().readText()
                val array = JSONArray(response)
                if (array.length() > 0) {
                    val obj = array.getJSONObject(0)
                    val lat = obj.getDouble("lat")
                    val lon = obj.getDouble("lon")
                    GeoPoint(lat, lon)
                } else null
            } catch (e: Exception) {
                null
            }
        }
    }
}
