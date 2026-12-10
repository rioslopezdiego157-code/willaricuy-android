package com.example.willaricuy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.willaricuy.contactos.ContactoRepository
import com.example.willaricuy.emergencia.Alerta
import com.example.willaricuy.emergencia.AlertaRepository
import com.example.willaricuy.emergencia.DestinatarioAdapter
import com.example.willaricuy.emergencia.DestinatarioAlerta
import com.example.willaricuy.emergencia.EstadoAlerta
import com.example.willaricuy.emergencia.FabricaEmergencia
import com.example.willaricuy.emergencia.PosicionUbicacion
import com.example.willaricuy.emergencia.TipoAlerta
import com.example.willaricuy.emergencia.integracion.QuickEscapeNavigator
import com.example.willaricuy.emergencia.util.MotivoFalloUbicacion
import com.example.willaricuy.emergencia.util.UbicacionHelper
import com.example.willaricuy.emergencia.util.UbicacionListener
import java.util.Locale

// Compartir ubicación en tiempo real hasta 24h, con estado por contacto y opción de detener.
class CompartirUbicacionActivity : AppCompatActivity(), UbicacionListener {
    private lateinit var quickEscape: QuickEscapeNavigator
    private lateinit var contactoRepository: ContactoRepository
    private lateinit var alertaRepository: AlertaRepository
    private lateinit var ubicacionHelper: UbicacionHelper
    private lateinit var listaDestinatarios: RecyclerView
    private lateinit var adapter: DestinatarioAdapter
    private var alertaActual: Alerta? = null
    private var segundosTranscurridos = 0

    private var comparticionActiva = false
    private val manejadorCronometro = Handler(Looper.getMainLooper())

    private val tareaCronometro = object : Runnable {
        override fun run() {
            segundosTranscurridos++
            findViewById<TextView>(R.id.textoCronometroUbicacion).text = formatearTiempo(segundosTranscurridos)
            manejadorCronometro.postDelayed(this, MILISEGUNDOS_POR_SEGUNDO)
        }
    }

