package com.example.willaricuy.emergencia

import org.json.JSONArray
import org.json.JSONObject

object AlertaJson {
    private const val ID = "id"
    private const val CLAVE = "claveSolicitud"
    private const val TIPO = "tipo"
    private const val ESTADO = "estado"
    private const val RADIO = "radioM"
    private const val CREADA = "creadaEn"
    private const val EXPIRA = "expiraEn"
    private const val DESTINATARIOS = "destinatarios"
    private const val CONTACTO_ID = "contactoId"
    private const val NOMBRE = "nombre"
    private const val TELEFONO = "telefono"
    private const val CANAL = "canal"
    private const val NIVEL = "nivelUbicacion"
    private const val ESTADO_ENVIO = "estadoEnvio"

    fun aJson(alerta: Alerta): JSONObject {
        val destinatarios = JSONArray()
        alerta.destinatarios.forEach { destinatarios.put(destinatarioAJson(it)) }
        return JSONObject()
            .put(ID, alerta.id)
            .put(CLAVE, alerta.claveSolicitud)
            .put(TIPO, alerta.tipo.name)
            .put(ESTADO, alerta.estado.name)
            .put(RADIO, alerta.radioM)
            .put(CREADA, alerta.creadaEn)
            .put(EXPIRA, alerta.expiraEn)
            .put(DESTINATARIOS, destinatarios)
    }

    fun desdeJson(json: JSONObject): Alerta {
        val arreglo = json.optJSONArray(DESTINATARIOS) ?: JSONArray()
        val destinatarios = (0 until arreglo.length()).map { destinatarioDesdeJson(arreglo.getJSONObject(it)) }
        return Alerta(
            json.getString(ID),
            json.getString(CLAVE),
            valorEnum(json.optString(TIPO), TipoAlerta.EMERGENCIA),
            json.getInt(RADIO),
            json.getLong(CREADA),
            json.getLong(EXPIRA),
            valorEnum(json.optString(ESTADO), EstadoAlerta.FINALIZADA),
            destinatarios
        )
    }

    private fun destinatarioAJson(destinatario: DestinatarioAlerta): JSONObject = JSONObject()
        .put(CONTACTO_ID, destinatario.contactoId)
        .put(NOMBRE, destinatario.nombre)
        .put(TELEFONO, destinatario.telefono)
        .put(CANAL, destinatario.canal.name)
        .put(NIVEL, destinatario.nivelUbicacion.name)
        .put(ESTADO_ENVIO, destinatario.estadoEnvio.name)

    private fun destinatarioDesdeJson(json: JSONObject): DestinatarioAlerta = DestinatarioAlerta(
        json.getString(CONTACTO_ID),
        json.getString(NOMBRE),
        json.getString(TELEFONO),
        valorEnum(json.optString(CANAL), CanalEnvio.SMS),
        valorEnum(json.optString(NIVEL), NivelUbicacion.APROXIMADA),
        valorEnum(json.optString(ESTADO_ENVIO), EstadoEnvio.PENDIENTE)
    )

    private inline fun <reified T : Enum<T>> valorEnum(texto: String?, porDefecto: T): T =
        enumValues<T>().firstOrNull { it.name == texto } ?: porDefecto
}
