package com.example.willaricuy.emergencia.integracion

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.example.willaricuy.R
import com.example.willaricuy.VistaDiscreta

interface QuickEscape {
    fun mostrar()
    fun estaVisible(): Boolean
    fun volverSiEstaVisible(): Boolean
}

class QuickEscapeNavigator(actividad: AppCompatActivity) : QuickEscape {
    private val vistaDiscreta = VistaDiscreta(actividad)

    init {
        actividad.findViewById<Button>(R.id.botonOcultar).setOnClickListener { mostrar() }
    }

    override fun mostrar() = vistaDiscreta.mostrar()

    override fun estaVisible(): Boolean = vistaDiscreta.estaVisible()

    override fun volverSiEstaVisible(): Boolean = vistaDiscreta.volverSiEstaVisible()

    fun guardarEstado(salida: Bundle) = salida.putBoolean(CLAVE_PANTALLA_OCULTA, estaVisible())

    fun restaurarEstado(entrada: Bundle?) {
        if (entrada?.getBoolean(CLAVE_PANTALLA_OCULTA) == true) mostrar()
    }

    companion object {
        private const val CLAVE_PANTALLA_OCULTA = "pantallaOculta"
    }
}
