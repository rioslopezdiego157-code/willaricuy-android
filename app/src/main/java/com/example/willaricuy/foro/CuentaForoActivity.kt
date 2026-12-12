package com.example.willaricuy.foro

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.willaricuy.R

class CuentaForoActivity : AppCompatActivity() {
    private val foro by lazy { ForoComunitario(this) }
    private val tareas = TareasForo(this)
    private lateinit var estado: TextView
    private lateinit var acciones: List<Button>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cuenta_foro)
        configurarTituloForo(R.string.foro_cuenta_titulo)
        estado = findViewById(R.id.foroCuentaEstado)
        val entrar = findViewById<Button>(R.id.foroIniciarSesion)
        val registrar = findViewById<Button>(R.id.foroRegistrar)
        val salir = findViewById<Button>(R.id.foroCerrarSesion)
        acciones = listOf(entrar, registrar, salir)
        entrar.setOnClickListener { autenticar(registro = false) }
        registrar.setOnClickListener { autenticar(registro = true) }
        salir.setOnClickListener { ejecutar { foro.cerrarSesion() } }

        if (foro.usuario == null) {
            salir.visibility = View.GONE
        } else {
            findViewById<View>(R.id.foroFormularioCuenta).visibility = View.GONE
            findViewById<TextView>(R.id.foroCuentaInfo).text = getString(R.string.foro_cuenta_actual, foro.usuario)
        }
    }

    private fun autenticar(registro: Boolean) {
        val usuario = findViewById<EditText>(R.id.foroCuentaUsuario)
        val clave = findViewById<EditText>(R.id.foroCuentaClave)
        val nombre = usuario.text.toString().trim()
        val contrasena = clave.text.toString()
        if (nombre.isBlank() || contrasena.isBlank()) {
            mostrarEstado(getString(R.string.foro_cuenta_ayuda))
            return
        }
        ejecutar { foro.autenticar(nombre, contrasena, registro) }
    }

    private fun ejecutar(operacion: () -> Unit) {
        acciones.forEach { it.isEnabled = false }
        mostrarEstado(getString(R.string.foro_cargando))
        tareas.ejecutar(operacion) { resultado ->
            acciones.forEach { it.isEnabled = true }
            resultado.onSuccess {
                setResult(RESULT_OK)
                finish()
            }.onFailure { mostrarEstado(it.mensajeForo(this)) }
        }
    }

    private fun mostrarEstado(mensaje: String) {
        estado.text = mensaje
        estado.visibility = View.VISIBLE
    }

    override fun onDestroy() {
        tareas.cerrar()
        super.onDestroy()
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
