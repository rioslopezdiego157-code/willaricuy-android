package com.example.willaricuy.contactos

import org.json.JSONObject

object ContactoJson {
    private const val ID = "id"
    private const val NOMBRE = "nombre"
    private const val TELEFONO = "telefono"
    private const val FAVORITO = "esFavorito"

    fun aJson(contacto: ContactoEmergencia): JSONObject = JSONObject()
        .put(ID, contacto.id)
        .put(NOMBRE, contacto.nombre)
        .put(TELEFONO, contacto.telefono)
        .put(FAVORITO, contacto.esFavorito)

    fun desdeJson(json: JSONObject): ContactoEmergencia = ContactoEmergencia(
        json.getString(ID),
        json.getString(NOMBRE),
        json.getString(TELEFONO),
        json.optBoolean(FAVORITO, false)
    )
}
