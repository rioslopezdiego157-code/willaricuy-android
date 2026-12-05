package com.example.willaricuy.emergencia.integracion

import com.example.willaricuy.emergencia.EmergenciaPreferences

enum class TipoSesion { INVITADO, REGISTRADO }

class SesionUsuario(
    val tipo: TipoSesion,
    val identificadorLocal: String,
    val usuarioId: String? = null,
    val token: String? = null
) {
    init {
        require(identificadorLocal.isNotBlank()) { "La sesión necesita un identificador local." }
        if (tipo == TipoSesion.REGISTRADO) {
            require(!usuarioId.isNullOrBlank() && !token.isNullOrBlank()) {
                "Una sesión registrada necesita usuario y token."
            }
        }
    }
}

interface SesionProvider {
    fun obtenerSesion(): SesionUsuario
}

class SesionInvitadoPorDefecto(private val preferencias: EmergenciaPreferences) : SesionProvider {
    override fun obtenerSesion(): SesionUsuario =
        SesionUsuario(TipoSesion.INVITADO, preferencias.obtenerIdentificadorLocal())
}
