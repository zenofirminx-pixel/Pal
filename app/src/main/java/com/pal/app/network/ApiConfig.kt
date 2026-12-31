package com.pal.app.network

object ApiConfig {
    const val BASE_URL = "https://backend-two-teal-20.vercel.app"
    const val CONNECT_TIMEOUT = 15000
    const val READ_TIMEOUT = 15000
    // Le backend peut générer pendant 50 s.
    const val STREAM_READ_TIMEOUT = 60000
}
