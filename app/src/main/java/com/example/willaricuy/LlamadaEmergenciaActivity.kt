package com.example.willaricuy

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.willaricuy.emergencia.AlertaRepository
import com.example.willaricuy.emergencia.EstadoAlerta
import com.example.willaricuy.emergencia.FabricaEmergencia
import com.example.willaricuy.emergencia.integracion.QuickEscapeNavigator
import com.example.willaricuy.emergencia.util.LlamadaHelper
import java.util.Locale

// Panel de respaldo activo durante la llamada: MODO_EMERGENCIA (105) o MODO_CONTACTO.
class LlamadaEmergenciaActivity : AppCompatActivity() {
    private lateinit var quickEscape: QuickEscapeNavigator
    private lateinit var llamadaHelper: LlamadaHelper
    private lateinit var alertaRepository: AlertaRepository
    private lateinit var modo: String
    private var numeroDestino: String = ""
    private var segundosTranscurridos = 0
    private val manejadorCronometro = Handler(Looper.getMainLooper())

    private val tareaCronometro = object : Runnable {
        override fun run() {
            segundosTranscurridos++
            findViewById<TextView>(R.id.textoCronometro).text = formatearTiempo(segundosTranscurridos)
            manejadorCronometro.postDelayed(this, MILISEGUNDOS_POR_SEGUNDO)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_llamada_emergencia)
        initUi()
        quickEscape.restaurarEstado(savedInstanceState)
    }

    private fun initUi() {
        initVariables()
        initListeners()
        initRecyclerView()
    }

    private fun initVariables() {
        val fabrica = FabricaEmergencia.obtener(this)
        alertaRepository = fabrica.alertas()
        quickEscape = QuickEscapeNavigator(this)
        llamadaHelper = LlamadaHelper(this)
        modo = intent.getStringExtra(EXTRA_MODO) ?: MODO_EMERGENCIA
        configurarSegunModo()
        manejadorCronometro.post(tareaCronometro)
    }

    private fun initListeners() {
        findViewById<ImageButton>(R.id.botonVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.botonOcultar).setOnClickListener { quickEscape.mostrar() }
        findViewById<ImageButton>(R.id.botonColgar).setOnClickListener { finalizarAlertaYSalir() }
        findViewById<ImageButton>(R.id.botonSilenciar).setOnClickListener { abrirUbicacionCompartida() }
        findViewById<ImageButton>(R.id.botonAltavoz).setOnClickListener { accionBotonSegundo() }
        findViewById<ImageButton>(R.id.botonTercero).setOnClickListener { volverAMarcar() }
    }

    // Esta pantalla no usa listas; se conserva el método por el patrón initUi() del curso.
    private fun initRecyclerView() = Unit

    private fun configurarSegunModo() {
        when (modo) {
            MODO_EMERGENCIA -> configurarModoEmergencia()
            MODO_CONTACTO -> configurarModoContacto()
        }
    }

    private fun configurarModoEmergencia() {
        numeroDestino = getString(R.string.numero_emergencia)
        findViewById<TextView>(R.id.textoNombreLlamada).setText(R.string.servicios_emergencia_titulo)
        findViewById<TextView>(R.id.textoSubtituloLlamada).setText(R.string.servicios_emergencia_subtitulo)
        findViewById<View>(R.id.contenedorNotaUbicacion).visibility = View.VISIBLE
        findViewById<View>(R.id.contenedorChecks).visibility = View.GONE

        findViewById<ImageButton>(R.id.botonAltavoz).setImageResource(R.drawable.ic_contactos)
        findViewById<TextView>(R.id.textoBotonAltavoz).setText(R.string.accion_ver_contactos)

        findViewById<ImageButton>(R.id.botonTercero).setImageResource(R.drawable.ic_telefono_blanco)
        findViewById<TextView>(R.id.textoBotonTercero).setText(R.string.accion_volver_marcar)

        findViewById<ImageView>(R.id.iconoAvatar).visibility = View.VISIBLE
        findViewById<TextView>(R.id.textoInicialAvatar).visibility = View.GONE
        llamadaHelper.abrirMarcador(numeroDestino)
    }

