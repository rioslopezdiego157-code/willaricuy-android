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
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.willaricuy.emergencia.Alerta
import com.example.willaricuy.emergencia.AlertaRepository
import com.example.willaricuy.emergencia.DestinatarioAlerta
import com.example.willaricuy.emergencia.EstadoAlerta
import com.example.willaricuy.emergencia.FabricaEmergencia
import com.example.willaricuy.emergencia.NivelUbicacion
import com.example.willaricuy.emergencia.TipoAlerta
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
    private var nombreDestino: String = ""
    private var segundosTranscurridos = 0
    private var alertaActivaActual: Alerta? = null
    private var alertaFinalizada = false
    private var pendienteAbrirMarcador = false

    private val manejadorCronometro = Handler(Looper.getMainLooper())
    private val tareaCronometro = object : Runnable {
        override fun run() {
            if (alertaFinalizada) return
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

    override fun onStart() {
        super.onStart()
        if (pendienteAbrirMarcador && numeroDestino.isNotBlank()) {
            pendienteAbrirMarcador = false
            llamadaHelper.abrirMarcador(numeroDestino)
        }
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
        val esNuevaDesdeMenu = intent.getBooleanExtra(EXTRA_ES_NUEVA, false)
        val tipoEsperado = if (modo == MODO_CONTACTO) TipoAlerta.CONTACTO else TipoAlerta.EMERGENCIA
        val existente = alertaRepository.obtenerActiva()?.takeIf { it.tipo == tipoEsperado && it.estaVigente() }

        val alertaEnCurso = existente ?: if (esNuevaDesdeMenu) {
            alertaRepository.obtenerActiva()?.takeIf { it.tipo == tipoEsperado && it.estaVigente() }
                ?: crearYRegistrarAlerta(tipoEsperado)
        } else {
            null
        }
        alertaActivaActual = alertaEnCurso
        alertaFinalizada = alertaEnCurso == null || alertaEnCurso.estado != EstadoAlerta.ACTIVA

        segundosTranscurridos = if (alertaEnCurso != null) {
            ((System.currentTimeMillis() - alertaEnCurso.creadaEn) / MILISEGUNDOS_POR_SEGUNDO)
                .toInt()
                .coerceAtLeast(0)
        } else {
            0
        }
        findViewById<TextView>(R.id.textoCronometro).text = formatearTiempo(segundosTranscurridos)

        configurarSegunModo()
        pendienteAbrirMarcador = esNuevaDesdeMenu && alertaEnCurso != null
        if (!alertaFinalizada) {
            manejadorCronometro.removeCallbacks(tareaCronometro)
            manejadorCronometro.postDelayed(tareaCronometro, MILISEGUNDOS_POR_SEGUNDO)
        }
    }

    private fun crearYRegistrarAlerta(tipo: TipoAlerta): Alerta {
        val fabrica = FabricaEmergencia.obtener(this)
        val contactos = fabrica.contactos().obtenerTodos()
        val nivel = NivelUbicacion.APROXIMADA
        val destinatarios = if (tipo == TipoAlerta.CONTACTO) {
            val idContacto = intent.getStringExtra(EXTRA_CONTACTO_ID).orEmpty()
            val nombre = intent.getStringExtra(EXTRA_CONTACTO_NOMBRE).orEmpty()
            val telefono = intent.getStringExtra(EXTRA_CONTACTO_TELEFONO).orEmpty()
            if (telefono.isNotBlank()) {
                listOf(
                    DestinatarioAlerta(
                        idContacto.ifBlank { telefono },
                        nombre.ifBlank { telefono },
                        telefono,
                        nivelUbicacion = nivel
                    )
                )
            } else {
                emptyList()
            }
        } else {
            contactos.map { contacto -> DestinatarioAlerta(contacto, nivel) }
        }
        return alertaRepository.crear(Alerta.nueva(tipo, destinatarios), null)
    }

    private fun initListeners() {
        findViewById<ImageButton>(R.id.botonVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.botonOcultar).setOnClickListener { quickEscape.mostrar() }
        findViewById<ImageButton>(R.id.botonColgar).setOnClickListener { accionBotonPrincipalInferior() }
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
        nombreDestino = getString(R.string.servicios_emergencia_titulo)
        numeroDestino = getString(R.string.numero_emergencia)
        findViewById<TextView>(R.id.textoNombreLlamada).text = nombreDestino
        findViewById<TextView>(R.id.textoSubtituloLlamada).setText(R.string.servicios_emergencia_subtitulo)
        findViewById<View>(R.id.contenedorNotaUbicacion).visibility = View.VISIBLE
        findViewById<View>(R.id.contenedorChecks).visibility = View.GONE

        findViewById<ImageButton>(R.id.botonAltavoz).setImageResource(R.drawable.ic_contactos)
        findViewById<TextView>(R.id.textoBotonAltavoz).setText(R.string.accion_ver_contactos)

        findViewById<ImageButton>(R.id.botonTercero).setImageResource(R.drawable.ic_telefono_blanco)
        findViewById<TextView>(R.id.textoBotonTercero).setText(R.string.accion_volver_marcar)

        findViewById<ImageView>(R.id.iconoAvatar).visibility = View.VISIBLE
        findViewById<TextView>(R.id.textoInicialAvatar).visibility = View.GONE
    }

    private fun configurarModoContacto() {
        nombreDestino = intent.getStringExtra(EXTRA_CONTACTO_NOMBRE) ?: getString(R.string.opcion_contactar_confianza)
        numeroDestino = intent.getStringExtra(EXTRA_CONTACTO_TELEFONO) ?: ""
        findViewById<TextView>(R.id.textoNombreLlamada).text = nombreDestino
        findViewById<TextView>(R.id.textoSubtituloLlamada).text = numeroDestino
        findViewById<View>(R.id.contenedorNotaUbicacion).visibility = View.GONE
        findViewById<View>(R.id.contenedorChecks).visibility = View.VISIBLE
        findViewById<View>(R.id.anilloAvatar).setBackgroundResource(R.drawable.anillo_avatar_azul)
        findViewById<View>(R.id.circuloAvatar).setBackgroundResource(R.drawable.fondo_circulo_azul)
        findViewById<ImageView>(R.id.iconoAvatar).visibility = View.GONE
        findViewById<TextView>(R.id.textoInicialAvatar).apply {
            visibility = View.VISIBLE
            text = nombreDestino.take(1).uppercase()
        }

        findViewById<ImageButton>(R.id.botonAltavoz).setImageResource(R.drawable.ic_mensaje)
        findViewById<TextView>(R.id.textoBotonAltavoz).setText(R.string.mensaje_boton)

        findViewById<ImageButton>(R.id.botonTercero).setImageResource(R.drawable.ic_telefono_blanco)
        findViewById<TextView>(R.id.textoBotonTercero).setText(R.string.accion_volver_marcar)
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

    private fun accionBotonPrincipalInferior() {
        val alerta = alertaActivaActual ?: alertaRepository.obtenerActiva()?.takeIf { it.estaVigente() }
        if (alertaFinalizada || alerta == null) {
            reactivarContacto()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.confirmar_finalizar_titulo)
            .setMessage(R.string.confirmar_finalizar_mensaje)
            .setPositiveButton(R.string.si_finalizar) { _, _ -> confirmarFinalizacion() }
            .setNegativeButton(R.string.seguir_aqui, null)
            .show()
    }

    private fun confirmarFinalizacion() {
        alertaFinalizada = true
        manejadorCronometro.removeCallbacks(tareaCronometro)
        val alerta = alertaActivaActual ?: alertaRepository.obtenerActiva()
        if (alerta != null && alerta.estado == EstadoAlerta.ACTIVA) {
            alertaRepository.terminar(alerta, EstadoAlerta.FINALIZADA)
        }
        alertaActivaActual = null
        findViewById<TextView>(R.id.textoEstadoLlamada).setText(R.string.alerta_finalizada_estado)
        findViewById<TextView>(R.id.textoBotonColgar).setText(R.string.volver_a_contactar)
        findViewById<ImageButton>(R.id.botonColgar).setBackgroundResource(R.drawable.fondo_circulo_turquesa)
    }

    private fun reactivarContacto() {
        val tipoEsperado = if (modo == MODO_CONTACTO) TipoAlerta.CONTACTO else TipoAlerta.EMERGENCIA
        val nuevaAlerta = crearYRegistrarAlerta(tipoEsperado)
        alertaActivaActual = nuevaAlerta
        alertaFinalizada = false
        segundosTranscurridos = 0
        findViewById<TextView>(R.id.textoCronometro).text = formatearTiempo(segundosTranscurridos)
        findViewById<TextView>(R.id.textoEstadoLlamada).setText(R.string.llamando)
        findViewById<TextView>(R.id.textoBotonColgar).setText(R.string.finalizar_alerta_salir)
        findViewById<ImageButton>(R.id.botonColgar).setBackgroundResource(R.drawable.fondo_colgar)
        manejadorCronometro.removeCallbacks(tareaCronometro)
        manejadorCronometro.postDelayed(tareaCronometro, MILISEGUNDOS_POR_SEGUNDO)
        volverAMarcar()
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
        const val EXTRA_CONTACTO_ID = "extraContactoId"
        const val EXTRA_CONTACTO_NOMBRE = "extraContactoNombre"
        const val EXTRA_CONTACTO_TELEFONO = "extraContactoTelefono"
        const val EXTRA_ES_NUEVA = "extraEsAlertaNueva"
        const val MODO_EMERGENCIA = "EMERGENCIA"
        const val MODO_CONTACTO = "CONTACTO"
        private const val SEGUNDOS_POR_MINUTO = 60
        private const val MILISEGUNDOS_POR_SEGUNDO = 1000L
    }
}