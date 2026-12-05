package com.example.willaricuy.emergencia.red

import com.example.willaricuy.emergencia.Alerta
import com.example.willaricuy.emergencia.AlertaJson
import com.example.willaricuy.emergencia.AlertaRepository
import com.example.willaricuy.emergencia.AlmacenAlertasLocal
import com.example.willaricuy.emergencia.DestinatarioAlerta
import com.example.willaricuy.emergencia.EstadoAlerta
import com.example.willaricuy.emergencia.EstadoEnvio
import com.example.willaricuy.emergencia.PosicionUbicacion
import org.json.JSONObject

class AlertaRepositoryRemoto(
    private val api: ApiClient,
    private val almacen: AlmacenAlertasLocal
) : AlertaRepository {

    override fun crear(alerta: Alerta, posicion: PosicionUbicacion?): Alerta {
        almacen.guardar(alerta)
        val cuerpo = AlertaJson.aJson(alerta)
        if (posicion != null) cuerpo.put(CAMPO_POSICION, posicionAJson(posicion))
        intentar { api.post(RUTA_ALERTAS, cuerpo) }
        return alerta
    }

    override fun enviarPosicion(alerta: Alerta, posicion: PosicionUbicacion) {
        intentar { api.post("$RUTA_ALERTAS/${alerta.id}/posiciones", posicionAJson(posicion)) }
    }

    override fun terminar(alerta: Alerta, estado: EstadoAlerta) {
        if (alerta.estado == EstadoAlerta.ACTIVA) alerta.cambiarEstado(estado)
        almacen.guardar(alerta)
        intentar { api.patch("$RUTA_ALERTAS/${alerta.id}", JSONObject().put(CAMPO_ESTADO, alerta.estado.name)) }
    }

    override fun actualizarEstadosEnvio(alerta: Alerta): List<DestinatarioAlerta> {
        val arreglo = intentar { api.get("$RUTA_ALERTAS/${alerta.id}/destinatarios") }?.comoArreglo()
        if (arreglo != null) {
            for (indice in 0 until arreglo.length()) {
                val json = arreglo.optJSONObject(indice) ?: continue
                val estado = EstadoEnvio.values().firstOrNull { it.name == json.optString(CAMPO_ESTADO_ENVIO) }
                alerta.destinatarios.firstOrNull { it.contactoId == json.optString(CAMPO_CONTACTO_ID) }
                    ?.let { destinatario -> estado?.let { destinatario.estadoEnvio = it } }
            }
            almacen.guardar(alerta)
        }
        return alerta.destinatarios
    }

    override fun obtenerActiva(): Alerta? = almacen.obtenerActiva()

    override fun obtenerHistorial(): List<Alerta> = almacen.obtenerHistorial()

    private fun posicionAJson(posicion: PosicionUbicacion): JSONObject = JSONObject()
        .put("latitud", posicion.latitud)
        .put("longitud", posicion.longitud)
        .put("precisionM", posicion.precisionM.toDouble())

    private fun intentar(llamada: () -> RespuestaApi): RespuestaApi? = try {
        llamada()
    } catch (e: ApiException) {
        null
    }

    companion object {
        private const val RUTA_ALERTAS = "/v1/alertas"
        private const val CAMPO_POSICION = "posicion"
        private const val CAMPO_ESTADO = "estado"
        private const val CAMPO_ESTADO_ENVIO = "estadoEnvio"
        private const val CAMPO_CONTACTO_ID = "contactoId"
    }
}
