package com.example.willaricuy

import android.content.Intent
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

internal enum class PestanaPrincipal(val boton: Int, val pantalla: Class<out AppCompatActivity>) {
    INICIO(R.id.botonInicio, MainActivity::class.java),
    GUIA(R.id.botonGuia, ComunidadActivity::class.java),
    PERFIL(R.id.botonPerfil, ConfiguracionActivity::class.java)
}

// Cada pantalla marca su pestaña. Si una pantalla ya está abierta, volvemos a esa instancia.
internal fun AppCompatActivity.configurarNavegacionPrincipal(pestanaActual: PestanaPrincipal) {
    for (pestana in PestanaPrincipal.values()) {
        val boton = findViewById<TextView>(pestana.boton)
        boton.isSelected = pestana == pestanaActual
        boton.setOnClickListener {
            if (javaClass != pestana.pantalla) {
                val destino = Intent(this, pestana.pantalla)
                destino.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                startActivity(destino)
            }
        }
    }
}
