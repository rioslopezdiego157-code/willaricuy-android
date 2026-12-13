package com.example.willaricuy

import android.app.Dialog
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.willaricuy.contactos.AccionesContacto
import com.example.willaricuy.contactos.ContactoAdapter
import com.example.willaricuy.contactos.ContactoEmergencia
import com.example.willaricuy.contactos.ContactoRepository
import com.example.willaricuy.emergencia.FabricaEmergencia
import com.example.willaricuy.emergencia.integracion.QuickEscapeNavigator

// CRUD local de contactos de confianza: alta manual, edición, favorito, eliminación
// y selección puntual del número elegido desde la agenda del celular.
class ContactosEmergenciaActivity : AppCompatActivity() {
    private lateinit var quickEscape: QuickEscapeNavigator
    private lateinit var contactoRepository: ContactoRepository
    private lateinit var listaContactos: RecyclerView
    private lateinit var adapter: ContactoAdapter
    private lateinit var textoListaVacia: TextView

    private var campoNombreDialogo: EditText? = null
    private var campoTelefonoDialogo: EditText? = null
    private var contactoEnEdicion: ContactoEmergencia? = null
    private var dialogoFormulario: Dialog? = null
    private var textoErrorDialogo: TextView? = null

    private val selectorContactoAgenda = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { resultado ->
        if (resultado.resultCode == Activity.RESULT_OK) {
            resultado.data?.data?.let { volcarContactoDeAgenda(it) }
                ?: mostrarErrorAgenda(R.string.agenda_no_leida)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contactos_emergencia)
        initUi()
        quickEscape.restaurarEstado(savedInstanceState)
        if (!quickEscape.estaVisible() && savedInstanceState != null && savedInstanceState.getBoolean("formularioContactoAbierto")) {
            val id = savedInstanceState.getString("contactoEdicion")
            val contacto = contactoRepository.obtenerTodos().firstOrNull { it.id == id }
            abrirFormulario(contacto)
            campoNombreDialogo?.setText(savedInstanceState.getString("contactoNombre").orEmpty())
            campoTelefonoDialogo?.setText(savedInstanceState.getString("contactoTelefono").orEmpty())
        } else if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_ELEGIR_AGENDA, false)) {
            abrirFormulario(null)
            window.decorView.post { if (!isFinishing && dialogoFormulario?.isShowing == true) lanzarSelectorAgenda() }
        }
    }

    private fun initUi() {
        initVariables()
        initListeners()
        initRecyclerView()
    }

    private fun initVariables() {
        contactoRepository = FabricaEmergencia.obtener(this).contactos()
        quickEscape = QuickEscapeNavigator(this)
        listaContactos = findViewById(R.id.listaContactos)
        textoListaVacia = findViewById(R.id.textoListaVacia)
        findViewById<TextView>(R.id.tituloEncabezado).setText(R.string.titulo_contactos)
        findViewById<View>(R.id.botonVolver).visibility = View.VISIBLE
    }

    private fun initListeners() {
        findViewById<View>(R.id.botonVolver).setOnClickListener { finish() }
        findViewById<Button>(R.id.botonAgregarContacto).setOnClickListener { abrirFormulario(null) }
    }

    private fun initRecyclerView() {
        val acciones = AccionesContacto(
            alAlternarFavorito = { contacto -> alternarFavorito(contacto) },
            alEditar = { contacto -> abrirFormulario(contacto) },
            alEliminar = { contacto -> confirmarEliminar(contacto) }
        )
        adapter = ContactoAdapter(acciones)
        listaContactos.layoutManager = LinearLayoutManager(this)
        listaContactos.adapter = adapter
        actualizarLista()
    }

    private fun actualizarLista() {
        val contactos = contactoRepository.obtenerTodos()
        adapter.actualizar(contactos)
        textoListaVacia.visibility = if (contactos.isEmpty()) View.VISIBLE else View.GONE
        listaContactos.visibility = if (contactos.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun alternarFavorito(contacto: ContactoEmergencia) {
        contactoRepository.alternarFavorito(contacto.id)
        actualizarLista()
    }

    private fun confirmarEliminar(contacto: ContactoEmergencia) {
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.confirmar_eliminar_contacto, contacto.nombre))
            .setPositiveButton(R.string.eliminar) { _, _ ->
                contactoRepository.eliminar(contacto.id)
                actualizarLista()
            }
            .setNegativeButton(R.string.cancelar, null)
            .show()
    }

    private fun abrirFormulario(contactoExistente: ContactoEmergencia?) {
        if (dialogoFormulario?.isShowing == true) return
        contactoEnEdicion = contactoExistente
        val dialogo = Dialog(this, R.style.TemaDialogoInferior)
        dialogoFormulario = dialogo
        val vista = LayoutInflater.from(this).inflate(R.layout.dialogo_formulario_contacto, null)
        dialogo.setContentView(vista)
        dialogo.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialogo.window?.setLayout(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialogo.window?.setGravity(android.view.Gravity.BOTTOM)
        dialogo.setCanceledOnTouchOutside(true)

        val textoTitulo = vista.findViewById<TextView>(R.id.textoTituloFormulario)
        val botonCerrar = vista.findViewById<ImageButton>(R.id.botonCerrarFormulario)
        campoNombreDialogo = vista.findViewById(R.id.campoNombreContacto)
        campoTelefonoDialogo = vista.findViewById(R.id.campoTelefonoContacto)
        val textoError = vista.findViewById<TextView>(R.id.textoErrorFormulario)
        textoErrorDialogo = textoError
        val botonAgenda = vista.findViewById<Button>(R.id.botonElegirAgenda)
        val botonGuardar = vista.findViewById<Button>(R.id.botonGuardarContacto)

        textoTitulo.setText(if (contactoExistente == null) R.string.nuevo_contacto else R.string.editar_contacto)
        campoNombreDialogo?.setText(contactoExistente?.nombre.orEmpty())
        campoTelefonoDialogo?.setText(contactoExistente?.telefono.orEmpty())

        botonCerrar.setOnClickListener { dialogo.dismiss() }
        botonAgenda.setOnClickListener { lanzarSelectorAgenda() }
        botonGuardar.setOnClickListener {
            if (guardarDesdeFormulario(contactoExistente, textoError)) {
                dialogo.dismiss()
                if (intent.getBooleanExtra(EXTRA_ELEGIR_AGENDA, false)) finish()
            }
        }
        dialogo.setOnDismissListener {
            if (dialogoFormulario === dialogo) {
                dialogoFormulario = null
                campoNombreDialogo = null
                campoTelefonoDialogo = null
                textoErrorDialogo = null
                contactoEnEdicion = null
            }
        }
        dialogo.show()
    }

    private fun guardarDesdeFormulario(contactoExistente: ContactoEmergencia?, textoError: TextView): Boolean {
        val nombre = campoNombreDialogo?.text?.toString().orEmpty()
        val telefono = campoTelefonoDialogo?.text?.toString().orEmpty()
        return try {
            if (contactoExistente == null) {
                contactoRepository.agregar(ContactoEmergencia(nombre, telefono))
            } else {
                contactoRepository.actualizar(ContactoEmergencia(
                    contactoExistente.id, nombre, telefono, contactoExistente.esFavorito
                ))
            }
            actualizarLista()
            true
        } catch (e: IllegalArgumentException) {
            textoError.text = e.message ?: getString(R.string.error_generico)
            textoError.visibility = View.VISIBLE
            false
        }
    }

    private fun lanzarSelectorAgenda() {
        try {
            // Solicita un número concreto; Android concede acceso temporal a esa fila,
            // sin pedir permiso para leer todos los contactos del dispositivo.
            selectorContactoAgenda.launch(Intent(Intent.ACTION_PICK).apply {
                type = ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE
            })
        } catch (_: ActivityNotFoundException) {
            mostrarErrorAgenda(R.string.agenda_no_disponible)
        } catch (_: SecurityException) {
            mostrarErrorAgenda(R.string.agenda_no_leida)
        }
    }

    private fun volcarContactoDeAgenda(uriContacto: Uri) {
        if (dialogoFormulario?.isShowing != true || quickEscape.estaVisible()) return
        val proyeccion = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        try {
            val seleccionado = contentResolver.query(uriContacto, proyeccion, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nombre = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)).orEmpty()
                    val telefono = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)).orEmpty()
                    nombre to ContactoEmergencia.normalizarTelefono(telefono)
                } else null
            }
            if (seleccionado == null) {
                mostrarErrorAgenda(R.string.agenda_no_leida)
                return
            }
            val (nombre, telefono) = seleccionado
            if (!telefono.matches(Regex("^\\+?[0-9]{7,15}$"))) {
                mostrarErrorAgenda(R.string.agenda_numero_invalido)
                return
            }
            campoNombreDialogo?.setText(nombre.take(ContactoEmergencia.LARGO_MAXIMO_NOMBRE))
            campoTelefonoDialogo?.setText(telefono)
            textoErrorDialogo?.visibility = View.GONE
        } catch (_: SecurityException) {
            mostrarErrorAgenda(R.string.agenda_no_leida)
        } catch (_: IllegalArgumentException) {
            mostrarErrorAgenda(R.string.agenda_no_leida)
        }
    }

    private fun mostrarErrorAgenda(idMensaje: Int) {
        textoErrorDialogo?.let {
            it.setText(idMensaje)
            it.visibility = View.VISIBLE
        } ?: run {
            if (!quickEscape.estaVisible()) Toast.makeText(this, idMensaje, Toast.LENGTH_LONG).show()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        quickEscape.guardarEstado(outState)
        if (dialogoFormulario?.isShowing == true && !quickEscape.estaVisible()) {
            outState.putBoolean("formularioContactoAbierto", true)
            outState.putString("contactoEdicion", contactoEnEdicion?.id)
            outState.putString("contactoNombre", campoNombreDialogo?.text?.toString())
            outState.putString("contactoTelefono", campoTelefonoDialogo?.text?.toString())
        }
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Se conserva este manejo de Atrás para seguir el ejemplo del curso.")
    override fun onBackPressed() {
        if (!quickEscape.volverSiEstaVisible()) super.onBackPressed()
    }

    companion object {
        const val EXTRA_ELEGIR_AGENDA = "elegirAgendaDirectamente"
    }
}

