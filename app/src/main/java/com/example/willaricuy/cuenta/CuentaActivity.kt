package com.example.willaricuy.cuenta

import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.content.Intent
import android.text.method.PasswordTransformationMethod
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.willaricuy.R
import com.example.willaricuy.VistaDiscreta
import com.example.willaricuy.emergencia.util.EjecutorTareas

class CuentaActivity : AppCompatActivity() {
    private lateinit var vista: VistaDiscreta
    private lateinit var repo: CuentaRepository
    private var ocupado = false
    private var completado = false
    private var modo = REGISTRO

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContentView(R.layout.activity_cuenta)
        vista = VistaDiscreta(this)
        repo = CuentaRepository(applicationContext)
        modo = intent.getStringExtra("modo") ?: REGISTRO
        val usuario = SesionManager.obtener(this).cuenta()?.usuario
        if (modo == PERFIL && usuario == null) { finish(); return }
        findViewById<TextView>(R.id.tituloEncabezado).text = when(modo) {
            REGISTRO -> "Crear cuenta"
            PERFIL -> "Editar perfil"
            else -> "Iniciar sesión"
        }
        findViewById<ImageButton>(R.id.botonVolver).apply {
            visibility = View.VISIBLE
            setOnClickListener { if (!ocupado) finish() }
        }
        findViewById<Button>(R.id.botonOcultar).setOnClickListener {
            limpiarClaves()
            ocultarError()
            vista.mostrar()
        }
        findViewById<View>(R.id.cuentaAlias).visibility = if (modo == LOGIN) View.GONE else View.VISIBLE
        findViewById<View>(R.id.cuentaClaveFila).visibility = if (modo == PERFIL) View.GONE else View.VISIBLE
        findViewById<View>(R.id.cuentaClaveAyuda).visibility = if (modo == REGISTRO) View.VISIBLE else View.GONE
        findViewById<View>(R.id.cuentaConfirmarFila).visibility = if (modo == REGISTRO) View.VISIBLE else View.GONE
        findViewById<View>(R.id.cuentaRespaldo).visibility = if (modo == REGISTRO) View.VISIBLE else View.GONE
        configurarOjo(R.id.cuentaClave, R.id.cuentaMostrarClave)
        configurarOjo(R.id.cuentaConfirmar, R.id.cuentaMostrarConfirmar)
        val correo = findViewById<EditText>(R.id.cuentaCorreo)
        if (modo == PERFIL) {
            findViewById<EditText>(R.id.cuentaAlias).setText(usuario!!.alias)
            correo.setText(usuario!!.correo)
            correo.isEnabled = false
        }
        val alternar = findViewById<Button>(R.id.cuentaAlternar)
        alternar.visibility = if (modo == PERFIL) View.GONE else View.VISIBLE
        alternar.text = if (modo == LOGIN) "Crear una cuenta" else "Ya tengo una cuenta"
        alternar.setOnClickListener {
            if (!ocupado) {
                startActivity(Intent(this, CuentaActivity::class.java).putExtra("modo", if (modo == LOGIN) REGISTRO else LOGIN)
                    .putExtra(EXTRA_CONFIGURACION_INICIAL, intent.getBooleanExtra(EXTRA_CONFIGURACION_INICIAL, false)))
                finish()
            }
        }
        findViewById<Button>(R.id.cuentaAceptar).apply {
            text = textoAccion()
            setOnClickListener { if (completado) finish() else enviar() }
        }
        if (savedInstanceState?.getBoolean("pantallaOculta") == true) vista.mostrar()
    }

    private fun enviar() {
        if (ocupado || completado) return
        ocultarError()
        fun texto(id: Int) = findViewById<EditText>(id).text.toString()
        val alias = texto(R.id.cuentaAlias).trim()
        val correo = texto(R.id.cuentaCorreo).trim()
        val clave = texto(R.id.cuentaClave)
        val respaldo = findViewById<CheckBox>(R.id.cuentaRespaldo).isChecked
        if (modo != LOGIN && alias.length !in 2..40) {
            errorCampo(R.id.cuentaAlias, "El alias debe tener entre 2 y 40 caracteres."); return
        }
        if (modo != PERFIL && !android.util.Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            errorCampo(R.id.cuentaCorreo, "Ingresa un correo electrónico válido."); return
        }
        if (modo != PERFIL && clave.length !in 10..128) {
            errorCampo(R.id.cuentaClave, getString(R.string.cuenta_clave_longitud)); return
        }
        if (modo == REGISTRO && clave != texto(R.id.cuentaConfirmar)) {
            errorCampo(R.id.cuentaConfirmar, "Las contraseñas no coinciden."); return
        }
        ocultarClaves()
        cambiarOcupado(true)
        EjecutorTareas.enSegundoPlano({
            when(modo) {
                REGISTRO -> { repo.registrar(alias, correo, clave, respaldo); if (respaldo && !intent.getBooleanExtra(EXTRA_CONFIGURACION_INICIAL, false)) runCatching { repo.respaldar() }.isSuccess else true }
                LOGIN -> { repo.ingresar(correo, clave); true }
                else -> { repo.editar(alias); true }
            }
        }) { resultado ->
            if (isFinishing || isDestroyed) return@enSegundoPlano
            cambiarOcupado(false)
            resultado.onSuccess { completo ->
                completado = true
                limpiarClaves()
                if (!completo) mensaje("Cuenta creada. El respaldo falló; puedes reintentarlo desde Perfil.")
                // Si se activó Ocultar durante la petición, no revelar otra pantalla.
                if (vista.estaVisible()) {
                    findViewById<Button>(R.id.cuentaAceptar).setText(R.string.cuenta_continuar)
                    findViewById<Button>(R.id.cuentaAlternar).isEnabled = false
                } else finish()
            }.onFailure {
                // Ante un error normal, conservar lo escrito para corregir o reintentar.
                // Si se activó Ocultar, las contraseñas ya fueron eliminadas.
                mostrarError(it.message ?: "No se pudo completar la operación.")
            }
        }
    }

    private fun textoAccion() = when (modo) { REGISTRO -> "Registrarme"; PERFIL -> "Guardar"; else -> "Ingresar" }

    private fun cambiarOcupado(valor: Boolean) {
        ocupado = valor
        findViewById<Button>(R.id.cuentaAceptar).apply {
            isEnabled = !valor
            text = if (valor) getString(R.string.cuenta_procesando) else textoAccion()
        }
        findViewById<Button>(R.id.cuentaAlternar).isEnabled = !valor
        for (id in intArrayOf(R.id.cuentaAlias, R.id.cuentaClave, R.id.cuentaConfirmar,
            R.id.cuentaRespaldo, R.id.cuentaMostrarClave, R.id.cuentaMostrarConfirmar)) {
            findViewById<View>(id).isEnabled = !valor
        }
        findViewById<View>(R.id.cuentaCorreo).isEnabled = !valor && modo != PERFIL
    }

    private fun configurarOjo(campoId: Int, botonId: Int) {
        val campo = findViewById<EditText>(campoId)
        val boton = findViewById<ImageButton>(botonId)
        boton.setOnClickListener {
            cambiarVisibilidad(campo, boton, campo.transformationMethod is PasswordTransformationMethod)
        }
        cambiarVisibilidad(campo, boton, false)
    }

    private fun cambiarVisibilidad(campo: EditText, boton: ImageButton, visible: Boolean) {
        val inicio = campo.selectionStart.coerceIn(0, campo.text.length)
        val fin = campo.selectionEnd.coerceIn(0, campo.text.length)
        campo.transformationMethod = if (visible) null else PasswordTransformationMethod.getInstance()
        campo.setSelection(inicio, fin)
        boton.setImageResource(if (visible) R.drawable.ic_cuenta_ojo_cerrado else R.drawable.ic_cuenta_ojo)
        boton.contentDescription = getString(if (visible) R.string.cuenta_ocultar_clave else R.string.cuenta_mostrar_clave)
    }

    private fun ocultarClaves() {
        cambiarVisibilidad(findViewById(R.id.cuentaClave), findViewById(R.id.cuentaMostrarClave), false)
        cambiarVisibilidad(findViewById(R.id.cuentaConfirmar), findViewById(R.id.cuentaMostrarConfirmar), false)
    }

    private fun limpiarClaves() {
        ocultarClaves()
        findViewById<EditText>(R.id.cuentaClave).text.clear()
        findViewById<EditText>(R.id.cuentaConfirmar).text.clear()
        findViewById<EditText>(R.id.cuentaClave).error = null
        findViewById<EditText>(R.id.cuentaConfirmar).error = null
    }

    private fun errorCampo(id: Int, error: String) {
        findViewById<EditText>(id).apply { this.error = error; requestFocus() }
        mostrarError(error)
    }

    private fun mostrarError(error: String) {
        if (vista.estaVisible()) return
        findViewById<TextView>(R.id.cuentaError).apply {
            text = error
            visibility = View.VISIBLE
        }
    }

    private fun ocultarError() {
        findViewById<TextView>(R.id.cuentaError).apply { text = ""; visibility = View.GONE }
    }

    override fun onStop() {
        ocultarClaves()
        super.onStop()
    }

    private fun mensaje(texto: String) { if (!vista.estaVisible()) Toast.makeText(this, texto, Toast.LENGTH_LONG).show() }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("pantallaOculta", vista.estaVisible())
        super.onSaveInstanceState(outState)
    }
    @Deprecated("Compatibilidad con el proyecto")
    override fun onBackPressed() { if (!vista.volverSiEstaVisible() && !ocupado) super.onBackPressed() }

    companion object {
        const val EXTRA_CONFIGURACION_INICIAL = "configuracionInicial"
        const val REGISTRO = "registro"
        const val LOGIN = "login"
        const val PERFIL = "perfil"
    }
}

