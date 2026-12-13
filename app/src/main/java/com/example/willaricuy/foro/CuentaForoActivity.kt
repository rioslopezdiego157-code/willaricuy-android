package com.example.willaricuy.foro

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.willaricuy.ConfiguracionActivity
import com.example.willaricuy.R
import com.example.willaricuy.cuenta.CuentaActivity
import com.example.willaricuy.cuenta.SesionManager

// Entrada de compatibilidad desde el foro: no administra una segunda cuenta.
class CuentaForoActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val destino = if (SesionManager.obtener(this).cuenta() == null) {
            Intent(this, CuentaActivity::class.java).putExtra("modo", CuentaActivity.LOGIN)
        } else Intent(this, ConfiguracionActivity::class.java)
        startActivity(destino)
        finish()
    }
}

internal fun AppCompatActivity.configurarTituloForo(titulo: Int) {
    findViewById<TextView>(R.id.tituloEncabezado).setText(titulo)
    findViewById<View>(R.id.botonOcultar).visibility = View.GONE
    findViewById<ImageButton>(R.id.botonVolver).apply {
        visibility = View.VISIBLE
        contentDescription = getString(R.string.foro_volver)
        setOnClickListener { finish() }
    }
}

internal fun Throwable.mensajeForo(actividad: AppCompatActivity): String =
    if (this is ErrorForo) message.orEmpty() else actividad.getString(R.string.foro_error_servidor)
