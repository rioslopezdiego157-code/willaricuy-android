package com.example.willaricuy

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.willaricuy.alertas.ErrorComunitario
import com.example.willaricuy.alertas.InstalacionComunitaria
import com.example.willaricuy.alertas.NotificacionesComunitarias
import com.example.willaricuy.alertas.RepositorioAlertasComunitarias
import com.example.willaricuy.alertas.UbicacionComunitaria
import com.example.willaricuy.emergencia.integracion.QuickEscapeNavigator
import com.example.willaricuy.emergencia.util.EjecutorTareas

class ParticipacionComunitariaActivity : AppCompatActivity() {
    private lateinit var quickEscape: QuickEscapeNavigator
    private lateinit var instalacion: InstalacionComunitaria
    private lateinit var ubicacion: UbicacionComunitaria
    private var buscandoUbicacion = false
    private var enviando = false

    private val permisoUbicacion = registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido && !quickEscape.estaVisible()) activar()
        else if (!concedido) mostrarMensaje(R.string.comunidad_ubicacion_permisos)
    }

    private val permisoAvisos = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        registrarAvisos()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContentView(R.layout.activity_participacion_comunitaria)
        instalacion = InstalacionComunitaria(this)
        ubicacion = UbicacionComunitaria(this)
        quickEscape = QuickEscapeNavigator(this)
        quickEscape.restaurarEstado(savedInstanceState)

        findViewById<TextView>(R.id.tituloEncabezado).setText(R.string.comunidad_participacion_titulo)
        findViewById<View>(R.id.botonVolver).apply {
            visibility = View.VISIBLE
            setOnClickListener { finish() }
        }
        findViewById<View>(R.id.botonOcultar).setOnClickListener {
            cancelarBusqueda()
            quickEscape.mostrar()
        }
        findViewById<View>(R.id.botonActivarParticipacion).setOnClickListener { confirmarActivacion() }
        findViewById<View>(R.id.botonDesactivarParticipacion).setOnClickListener { cambiarParticipacion(false) }
        findViewById<View>(R.id.botonActivarAvisos).setOnClickListener { pedirPermisoAvisos() }
    }

    override fun onResume() {
        super.onResume()
        actualizarPantalla()
    }

    private fun confirmarActivacion() {
        if (BuildConfig.API_COMUNITARIA_URL.isBlank()) {
            mostrarMensaje(R.string.comunidad_sin_servidor)
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.comunidad_activar_participacion)
            .setMessage(R.string.comunidad_participacion_explicacion)
            .setNegativeButton(R.string.cancelar, null)
            .setPositiveButton(R.string.aceptar) { _, _ ->
                if (ubicacion.tienePermiso()) activar()
                else permisoUbicacion.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            .show()
    }

    private fun activar() {
        buscandoUbicacion = true
        actualizarPantalla()
        ubicacion.obtener { posicion ->
            buscandoUbicacion = false
            if (posicion == null) {
                actualizarPantalla()
                mostrarMensaje(R.string.comunidad_ubicacion_no_disponible)
            } else {
                cambiarParticipacion(true, posicion.latitud, posicion.longitud)
            }
        }
    }

    private fun cambiarParticipacion(activa: Boolean, latitud: Double = 0.0, longitud: Double = 0.0) {
        enviando = true
        actualizarPantalla()
        val repositorio = RepositorioAlertasComunitarias.obtener(this)
        EjecutorTareas.enSegundoPlano({ repositorio.cambiarParticipacion(activa, latitud, longitud) }) { resultado ->
            enviando = false
            if (isFinishing || isDestroyed) return@enSegundoPlano
            actualizarPantalla()
            if (quickEscape.estaVisible()) return@enSegundoPlano
            resultado.onSuccess {
                if (activa && NotificacionesComunitarias.permitidas(this)) registrarAvisos(mostrarResultado = false)
            }.onFailure { error ->
                val mensaje = (error as? ErrorComunitario)?.message ?: getString(R.string.comunidad_error_servidor)
                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun pedirPermisoAvisos() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permisoAvisos.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            registrarAvisos()
        }
    }

    private fun registrarAvisos(mostrarResultado: Boolean = true) {
        NotificacionesComunitarias.registrarSiCorresponde(this) { registrados ->
            if (mostrarResultado && !isFinishing && !isDestroyed && !quickEscape.estaVisible()) {
                val mensaje = if (registrados) R.string.comunidad_avisos_listos else R.string.comunidad_avisos_no_disponibles
                mostrarMensaje(mensaje)
            }
        }
    }

    private fun actualizarPantalla() {
        val vigente = instalacion.participacionVigente()
        val ocupado = buscandoUbicacion || enviando
        findViewById<TextView>(R.id.textoEstadoParticipacion).setText(when {
            buscandoUbicacion -> R.string.comunidad_buscando_ubicacion
            enviando -> R.string.comunidad_guardando_participacion
            vigente -> R.string.comunidad_participacion_activa
            else -> R.string.comunidad_participacion_inactiva
        })
        findViewById<Button>(R.id.botonActivarParticipacion).apply {
            isEnabled = !ocupado
            setText(if (vigente) R.string.comunidad_actualizar_participacion else R.string.comunidad_activar_participacion)
        }
        findViewById<View>(R.id.botonDesactivarParticipacion).apply {
            visibility = if (vigente) View.VISIBLE else View.GONE
            isEnabled = !ocupado
        }
        findViewById<View>(R.id.botonActivarAvisos).apply {
            visibility = if (vigente && NotificacionesComunitarias.configuradas(context)) View.VISIBLE else View.GONE
            isEnabled = !ocupado
        }
    }

    private fun mostrarMensaje(recurso: Int) = Toast.makeText(this, recurso, Toast.LENGTH_LONG).show()

    private fun cancelarBusqueda() {
        ubicacion.cancelar()
        buscandoUbicacion = false
        actualizarPantalla()
    }

    override fun onStop() {
        super.onStop()
        if (buscandoUbicacion) cancelarBusqueda()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        quickEscape.guardarEstado(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Se conserva para cerrar primero la vista discreta.")
    override fun onBackPressed() {
        if (!quickEscape.volverSiEstaVisible()) super.onBackPressed()
    }
}
