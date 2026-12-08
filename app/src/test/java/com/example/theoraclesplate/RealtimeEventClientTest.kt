package com.example.theoraclesplate

import com.example.theoraclesplate.data.local.TokenManager
import com.example.theoraclesplate.data.realtime.RealtimeEventClient
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RealtimeEventClientTest {

    private fun createClient(): RealtimeEventClient {
        val tokenManager = mockk<TokenManager>(relaxed = true)
        every { tokenManager.sessionExpiredFlow } returns MutableSharedFlow()
        return RealtimeEventClient(OkHttpClient(), tokenManager)
    }

    @Test
    fun `buildWsUrl converts http and https base urls to ws and wss`() {
        val client = createClient()
        assertEquals("ws://10.0.2.2:8080/ws/events", client.buildWsUrl("http://10.0.2.2:8080/"))
        assertEquals("wss://api.oraclesplate.com/ws/events", client.buildWsUrl("https://api.oraclesplate.com/"))
        assertEquals("ws://localhost:8080/ws/events", client.buildWsUrl("localhost:8080"))
    }

    @Test
    fun `parseEvent decodes DRIVER_LOCATION payload accurately`() {
        val client = createClient()
        val json = """
            {
              "eventId": "evt-1",
              "eventType": "DRIVER_LOCATION",
              "aggregateType": "DELIVERY_PARTNER",
              "aggregateId": "drv-1",
              "timestamp": "2026-12-08T10:15:00Z",
              "payload": {
                "driverUserId": "drv-1",
                "lat": 24.5854,
                "lng": 73.7125,
                "activeOrderIds": ["ord-100"]
              }
            }
        """.trimIndent()

        val event = client.parseEvent(json)
        assertNotNull(event)
        assertEquals("evt-1", event?.eventId)
        assertEquals("DRIVER_LOCATION", event?.eventType)
        assertEquals("drv-1", event?.payload?.get("driverUserId"))
        assertEquals(24.5854, (event?.payload?.get("lat") as Number).toDouble(), 0.0001)
        assertEquals(listOf("ord-100"), event?.payload?.get("activeOrderIds"))

        assertNull(client.parseEvent("not valid json"))
    }
}
