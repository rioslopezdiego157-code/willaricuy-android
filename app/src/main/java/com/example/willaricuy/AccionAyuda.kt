package com.example.willaricuy

import android.content.Context

// INTERFAZ: Define el contrato de acción que deben cumplir los recursos interactivos.
interface AccionAyuda {
    fun ejecutarAccion(contexto: Context)
    fun obtenerResumen(): String
}

// CLASE ABSTRACTA: Molde base con encapsulamiento (protected/private) y constructores.
abstract class RecursoOrientacion(
    val id: Int,
    protected var tituloRecurso: String,
    protected var descripcionRecurso: String
) {
    // Constructor secundario (sobrecarga de constructores)
    constructor(id: Int, titulo: String) : this(id, titulo, "Información de apoyo disponible.")

    // Encapsulamiento: getters públicos controlados
    fun getTitulo(): String = tituloRecurso
    fun getDescripcion(): String = descripcionRecurso

    // Método abstracto obligatorio para las subclases
    abstract fun obtenerCategoria(): String
}