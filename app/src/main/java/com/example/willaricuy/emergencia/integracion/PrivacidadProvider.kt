package com.example.willaricuy.emergencia.integracion

import android.content.Context

interface PrivacidadProvider {
    fun sincronizarContactos(): Boolean
    fun compartirUbicacionContactos(): Boolean
    fun guardarHistorial(): Boolean
}

class PrivacidadLocalPorDefecto(contexto: Context) : PrivacidadProvider {
    private val preferencias = contexto.applicationContext
        .getSharedPreferences(ARCHIVO_DIEGO, Context.MODE_PRIVATE)

    override fun sincronizarContactos(): Boolean = preferencias.getBoolean(CLAVE_SINCRONIZAR, false)

    override fun compartirUbicacionContactos(): Boolean = preferencias.getBoolean(CLAVE_UBICACION, true)

    override fun guardarHistorial(): Boolean = preferencias.getBoolean(CLAVE_HISTORIAL, true)

    companion object {
        private const val ARCHIVO_DIEGO = "preferenciasWillaricuy"
        private const val CLAVE_SINCRONIZAR = "sincronizarContactos"
        private const val CLAVE_UBICACION = "compartirUbicacion"
        private const val CLAVE_HISTORIAL = "guardarHistorial"
    }
}
