package com.example.willaricuy

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class ChatSimuladoActivity : AppCompatActivity() {
    private lateinit var vistaDiscreta: VistaDiscreta
    private lateinit var contenedorMensajes: LinearLayout
    private lateinit var scrollChat: ScrollView
    private lateinit var inputMensaje: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat_simulado)

        vistaDiscreta = VistaDiscreta(this)
        contenedorMensajes = findViewById(R.id.contenedorMensajes)
        scrollChat = findViewById(R.id.scrollChat)
        inputMensaje = findViewById(R.id.inputMensajeChat)

        findViewById<ImageButton>(R.id.botonVolver).apply {
            visibility = View.VISIBLE
            setOnClickListener { finish() }
        }
        findViewById<TextView>(R.id.tituloEncabezado).setText(R.string.opcion_chat)
        findViewById<Button>(R.id.botonOcultar).setOnClickListener { vistaDiscreta.mostrar() }

        // Mensaje inicial del asistente
        agregarBurbuja("Hola, soy el asistente virtual de Willaricuy. Tu conversación no se guarda.\n\nEscribe tu duda o elige una opción:\n1. Emergencia\n2. Cómo denunciar\n3. Centros por distrito\n4. Apoyo legal/psicológico", esUsuario = false)

        findViewById<Button>(R.id.botonEnviarChat).setOnClickListener {
            val texto = inputMensaje.text.toString().trim()
            if (texto.isNotEmpty()) {
                procesarMensaje(texto)
                inputMensaje.text.clear()
            }
        }

        findViewById<Button>(R.id.chipPeligro).setOnClickListener { procesarMensaje("1") }
        findViewById<Button>(R.id.chipDenuncia).setOnClickListener { procesarMensaje("2") }
        findViewById<Button>(R.id.chipCentros).setOnClickListener { procesarMensaje("3") }

        if (savedInstanceState?.getBoolean("pantallaOculta") == true) vistaDiscreta.mostrar()
    }

    private fun procesarMensaje(textoUsuario: String) {
        agregarBurbuja(textoUsuario, esUsuario = true)
        val respuestaBot = RepositorioOrientacion.generarRespuestaChat(textoUsuario)
        agregarBurbuja(respuestaBot, esUsuario = false)
    }

    private fun agregarBurbuja(texto: String, esUsuario: Boolean) {
        val burbuja = TextView(this).apply {
            this.text = texto
            textSize = 14f
            setTextColor(ContextCompat.getColor(this@ChatSimuladoActivity, R.color.texto))
            setPadding(32, 24, 32, 24)
            setBackgroundResource(if (esUsuario) R.drawable.fondo_comunidad else R.drawable.fondo_fila)
            elevation = 2f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 18
                gravity = if (esUsuario) Gravity.END else Gravity.START
                if (esUsuario) marginStart = 80 else marginEnd = 80
            }
        }
        contenedorMensajes.addView(burbuja)
        scrollChat.post { scrollChat.fullScroll(View.FOCUS_DOWN) }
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