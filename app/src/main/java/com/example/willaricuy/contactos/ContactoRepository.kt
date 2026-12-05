package com.example.willaricuy.contactos

interface ContactoRepository {
    fun obtenerTodos(): List<ContactoEmergencia>
    fun agregar(contacto: ContactoEmergencia)
    fun actualizar(contacto: ContactoEmergencia)
    fun eliminar(id: String)
    fun alternarFavorito(id: String)
    fun obtenerPrioritario(): ContactoEmergencia?
    fun sincronizarContactosSiAutorizado(usuarioId: String, token: String): ResultadoSincronizacion
}
