package com.example.willaricuy.alertas

import android.content.Context
import com.example.willaricuy.BuildConfig
import com.example.willaricuy.R
import com.example.willaricuy.emergencia.red.ApiClient
import com.example.willaricuy.emergencia.red.RespuestaApi
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.round

class ErrorComunitario(mensaje: String, val codigo: Int = 0) : Exception(mensaje)

class RepositorioAlertasComunitarias private constructor(private val contexto: Context) {
    private val instalacion = InstalacionComunitaria(contexto)
    private val api by lazy {
        val url = BuildConfig.API_COMUNITARIA_URL
        if (url.isBlank()) throw ErrorComunitario(contexto.getString(R.string.comunidad_sin_servidor))
        ApiClient(url, permitirHttpLocal = BuildConfig.DEBUG)
    }

    fun emitir(latitud: Double, longitud: Double, idSolicitud: String): AlertaComunitaria {
        val cuerpo = coordenadas(latitud, longitud).put("id", idSolicitud)
        return leerAlerta(validar(api.post(ALERTAS, cuerpo, instalacion.token())).objeto())
    }

    fun emitidas(): List<AlertaComunitaria> = listar("emitidas")

    fun recibidas(): List<AlertaComunitaria> = listar("recibidas")

    fun detalle(id: String): AlertaComunitaria =
        leerAlerta(validar(api.get(rutaAlerta(id), instalacion.token())).objeto())

    fun responder(id: String, aceptar: Boolean): AlertaComunitaria {
        val cuerpo = JSONObject().put("respuesta", if (aceptar) "ACEPTADA" else "RECHAZADA")
        val respuesta = api.put("${rutaAlerta(id)}/respuesta", cuerpo, instalacion.token())
        return leerAlerta(validar(respuesta).objeto())
    }

    fun cancelar(id: String): AlertaComunitaria =
        leerAlerta(validar(api.put("${rutaAlerta(id)}/cancelacion", token = instalacion.token())).objeto())

    internal fun cambiarParticipacion(activo: Boolean, latitud: Double = 0.0, longitud: Double = 0.0) {
        // Para participar solo necesito la zona. Reduzco la precisión antes de enviar los datos.
        val cuerpo = if (activo) coordenadas(round(latitud * 1000) / 1000, round(longitud * 1000) / 1000) else JSONObject()
        cuerpo.put("activo", activo)
        val respuesta = validar(api.put(PARTICIPACION, cuerpo, instalacion.token())).objeto()
        val fecha = if (respuesta.getBoolean("activo")) fechaEnMilisegundos(respuesta.getString("expiraEn")) else 0L
        instalacion.guardarParticipacion(fecha)
    }

    internal fun actualizarTokenFcm(token: String?) {
        if (!instalacion.participacionVigente()) return
        val cuerpo = JSONObject().put("tokenFcm", token ?: JSONObject.NULL)
        validar(api.put("$PARTICIPACION/token", cuerpo, instalacion.token()))
    }

    private fun listar(tipo: String): List<AlertaComunitaria> {
        val respuesta = validar(api.get("$ALERTAS?tipo=$tipo", instalacion.token()))
        val lista = respuesta.comoArreglo() ?: respuestaInvalida()
        return List(lista.length()) { indice -> leerAlerta(lista.getJSONObject(indice)) }
    }

    // Cada pantalla pide la misma ficha. El servidor decide qué campos puede ver el solicitante.
    private fun leerAlerta(alerta: JSONObject) = AlertaComunitaria(
        id = alerta.getString("id"),
        estado = alerta.getString("estado"),
        creadaEn = alerta.getString("creadaEn"),
        expiraEn = alerta.getString("expiraEn"),
        latitud = if (alerta.isNull("latitud")) null else alerta.getDouble("latitud"),
        longitud = if (alerta.isNull("longitud")) null else alerta.getDouble("longitud"),
        respuesta = if (alerta.isNull("respuesta")) null else alerta.getString("respuesta"),
        destinatarios = if (alerta.isNull("destinatarios")) null else alerta.getInt("destinatarios"),
        aceptadas = if (alerta.isNull("aceptadas")) null else alerta.getInt("aceptadas")
    )

    private fun validar(respuesta: RespuestaApi): RespuestaApi {
        if (respuesta.exitosa) return respuesta
        val mensaje = respuesta.comoJson()?.optString("mensaje").orEmpty()
        throw ErrorComunitario(mensaje.ifBlank { contexto.getString(R.string.comunidad_error_servidor) }, respuesta.codigo)
    }

    private fun RespuestaApi.objeto(): JSONObject = comoJson() ?: respuestaInvalida()

    private fun respuestaInvalida(): Nothing = throw ErrorComunitario(contexto.getString(R.string.comunidad_error_servidor))

    private fun rutaAlerta(id: String) = "$ALERTAS/${UUID.fromString(id)}"

    private fun coordenadas(latitud: Double, longitud: Double) =
        JSONObject().put("latitud", latitud).put("longitud", longitud)

    private fun fechaEnMilisegundos(fecha: String): Long {
        val formato = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        formato.timeZone = TimeZone.getTimeZone("UTC")
        return formato.parse(fecha)?.time ?: respuestaInvalida()
    }

    companion object {
        private const val ALERTAS = "/api/comunidad/alertas"
        private const val PARTICIPACION = "/api/comunidad/participacion"

        fun obtener(contexto: Context) = RepositorioAlertasComunitarias(contexto.applicationContext)
    }
}
