package com.example.willaricuy

import androidx.appcompat.app.AlertDialog
import com.example.willaricuy.alertas.AlertaComunitaria

class AlertaEmitidaActivity : PantallaAlertasActivity() {
    override val tituloBandeja = R.string.alertas_emitidas_titulo
    override val tituloDetalle = R.string.alerta_emitida_titulo
    override val mensajeVacio = R.string.alertas_emitidas_vacias

    override fun buscarLista() = repositorio.emitidas()

    override fun mostrarDetalle(alerta: AlertaComunitaria) {
        val destinatarios = alerta.destinatarios ?: 0
        val activada = alerta.estado == "ACTIVA"
        val resumen = when {
            !activada -> getString(R.string.alerta_concluida)
            destinatarios == 0 -> getString(R.string.alerta_emitida_sin_receptores)
            else -> getString(R.string.alerta_emitida_resumen, destinatarios, alerta.aceptadas ?: 0)
        }
        pintarDetalle(alerta, resumen)
        if (!activada) return

        if (alerta.latitud != null && alerta.longitud != null) {
            mostrarAccion(accionPrincipal, R.string.mapa_emergencia_ver) { abrirMapa(alerta.id) }
        }
        mostrarAccion(accionSecundaria, R.string.alerta_cancelar_envio) { confirmarCancelacion(alerta.id) }
    }

    // Solicito confirmación para evitar cancelar la ayuda por tocar el botón sin querer.
    private fun confirmarCancelacion(id: String) {
        AlertDialog.Builder(this)
            .setTitle(R.string.alerta_cancelar_pregunta)
            .setMessage(R.string.alerta_cancelar_descripcion)
            .setNegativeButton(R.string.alerta_mantener_activa, null)
            .setPositiveButton(R.string.alerta_cancelar_envio) { _, _ ->
                guardarCambio { repositorio.cancelar(id) }
            }
            .show()
    }
}
