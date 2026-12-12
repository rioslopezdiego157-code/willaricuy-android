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
// import androidx.core.content.ContextCompat

class ComunidadActivity : AppCompatActivity() {
    private lateinit var vistaDiscreta: VistaDiscreta

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_comunidad)

        vistaDiscreta = VistaDiscreta(this)

        findViewById<ImageButton>(R.id.botonVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.botonOcultar).setOnClickListener { vistaDiscreta.mostrar() }

        // 1. Tarjeta INFORMACIÓN -> Despliega tus sub-pantallas de orientación y centros
        findViewById<View>(R.id.cardInformacion).setOnClickListener {
            mostrarMenuInformacion()
        }

        // 2. Tarjeta FORO -> Abre el Chat Simulado / Comunidad anónima
        findViewById<View>(R.id.cardForo).setOnClickListener {
            startActivity(Intent(this, ChatSimuladoActivity::class.java))
        }

        // 3. Tarjeta DENUNCIAR -> Guía de denuncia o redirección al Portal oficial del Estado
        findViewById<View>(R.id.cardDenunciar).setOnClickListener {
            mostrarMenuDenunciar()
        }

        if (savedInstanceState?.getBoolean("pantallaOculta") == true) vistaDiscreta.mostrar()
    }

    private fun mostrarMenuInformacion() {
        val opciones = arrayOf(
            "Información sobre violencia",
            "Preguntas frecuentes (FAQ)",
            "Directorio profesional",
            "Centros por distrito (sin GPS)",
            "Llamar gratis a la Línea 100"
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.tarjeta_info_titulo)
            .setItems(opciones) { _, indice ->
                when (indice) {
                    0 -> abrirSeccion("INFO")
                    1 -> abrirSeccion("FAQ")
                    2 -> abrirSeccion("DIRECTORIO")
                    3 -> abrirSeccion("CENTROS")
                    4 -> startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${RepositorioOrientacion.NUMERO_LINEA_100}")))
                }
            }
            .setNegativeButton(R.string.cancelar, null)
            .show()
    }

    private fun mostrarMenuDenunciar() {
        val opciones = arrayOf(
            "Ver guía paso a paso para denunciar",
            "Abrir Chat 100 Oficial (Web MIMP)",
            "Ir al Portal oficial del Estado (MIMP)",
            "Llamar a Central Policial (105)"
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.tarjeta_denunciar_titulo)
            .setItems(opciones) { _, indice ->
                when (indice) {
                    0 -> abrirSeccion("DENUNCIA")
                    1 -> startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RepositorioOrientacion.URL_CHAT_100)))
                    2 -> startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RepositorioOrientacion.URL_MIMP)))
                    3 -> startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:105")))
                }
            }
            .setNegativeButton(R.string.cancelar, null)
            .show()
    }

    private fun abrirSeccion(modo: String) {
        val intent = Intent(this, OrientacionActivity::class.java)
        intent.putExtra("MODO_ORIENTACION", modo)
        startActivity(intent)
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