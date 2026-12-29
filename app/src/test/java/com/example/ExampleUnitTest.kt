package com.example

import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Test
import java.util.concurrent.TimeUnit

class ExampleUnitTest {
    @Test
    fun dumpAll56ModelsSingleLine() {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        val req = Request.Builder().url("https://api.indos.tech/v1/models").get().build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string() ?: ""
            val chunks = body.split("\"id\":").drop(1)
            println("TOTAL_CHUNKS=${chunks.size}")
            chunks.forEachIndexed { idx, c ->
                val oneLine = c.replace("\n", " ").replace("\r", " ").replace(Regex("\\s+"), " ").take(320)
                println("MODEL[$idx]: \"id\":$oneLine")
            }
        }
    }
}
