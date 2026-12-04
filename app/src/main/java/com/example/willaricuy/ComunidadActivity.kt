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
import androidx.core.content.ContextCompat

class ComunidadActivity : AppCompatActivity() {
    private lateinit var vistaDiscreta: VistaDiscreta

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_comunidad)

        vistaDiscreta = VistaDiscreta(this)

        // Encabezado y navegación
        findViewById<ImageButton>(R.id.botonVolver).apply {
            visibility = View.VISIBLE
            setOnClickListener { finish() }
        }
        findViewById<TextView>(R.id.tituloEncabezado).setText(R.string.comunidad)
        findViewById<Button>(R.id.botonOcultar).setOnClickListener { vistaDiscreta.mostrar() }
        findViewById<TextView>(R.id.botonInicio).setOnClickListener { finish() }
        findViewById<TextView>(R.id.botonPerfil).setOnClickListener {
            startActivity(Intent(this, ConfiguracionActivity::class.java))
        }
        findViewById<TextView>(R.id.botonInicio).setTextColor(ContextCompat.getColor(this, R.color.turquesa_oscuro))

        // 1. Botón Línea 100 (Marcación directa)
        findViewById<Button>(R.id.botonLlamarLinea100).setOnClickListener {
            val intentLlamada = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${RepositorioOrientacion.NUMERO_LINEA_100}"))
            startActivity(intentLlamada)
        }

        // 2. Chat Simulado
        findViewById<View>(R.id.cardChatSimulado).setOnClickListener {
            startActivity(Intent(this, ChatSimuladoActivity::class.java))
        }

        // 3. Secciones dinámicas en OrientacionActivity
        findViewById<View>(R.id.cardInformacion).setOnClickListener { abrirSeccion("INFO") }
        findViewById<View>(R.id.cardGuiaDenuncia).setOnClickListener { abrirSeccion("DENUNCIA") }
        findViewById<View>(R.id.cardFaq).setOnClickListener { abrirSeccion("FAQ") }
        findViewById<View>(R.id.cardDirectorio).setOnClickListener { abrirSeccion("DIRECTORIO") }
        findViewById<View>(R.id.cardCentrosDistrito).setOnClickListener { abrirSeccion("CENTROS") }

        // 4. Redirección Externa (Enlaces oficiales MIMP / Chat 100)
        findViewById<View>(R.id.cardRedireccionExterna).setOnClickListener {
            mostrarDialogoRedireccionExterna()
        }

        if (savedInstanceState?.getBoolean("pantallaOculta") == true) vistaDiscreta.mostrar()
    }

    private fun abrirSeccion(modo: String) {
        val intent = Intent(this, OrientacionActivity::class.java)
        intent.putExtra("MODO_ORIENTACION", modo)
        startActivity(intent)
    }

    private fun mostrarDialogoRedireccionExterna() {
        val opciones = arrayOf(
            "Chat 100 Oficial (Web MIMP)",
            "Portal Ministerio de la Mujer (MIMP)",
            "Llamar a Central Policial (105)"
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.opcion_externa)
            .setItems(opciones) { _, indice ->
                // Uso de WHEN para redirección externa
                when (indice) {
                    0 -> abrirNavegador(RepositorioOrientacion.URL_CHAT_100)
                    1 -> abrirNavegador(RepositorioOrientacion.URL_MIMP)
                    2 -> startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:105")))
                }
            }
            .setNegativeButton(R.string.cancelar, null)
            .show()
    }

    private fun abrirNavegador(url: String) {
        val intentWeb = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        startActivity(intentWeb)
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