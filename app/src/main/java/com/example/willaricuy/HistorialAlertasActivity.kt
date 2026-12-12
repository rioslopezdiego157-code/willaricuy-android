package com.example.willaricuy

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.willaricuy.emergencia.Alerta
import com.example.willaricuy.emergencia.AlertaRepository
import com.example.willaricuy.emergencia.FabricaEmergencia
import com.example.willaricuy.emergencia.HistorialAdapter
import com.example.willaricuy.emergencia.integracion.QuickEscapeNavigator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Historial local de alertas emitidas y ubicaciones compartidas (sin denuncias judiciales).
class HistorialAlertasActivity : AppCompatActivity() {
    private lateinit var quickEscape: QuickEscapeNavigator
    private lateinit var alertaRepository: AlertaRepository
    private lateinit var listaHistorial: RecyclerView
    private lateinit var adapter: HistorialAdapter
    private lateinit var textoHistorialVacio: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_historial_alertas)
        initUi()
        quickEscape.restaurarEstado(savedInstanceState)
    }

    private fun initUi() {
        initVariables()
        initListeners()
        initRecyclerView()
    }

    private fun initVariables() {
        alertaRepository = FabricaEmergencia.obtener(this).alertas()
        quickEscape = QuickEscapeNavigator(this)
        listaHistorial = findViewById(R.id.listaHistorial)
        textoHistorialVacio = findViewById(R.id.textoHistorialVacio)
        findViewById<TextView>(R.id.tituloEncabezado).setText(R.string.titulo_historial)
        findViewById<View>(R.id.botonVolver).visibility = View.VISIBLE
    }

    private fun initListeners() {
        findViewById<View>(R.id.botonVolver).setOnClickListener { finish() }
    }

    private fun initRecyclerView() {
        adapter = HistorialAdapter { alerta -> mostrarDetalle(alerta) }
        listaHistorial.layoutManager = LinearLayoutManager(this)
        listaHistorial.adapter = adapter
        actualizarLista()
    }

    private fun actualizarLista() {
        val historial = alertaRepository.obtenerHistorial()
        adapter.actualizar(historial)
        textoHistorialVacio.visibility = if (historial.isEmpty()) View.VISIBLE else View.GONE
        listaHistorial.visibility = if (historial.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun mostrarDetalle(alerta: Alerta) {
        val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "PE"))
        val destinatarios = alerta.destinatarios.joinToString(separator = "\n") { "• ${it.nombre} (${it.telefono})" }
            .ifBlank { "Sin contactos notificados." }
        AlertDialog.Builder(this)
            .setTitle(alerta.tipo.name)
            .setMessage("Creada: ${formato.format(Date(alerta.creadaEn))}\nVence: ${formato.format(Date(alerta.expiraEn))}\nEstado: ${alerta.estado.name}\n\n$destinatarios")
            .setPositiveButton(R.string.cerrar, null)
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
