package com.example.willaricuy

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class FaqActivity : AppCompatActivity() {
    private lateinit var vistaDiscreta: VistaDiscreta

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_faq)

        vistaDiscreta = VistaDiscreta(this)

        findViewById<ImageButton>(R.id.botonVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.botonOcultar).setOnClickListener { vistaDiscreta.mostrar() }

        val tarjetas = listOf<View>(
            findViewById(R.id.cardFaq1),
            findViewById(R.id.cardFaq2),
            findViewById(R.id.cardFaq3),
            findViewById(R.id.cardFaq4)
        )
        val titulos = listOf<TextView>(
            findViewById(R.id.tituloFaq1),
            findViewById(R.id.tituloFaq2),
            findViewById(R.id.tituloFaq3),
            findViewById(R.id.tituloFaq4)
        )
        val respuestas = listOf<TextView>(
            findViewById(R.id.respuestaFaq1),
            findViewById(R.id.respuestaFaq2),
            findViewById(R.id.respuestaFaq3),
            findViewById(R.id.respuestaFaq4)
        )
        val iconos = listOf<TextView>(
            findViewById(R.id.iconoFaq1),
            findViewById(R.id.iconoFaq2),
            findViewById(R.id.iconoFaq3),
            findViewById(R.id.iconoFaq4)
        )

        // Cargamos dinámicamente las preguntas y respuestas desde RepositorioOrientacion
        val listaFaqs = RepositorioOrientacion.obtenerPreguntasFrecuentes()

        for (i in tarjetas.indices) {
            if (i < listaFaqs.size) {
                titulos[i].text = listaFaqs[i].getTitulo()
                respuestas[i].text = listaFaqs[i].getDescripcion()
            }

            tarjetas[i].setOnClickListener {
                val estaOculta = respuestas[i].visibility == View.GONE
                if (estaOculta) {
                    respuestas[i].visibility = View.VISIBLE
                    iconos[i].text = "−"
                } else {
                    respuestas[i].visibility = View.GONE
                    iconos[i].text = "+"
                }
            }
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