    private val solicitudPermisoUbicacion = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido -> if (concedido) iniciarUbicacion() else mostrarSinPermiso() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_compartir_ubicacion)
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
        contactoRepository = fabrica.contactos()
        alertaRepository = fabrica.alertas()
        ubicacionHelper = UbicacionHelper(this)
        quickEscape = QuickEscapeNavigator(this)
        listaDestinatarios = findViewById(R.id.listaDestinatarios)
        findViewById<TextView>(R.id.tituloEncabezado).setText(R.string.titulo_compartir_ubicacion)
        findViewById<View>(R.id.botonVolver).visibility = View.VISIBLE
    }

    private fun initListeners() {
        findViewById<View>(R.id.botonVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.botonDetenerComparticion).setOnClickListener { detenerComparticion() }
    }

    private fun initRecyclerView() {
        adapter = DestinatarioAdapter()
        listaDestinatarios.layoutManager = LinearLayoutManager(this)
        listaDestinatarios.adapter = adapter
        iniciarComparticion()
    }

    override fun onResume() {
        super.onResume()
        if (!comparticionActiva && alertaActual == null && contactoRepository.obtenerTodos().isNotEmpty()) {
            iniciarComparticion()
        }
    }

    private fun iniciarComparticion() {
        if (!FabricaEmergencia.obtener(this).privacidadProvider.compartirUbicacionContactos()) {
            comparticionActiva = false
            findViewById<TextView>(R.id.textoEstadoVivo).text = "Ubicación desactivada en privacidad"
            findViewById<TextView>(R.id.textoVigenciaUbicacion).text = "Habilita compartir ubicación desde Perfil para continuar."
            findViewById<Button>(R.id.botonDetenerComparticion).isEnabled = false
            return
        }
        findViewById<Button>(R.id.botonDetenerComparticion).isEnabled = true
        val contactos = contactoRepository.obtenerTodos()
        val textoSinContactos = findViewById<View>(R.id.textoSinContactos)
        val boton = findViewById<Button>(R.id.botonDetenerComparticion)
        val textoVivo = findViewById<TextView>(R.id.textoEstadoVivo)
        val textoVigencia = findViewById<TextView>(R.id.textoVigenciaUbicacion)

        if (contactos.isEmpty()) {
            comparticionActiva = false
            alertaActual = null
            textoSinContactos.visibility = View.VISIBLE
            listaDestinatarios.visibility = View.GONE
            findViewById<View>(R.id.textoEstadoGps).visibility = View.GONE
            textoVivo.setText(R.string.ubicacion_detenida_titulo)
            textoVivo.setTextColor(ContextCompat.getColor(this, R.color.texto_secundario))
            textoVigencia.setText(R.string.sin_contactos_para_compartir)
            boton.setText(R.string.agregar_contacto_btn)
            adapter.marcarDetenida(false)
            adapter.actualizar(emptyList())
            return
        }

        comparticionActiva = true
        segundosTranscurridos = 0
        textoSinContactos.visibility = View.GONE
        listaDestinatarios.visibility = View.VISIBLE
        crearOReusarAlerta()
        adapter.marcarDetenida(false)
        adapter.actualizar(alertaActual?.destinatarios.orEmpty())

        textoVivo.setText(R.string.en_vivo)
        textoVivo.setTextColor(ContextCompat.getColor(this, R.color.coral_oscuro))
        textoVigencia.setText(R.string.vigencia_ubicacion)
        boton.setText(R.string.detener_comparticion)
        manejadorCronometro.removeCallbacks(tareaCronometro)
        manejadorCronometro.post(tareaCronometro)
        solicitarUbicacion()
    }

    private fun crearOReusarAlerta() {
        val activa = alertaRepository.obtenerActiva()
        alertaActual = if (activa != null && activa.tipo == TipoAlerta.UBICACION) {
            activa
        } else {
            val nivel = ubicacionHelper.nivelDisponible()
            val destinatarios = contactoRepository.obtenerTodos().map { DestinatarioAlerta(it, nivel) }
            alertaRepository.crear(Alerta.nueva(TipoAlerta.UBICACION, destinatarios), null)
        }
    }

    private fun solicitarUbicacion() {
        val concedido = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (concedido) iniciarUbicacion() else solicitudPermisoUbicacion.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    private fun iniciarUbicacion() {
        findViewById<View>(R.id.textoEstadoGps).visibility = View.VISIBLE
        ubicacionHelper.iniciar(this)
    }

    override fun alRecibirPosicion(posicion: PosicionUbicacion) {
        if (!comparticionActiva) return
        if (!FabricaEmergencia.obtener(this).privacidadProvider.compartirUbicacionContactos()) {
            detenerComparticion()
            return
        }
        val alerta = alertaActual ?: return
        findViewById<View>(R.id.textoEstadoGps).visibility = View.GONE
        alertaRepository.enviarPosicion(alerta, posicion)
        adapter.actualizar(alertaRepository.actualizarEstadosEnvio(alerta))
    }

    override fun alFallar(motivo: MotivoFalloUbicacion) {
        when (motivo) {
            MotivoFalloUbicacion.SIN_PERMISO -> mostrarSinPermiso()
            MotivoFalloUbicacion.SIN_PROVEEDOR, MotivoFalloUbicacion.ERROR -> mostrarSinPermiso()
        }
    }

    private fun mostrarSinPermiso() {
        findViewById<TextView>(R.id.textoEstadoGps).apply {
            visibility = View.VISIBLE
            setText(R.string.sin_permiso_ubicacion)
        }
    }

    private fun detenerComparticion() {
        if (contactoRepository.obtenerTodos().isEmpty()) {
            startActivity(Intent(this, ContactosEmergenciaActivity::class.java))
            return
        }

        val boton = findViewById<Button>(R.id.botonDetenerComparticion)
        val textoVivo = findViewById<TextView>(R.id.textoEstadoVivo)
        val textoVigencia = findViewById<TextView>(R.id.textoVigenciaUbicacion)

        if (comparticionActiva) {
            comparticionActiva = false
            alertaActual?.let { alertaRepository.terminar(it, EstadoAlerta.CANCELADA) }
            adapter.marcarDetenida(true)
            ubicacionHelper.detener()
            manejadorCronometro.removeCallbacks(tareaCronometro)

            textoVivo.setText(R.string.ubicacion_detenida_titulo)
            textoVivo.setTextColor(ContextCompat.getColor(this, R.color.texto_secundario))
            textoVigencia.setText(R.string.ubicacion_detenida_aviso)
            boton.setText(R.string.compartir_nuevamente)
        } else {
            iniciarComparticion()
        }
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
        ubicacionHelper.detener()
        manejadorCronometro.removeCallbacks(tareaCronometro)
        super.onDestroy()
    }

    @Deprecated("Se conserva este manejo de Atrás para seguir el ejemplo del curso.")
    override fun onBackPressed() {
        if (!quickEscape.volverSiEstaVisible()) super.onBackPressed()
    }

    companion object {
        private const val SEGUNDOS_POR_MINUTO = 60
        private const val MILISEGUNDOS_POR_SEGUNDO = 1000L
    }
}
