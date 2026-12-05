package com.example.willaricuy.emergencia

import java.util.Locale

class PosicionUbicacion(
    latitud: Double,
    longitud: Double,
    precisionM: Float,
    val capturadaEn: Long = System.currentTimeMillis()
) {
    var latitud: Double = latitud
        set(value) {
            require(value in -90.0..90.0) { "La latitud debe estar entre -90 y 90." }
            field = value
        }

    var longitud: Double = longitud
        set(value) {
            require(value in -180.0..180.0) { "La longitud debe estar entre -180 y 180." }
            field = value
        }

    var precisionM: Float = precisionM
        set(value) {
            require(value >= 0f) { "La precisión no puede ser negativa." }
            field = value
        }

    init {
        this.latitud = latitud
        this.longitud = longitud
        this.precisionM = precisionM
    }

    fun enlaceMapa(): String = String.format(Locale.US, ENLACE_MAPA, this.latitud, this.longitud)

    companion object {
        private const val ENLACE_MAPA = "https://maps.google.com/?q=%.6f,%.6f"
    }
}
