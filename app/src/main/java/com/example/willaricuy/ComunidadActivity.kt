package com.example.willaricuy

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class ComunidadActivity : AppCompatActivity() {
    private lateinit var vistaDiscreta: VistaDiscreta

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_comunidad)

        vistaDiscreta = VistaDiscreta(this)

        findViewById<ImageButton>(R.id.botonVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.botonOcultar).setOnClickListener { vistaDiscreta.mostrar() }

        // 1. Tarjeta INFORMACIÓN -> Abre la pantalla InformacionActivity con las 4 opciones
        findViewById<View>(R.id.cardInformacion).setOnClickListener {
            startActivity(Intent(this, InformacionActivity::class.java))
        }

        // 2. Tarjeta FORO -> Abre el Chat Simulado / Comunidad anónima
        findViewById<View>(R.id.cardForo).setOnClickListener {
            startActivity(Intent(this, ChatSimuladoActivity::class.java))
        }

        // 3. Tarjeta DENUNCIAR -> Abre la pantalla dedicada DenunciarActivity
        findViewById<View>(R.id.cardDenunciar).setOnClickListener {
            startActivity(Intent(this, DenunciarActivity::class.java))
        }

        if (savedInstanceState?.getBoolean("pantallaOculta") == true) vistaDiscreta.mostrar()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("pantallaOculta", vistaDiscreta.estaVisible())
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Conservado para compatibilidad con MainActivity")
    override fun onBackPressed() {
        if (!vistaDiscreta.volverSiEstaVisible()) super.onBackPressed()
    }
}