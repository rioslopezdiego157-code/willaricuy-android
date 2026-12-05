package com.example.willaricuy.emergencia

import android.content.Context
import com.example.willaricuy.contactos.ContactoEmergencia
import com.example.willaricuy.contactos.ContactoJson
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

class EmergenciaPreferences(contexto: Context) {
    private val preferencias = contexto.applicationContext
        .getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    fun obtenerContactos(): List<ContactoEmergencia> =
        leerLista(CLAVE_CONTACTOS) { ContactoJson.desdeJson(it) }

    fun guardarContactos(contactos: List<ContactoEmergencia>) =
        guardarLista(CLAVE_CONTACTOS, contactos.map { ContactoJson.aJson(it) })

    fun obtenerHistorial(): List<Alerta> =
        leerLista(CLAVE_HISTORIAL) { AlertaJson.desdeJson(it) }

    fun guardarHistorial(alertas: List<Alerta>) =
        guardarLista(CLAVE_HISTORIAL, alertas.take(MAXIMO_HISTORIAL).map { AlertaJson.aJson(it) })

    fun borrarHistorial() = preferencias.edit().remove(CLAVE_HISTORIAL).apply()

    fun obtenerAlertaActiva(): Alerta? {
        val texto = preferencias.getString(CLAVE_ALERTA_ACTIVA, null) ?: return null
        return try {
            AlertaJson.desdeJson(JSONObject(texto))
        } catch (e: Exception) {
            null
        }
    }

    fun guardarAlertaActiva(alerta: Alerta?) {
        val editor = preferencias.edit()
        if (alerta == null) editor.remove(CLAVE_ALERTA_ACTIVA)
        else editor.putString(CLAVE_ALERTA_ACTIVA, AlertaJson.aJson(alerta).toString())
        editor.apply()
    }

    fun obtenerIdentificadorLocal(): String {
        val existente = preferencias.getString(CLAVE_IDENTIFICADOR, null)
        if (!existente.isNullOrBlank()) return existente
        val nuevo = sha256(UUID.randomUUID().toString())
        preferencias.edit().putString(CLAVE_IDENTIFICADOR, nuevo).apply()
        return nuevo
    }

    private fun <T> leerLista(clave: String, convertir: (JSONObject) -> T): List<T> {
        val texto = preferencias.getString(clave, null) ?: return emptyList()
        return try {
            val arreglo = JSONArray(texto)
            (0 until arreglo.length()).mapNotNull {
                try {
                    convertir(arreglo.getJSONObject(it))
                } catch (e: Exception) {
                    null
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun guardarLista(clave: String, elementos: List<JSONObject>) {
        val arreglo = JSONArray()
        elementos.forEach { arreglo.put(it) }
        preferencias.edit().putString(clave, arreglo.toString()).apply()
    }

    private fun sha256(texto: String): String = MessageDigest.getInstance("SHA-256")
        .digest(texto.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

    companion object {
        private const val ARCHIVO = "emergenciaWillaricuy"
        private const val CLAVE_CONTACTOS = "contactos"
        private const val CLAVE_HISTORIAL = "historialAlertas"
        private const val CLAVE_ALERTA_ACTIVA = "alertaActiva"
        private const val CLAVE_IDENTIFICADOR = "identificadorLocal"
        private const val MAXIMO_HISTORIAL = 50
    }
}
