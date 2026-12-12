package com.example.willaricuy

import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat

class AyudaProfesionalActivity : AppCompatActivity() {
    private lateinit var vistaDiscreta: VistaDiscreta
    private lateinit var contenedorProfesionales: LinearLayout
    private var categoriaSeleccionada: String = "Todos"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ayuda_profesional)

        vistaDiscreta = VistaDiscreta(this)
        contenedorProfesionales = findViewById(R.id.contenedorProfesionales)

        findViewById<ImageButton>(R.id.botonVolver).setOnClickListener { finish() }
        findViewById<ImageButton>(R.id.botonOcultar).setOnClickListener { vistaDiscreta.mostrar() }

        val chips = listOf(
            Pair(findViewById<TextView>(R.id.chipTodos), "Todos"),
            Pair(findViewById<TextView>(R.id.chipPsicologia), "Psicología"),
            Pair(findViewById<TextView>(R.id.chipLegal), "Asesoría legal"),
            Pair(findViewById<TextView>(R.id.chipSocial), "Trabajo social")
        )

        for (par in chips) {
            par.first.setOnClickListener {
                categoriaSeleccionada = par.second
                actualizarEstilosChips(chips)
                cargarProfesionales()
            }
        }

        if (savedInstanceState?.getBoolean("pantallaOculta") == true) vistaDiscreta.mostrar()
        cargarProfesionales()
    }

    private fun actualizarEstilosChips(chips: List<Pair<TextView, String>>) {
        for (par in chips) {
            val activo = par.second == categoriaSeleccionada
            par.first.setBackgroundResource(
                if (activo) R.drawable.chip_turquesa_activo else R.drawable.chip_blanco_inactivo
            )
            par.first.setTextColor(
                ContextCompat.getColor(this, if (activo) R.color.blanco else R.color.texto)
            )
        }
    }

    private fun cargarProfesionales() {
        contenedorProfesionales.removeAllViews()
        val filtrados = RepositorioOrientacion.filtrarProfesionalesPorCategoria(categoriaSeleccionada)

        for (prof in filtrados) {
            contenedorProfesionales.addView(crearTarjetaProfesional(prof))
        }
    }

    private fun crearTarjetaProfesional(prof: ProfesionalAyuda): View {
        val fuenteNunito = ResourcesCompat.getFont(this, R.font.nunito_extrabold)
        val fuenteInterBold = ResourcesCompat.getFont(this, R.font.inter_bold)

        val tarjeta = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.fondo_pildora_faq)
            elevation = 3f
            setPadding(42, 40, 42, 40)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 32 }
        }

        // Fila superior: Avatar circular con inicial + Nombre + Especialidad
        val filaSuperior = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val fondoAvatar = when (prof.colorAvatar) {
            "AZUL" -> R.drawable.circulo_azul
            "SALVIA" -> R.drawable.circulo_salvia
            else -> R.drawable.circulo_coral
        }

        val avatar = TextView(this).apply {
            text = prof.inicialAvatar
            textSize = 20f
            typeface = fuenteNunito ?: Typeface.DEFAULT_BOLD
            setTextColor(ContextCompat.getColor(this@AyudaProfesionalActivity, R.color.blanco))
            gravity = Gravity.CENTER
            setBackgroundResource(fondoAvatar)
            layoutParams = LinearLayout.LayoutParams(126, 126)
        }

        val columnaTexto = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 32
            }
        }

        val tvNombre = TextView(this).apply {
            text = prof.getTitulo()
            textSize = 16f
            typeface = fuenteNunito ?: Typeface.DEFAULT_BOLD
            setTextColor(ContextCompat.getColor(this@AyudaProfesionalActivity, R.color.texto))
        }

        val tvEspecialidad = TextView(this).apply {
            text = prof.especialidad
            textSize = 13f
            setTextColor(ContextCompat.getColor(this@AyudaProfesionalActivity, R.color.texto_secundario))
            setPadding(0, 6, 0, 0)
        }

        columnaTexto.addView(tvNombre)
        columnaTexto.addView(tvEspecialidad)
        filaSuperior.addView(avatar)
        filaSuperior.addView(columnaTexto)

        // Fila intermedia: Estado de disponibilidad + Píldora de categoría
        val filaEstado = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 28; bottomMargin = 26 }
        }

        val colorEstado = if (prof.disponibleAhora) R.color.turquesa_oscuro else R.color.texto_secundario
        val tvEstado = TextView(this).apply {
            text = "● ${prof.estadoDisponibilidad}"
            textSize = 12f
            typeface = fuenteInterBold ?: Typeface.DEFAULT_BOLD
            setTextColor(ContextCompat.getColor(this@AyudaProfesionalActivity, colorEstado))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val emojiCategoria = when (prof.categoria) {
            "Psicología" -> "🧠"
            "Asesoría legal" -> "⚖️"
            else -> "🤝"
        }

        val badgeCategoria = TextView(this).apply {
            text = "$emojiCategoria ${prof.categoria}"
            textSize = 11f
            typeface = fuenteInterBold ?: Typeface.DEFAULT_BOLD
            setTextColor(ContextCompat.getColor(this@AyudaProfesionalActivity, R.color.texto_secundario))
            setBackgroundResource(R.drawable.etiqueta_beige)
            setPadding(24, 10, 24, 10)
        }

        filaEstado.addView(tvEstado)
        filaEstado.addView(badgeCategoria)

        // Botón turquesa "💬 Contactar"
        val botonContactar = Button(this).apply {
            text = getString(R.string.btn_contactar_prof)
            textSize = 14f
            isAllCaps = false
            typeface = fuenteInterBold ?: Typeface.DEFAULT_BOLD
            setTextColor(ContextCompat.getColor(this@AyudaProfesionalActivity, R.color.blanco))
            setBackgroundResource(R.drawable.chip_turquesa_activo)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                118
            )
            setOnClickListener {
                mostrarOpcionesContacto(prof)
            }
        }

        tarjeta.addView(filaSuperior)
        tarjeta.addView(filaEstado)
        tarjeta.addView(botonContactar)

        return tarjeta
    }

    private fun mostrarOpcionesContacto(prof: ProfesionalAyuda) {
        val opciones = arrayOf(
            "Iniciar chat confidencial simulado",
            "Llamar directamente (${prof.telefonoContacto})"
        )
        AlertDialog.Builder(this)
            .setTitle(prof.getTitulo())
            .setItems(opciones) { _, indice ->
                if (indice == 0) {
                    startActivity(Intent(this, ChatSimuladoActivity::class.java))
                } else {
                    startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${prof.telefonoContacto}")))
                }
            }
            .setNegativeButton(R.string.cancelar, null)
            .show()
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