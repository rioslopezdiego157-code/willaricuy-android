package com.example.willaricuy.emergencia

import com.example.willaricuy.contactos.ContactoEmergencia

class DestinatarioAlerta(
    val contactoId: String,
    nombre: String,
    telefono: String,
    val canal: CanalEnvio = CanalEnvio.SMS,
    val nivelUbicacion: NivelUbicacion = NivelUbicacion.APROXIMADA,
    estadoEnvio: EstadoEnvio = EstadoEnvio.PENDIENTE
) {
    var nombre: String = nombre
        set(value) {
            require(value.isNotBlank()) { "El destinatario necesita un nombre." }
            field = value.trim()
        }

    var telefono: String = telefono
        set(value) {
            require(value.isNotBlank()) { "El destinatario necesita un teléfono." }
            field = value.trim()
        }

    @Volatile
    var estadoEnvio: EstadoEnvio = estadoEnvio

    val iniciales: String
        get() = nombre.take(2).uppercase()

    init {
        require(contactoId.isNotBlank()) { "El destinatario necesita un identificador de contacto." }
        this.nombre = nombre
        this.telefono = telefono
    }

    constructor(contacto: ContactoEmergencia, nivelUbicacion: NivelUbicacion) : this(
        contacto.id,
        contacto.nombre,
        contacto.telefono,
        CanalEnvio.SMS,
        nivelUbicacion
    )
}
