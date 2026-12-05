package com.example.willaricuy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.willaricuy.contactos.ContactoRepository
import com.example.willaricuy.emergencia.Alerta
import com.example.willaricuy.emergencia.AlertaRepository
import com.example.willaricuy.emergencia.DestinatarioAlerta
import com.example.willaricuy.emergencia.FabricaEmergencia
import com.example.willaricuy.emergencia.TipoAlerta
import com.example.willaricuy.emergencia.integracion.QuickEscapeNavigator
import com.example.willaricuy.emergencia.util.UbicacionHelper

// Menú principal del Módulo 2 (Emergencia y Contactos): reúne las 4 acciones silenciosas.
class EmergenciaMenuActivity : AppCompatActivity() {
    private lateinit var quickEscape: QuickEscapeNavigator
    private lateinit var contactoRepository: ContactoRepository
    private lateinit var alertaRepository: AlertaRepository
    private lateinit var ubicacionHelper: UbicacionHelper

    private val solicitudPermisoUbicacion = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> iniciarLlamadaEmergencia() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_emergencia_menu)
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
        findViewById<TextView>(R.id.tituloEncabezado).setText(R.string.titulo_menu_emergencia)
        findViewById<View>(R.id.botonVolver).visibility = View.VISIBLE
    }

    private fun initListeners() {
        findViewById<View>(R.id.botonVolver).setOnClickListener { finish() }
        findViewById<View>(R.id.tarjetaLlamarEmergencias).setOnClickListener { pedirPermisoYLlamarEmergencias() }
        findViewById<View>(R.id.tarjetaCompartirUbicacion).setOnClickListener {
            startActivity(Intent(this, CompartirUbicacionActivity::class.java))
        }
        findViewById<View>(R.id.tarjetaContactarConfianza).setOnClickListener { contactarPersonaDeConfianza() }
        findViewById<View>(R.id.tarjetaAlertaComunitaria).setOnClickListener { activarAlertaComunitaria() }
    }

    // Esta pantalla no muestra listas; se conserva el método por el patrón initUi() del curso.
    private fun initRecyclerView() = Unit

    private fun pedirPermisoYLlamarEmergencias() {
        val concedido = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (concedido) iniciarLlamadaEmergencia()
        else solicitudPermisoUbicacion.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    private fun iniciarLlamadaEmergencia() {
        val contactos = contactoRepository.obtenerTodos()
        val nivel = ubicacionHelper.nivelDisponible()
        val destinatarios = contactos.map { DestinatarioAlerta(it, nivel) }
        val alerta = Alerta.nueva(TipoAlerta.EMERGENCIA, destinatarios)
        alertaRepository.crear(alerta, null)
        startActivity(Intent(this, LlamadaEmergenciaActivity::class.java).apply {
            putExtra(LlamadaEmergenciaActivity.EXTRA_MODO, LlamadaEmergenciaActivity.MODO_EMERGENCIA)
            putExtra(LlamadaEmergenciaActivity.EXTRA_ES_NUEVA, true)
        })
    }

    private fun contactarPersonaDeConfianza() {
        val prioritario = contactoRepository.obtenerPrioritario()
        if (prioritario == null) {
            mostrarDialogoSinContactos()
            return
        }
        val nivel = ubicacionHelper.nivelDisponible()
        val alerta = Alerta.nueva(TipoAlerta.CONTACTO, listOf(DestinatarioAlerta(prioritario, nivel)))
        alertaRepository.crear(alerta, null)
        startActivity(Intent(this, LlamadaEmergenciaActivity::class.java).apply {
            putExtra(LlamadaEmergenciaActivity.EXTRA_MODO, LlamadaEmergenciaActivity.MODO_CONTACTO)
            putExtra(LlamadaEmergenciaActivity.EXTRA_CONTACTO_NOMBRE, prioritario.nombre)
            putExtra(LlamadaEmergenciaActivity.EXTRA_CONTACTO_TELEFONO, prioritario.telefono)
            putExtra(LlamadaEmergenciaActivity.EXTRA_ES_NUEVA, true)
        })
    }

    private fun activarAlertaComunitaria() {
        val alerta = Alerta.nueva(TipoAlerta.COMUNITARIA)
        alertaRepository.crear(alerta, null)
        val fabrica = FabricaEmergencia.obtener(this)
        val abierto = fabrica.alertaComunitariaNavigator.abrirMapaRadar(this, alerta)
        if (!abierto) {
            AlertDialog.Builder(this)
                .setTitle(R.string.alerta_comunitaria_titulo)
                .setMessage(R.string.alerta_comunitaria_registrada)
                .setPositiveButton(R.string.aceptar, null)
                .show()
        }
    }

    private fun mostrarDialogoSinContactos() {
        AlertDialog.Builder(this)
            .setTitle(R.string.sin_contactos_titulo)
            .setMessage(R.string.sin_contactos_mensaje)
            .setPositiveButton(R.string.agregar_contacto_btn) { _, _ ->
                startActivity(Intent(this, ContactosEmergenciaActivity::class.java))
            }
            .setNegativeButton(R.string.cancelar, null)
            .show()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        quickEscape.guardarEstado(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Se conserva este manejo de Atrás para seguir el ejemplo del curso.")
    override fun onBackPressed() {
        if (!quickEscape.volverSiEstaVisible()) super.onBackPressed()
    }
}
