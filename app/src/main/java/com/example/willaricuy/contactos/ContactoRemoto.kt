package com.example.willaricuy.contactos

import com.example.willaricuy.emergencia.red.ApiClient
import org.json.JSONArray
import org.json.JSONObject

interface ContactoRemoto {
    fun respaldar(usuarioId: String, token: String, contactos: List<ContactoEmergencia>): Boolean
}

class ContactoRemotoApi(private val api: ApiClient) : ContactoRemoto {
    override fun respaldar(usuarioId: String, token: String, contactos: List<ContactoEmergencia>): Boolean {
        val arreglo = JSONArray()
        contactos.forEach { arreglo.put(ContactoJson.aJson(it)) }
        val cuerpo = JSONObject().put("usuarioId", usuarioId).put("contactos", arreglo)
        return api.post(RUTA_RESPALDO, cuerpo, token).exitosa
    }

    companion object {
        private const val RUTA_RESPALDO = "/v1/contactos/respaldo"
    }
}
