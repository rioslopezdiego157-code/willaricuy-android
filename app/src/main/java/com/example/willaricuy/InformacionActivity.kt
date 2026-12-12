package com.example.willaricuy

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity

class InformacionActivity : AppCompatActivity() {
    private lateinit var vistaDiscreta: VistaDiscreta

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_informacion)

        vistaDiscreta = VistaDiscreta(this)

        findViewById<ImageButton>(R.id.botonVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.botonOcultar).setOnClickListener { vistaDiscreta.mostrar() }

        // 1. Ayuda profesional -> Abre la nueva pantalla AyudaProfesionalActivity
        findViewById<View>(R.id.cardAyudaProfesional).setOnClickListener {
            startActivity(Intent(this, AyudaProfesionalActivity::class.java))
        }

        // 2. Cómo denunciar -> Abre la nueva pantalla ComoDenunciarActivity
        findViewById<View>(R.id.cardComoDenunciar).setOnClickListener {
            startActivity(Intent(this, ComoDenunciarActivity::class.java))
        }

        // 3. Línea 100 -> Abre la pantalla dedicada Linea100Activity
        findViewById<View>(R.id.cardLinea100).setOnClickListener {
            startActivity(Intent(this, Linea100Activity::class.java))
        }

        // 4. Preguntas frecuentes -> Abre la pantalla dedicada FaqActivity
        findViewById<View>(R.id.cardPreguntasFrecuentes).setOnClickListener {
            startActivity(Intent(this, FaqActivity::class.java))
        }

        if (savedInstanceState?.getBoolean("pantallaOculta") == true) vistaDiscreta.mostrar()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("pantallaOculta", vistaDiscreta.estaVisible())
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Conservado para compatibilidad")
    override fun onBackPressed() {
        if (!vistaDiscreta.volverSiEstaVisible()) super.onBackPressed()
    }
}