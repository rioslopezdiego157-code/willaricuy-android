package com.example.willaricuy.emergencia

import com.example.willaricuy.emergencia.integracion.PrivacidadProvider

class AlmacenAlertasLocal(
    private val preferencias: EmergenciaPreferences,
    private val privacidad: PrivacidadProvider
) {
    fun guardar(alerta: Alerta) {
        if (privacidad.guardarHistorial()) {
            val otras = preferencias.obtenerHistorial().filter { it.id != alerta.id }
            preferencias.guardarHistorial(listOf(alerta) + otras)
        }
        actualizarAlertaActiva(alerta)
    }

    fun obtenerActiva(): Alerta? {
        val activa = preferencias.obtenerAlertaActiva() ?: return null
        if (activa.estado != EstadoAlerta.ACTIVA) return null
        if (!activa.estaVigente()) {
            activa.cambiarEstado(EstadoAlerta.EXPIRADA)
            guardar(activa)
            return null
        }
        return activa
    }

    fun obtenerHistorial(): List<Alerta> =
        preferencias.obtenerHistorial().sortedByDescending { it.creadaEn }

    fun borrarHistorial() = preferencias.borrarHistorial()

    private fun actualizarAlertaActiva(alerta: Alerta) {
        val actual = preferencias.obtenerAlertaActiva()
        when {
            alerta.estado == EstadoAlerta.ACTIVA -> preferencias.guardarAlertaActiva(alerta)
            actual?.id == alerta.id -> preferencias.guardarAlertaActiva(null)
        }
    }
}