    private fun configurarModoContacto() {
        val nombre = intent.getStringExtra(EXTRA_CONTACTO_NOMBRE) ?: getString(R.string.opcion_contactar_confianza)
        numeroDestino = intent.getStringExtra(EXTRA_CONTACTO_TELEFONO) ?: ""
        findViewById<TextView>(R.id.textoNombreLlamada).text = nombre
        findViewById<TextView>(R.id.textoSubtituloLlamada).text = numeroDestino
        findViewById<View>(R.id.contenedorNotaUbicacion).visibility = View.GONE
        findViewById<View>(R.id.contenedorChecks).visibility = View.VISIBLE
        findViewById<View>(R.id.anilloAvatar).setBackgroundResource(R.drawable.anillo_avatar_azul)
        findViewById<View>(R.id.circuloAvatar).setBackgroundResource(R.drawable.fondo_circulo_azul)
        findViewById<ImageView>(R.id.iconoAvatar).visibility = View.GONE
        findViewById<TextView>(R.id.textoInicialAvatar).apply {
            visibility = View.VISIBLE
            text = nombre.take(1).uppercase()
        }

        findViewById<ImageButton>(R.id.botonAltavoz).setImageResource(R.drawable.ic_mensaje)
        findViewById<TextView>(R.id.textoBotonAltavoz).setText(R.string.mensaje_boton)

        findViewById<ImageButton>(R.id.botonTercero).setImageResource(R.drawable.ic_telefono_blanco)
        findViewById<TextView>(R.id.textoBotonTercero).setText(R.string.accion_volver_marcar)

        if (numeroDestino.isNotBlank()) llamadaHelper.abrirMarcador(numeroDestino)
    }

    private fun abrirUbicacionCompartida() {
        startActivity(Intent(this, CompartirUbicacionActivity::class.java))
    }

    private fun accionBotonSegundo() {
        when (modo) {
            MODO_EMERGENCIA -> startActivity(Intent(this, ContactosEmergenciaActivity::class.java))
            MODO_CONTACTO -> {
                if (numeroDestino.isNotBlank()) {
                    llamadaHelper.abrirMensaje(numeroDestino, getString(R.string.texto_sms_emergencia, ""))
                }
            }
        }
    }

    private fun volverAMarcar() {
        if (numeroDestino.isNotBlank()) llamadaHelper.abrirMarcador(numeroDestino)
    }

    private fun finalizarAlertaYSalir() {
        alertaRepository.obtenerActiva()?.let { alerta ->
            alertaRepository.terminar(alerta, EstadoAlerta.FINALIZADA)
        }
        finish()
    }

    private fun formatearTiempo(segundos: Int): String {
        val minutos = segundos / SEGUNDOS_POR_MINUTO
        val restantes = segundos % SEGUNDOS_POR_MINUTO
        return String.format(Locale.US, "%02d:%02d", minutos, restantes)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        quickEscape.guardarEstado(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        manejadorCronometro.removeCallbacks(tareaCronometro)
        super.onDestroy()
    }

    @Deprecated("Se conserva este manejo de Atrás para seguir el ejemplo del curso.")
    override fun onBackPressed() {
        if (!quickEscape.volverSiEstaVisible()) super.onBackPressed()
    }

    companion object {
        const val EXTRA_MODO = "extraModoLlamada"
        const val EXTRA_CONTACTO_NOMBRE = "extraContactoNombre"
        const val EXTRA_CONTACTO_TELEFONO = "extraContactoTelefono"
        const val MODO_EMERGENCIA = "EMERGENCIA"
        const val MODO_CONTACTO = "CONTACTO"
        private const val SEGUNDOS_POR_MINUTO = 60
        private const val MILISEGUNDOS_POR_SEGUNDO = 1000L
    }
}