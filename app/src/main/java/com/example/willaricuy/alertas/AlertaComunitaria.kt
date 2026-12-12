package com.example.willaricuy.alertas

data class AlertaComunitaria(
    val id: String,
    val estado: String,
    val creadaEn: String,
    val expiraEn: String,
    val latitud: Double?,
    val longitud: Double?,
    val respuesta: String?,
    val destinatarios: Int?,
    val aceptadas: Int?
)

object ExtrasAlerta {
    const val ID = "id_alerta"
}
