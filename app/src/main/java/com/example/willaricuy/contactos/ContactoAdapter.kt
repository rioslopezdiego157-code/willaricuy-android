package com.example.willaricuy.contactos

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.willaricuy.R

// Acciones disponibles sobre una fila de contacto. Se agrupan en una sola clase
// para que la Activity pase un único lambda por acción al método render(...).
class AccionesContacto(
    val alAlternarFavorito: (ContactoEmergencia) -> Unit,
    val alEditar: (ContactoEmergencia) -> Unit,
    val alEliminar: (ContactoEmergencia) -> Unit
)

class ContactoAdapter(private val acciones: AccionesContacto) :
    RecyclerView.Adapter<ContactoAdapter.ContactoViewHolder>() {

    private val contactos = mutableListOf<ContactoEmergencia>()

    fun actualizar(nuevaLista: List<ContactoEmergencia>) {
        contactos.clear()
        contactos.addAll(nuevaLista)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(padre: ViewGroup, tipoVista: Int): ContactoViewHolder {
        val vista = LayoutInflater.from(padre.context)
            .inflate(R.layout.item_contacto_emergencia, padre, false)
        return ContactoViewHolder(vista)
    }

    override fun onBindViewHolder(holder: ContactoViewHolder, posicion: Int) {
        holder.render(contactos[posicion], acciones)
    }

    override fun getItemCount(): Int = contactos.size

    class ContactoViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        private val textoInicial: TextView = vista.findViewById(R.id.textoInicialContacto)
        private val textoNombre: TextView = vista.findViewById(R.id.textoNombreContacto)
        private val textoTelefono: TextView = vista.findViewById(R.id.textoTelefonoContacto)
        private val botonFavorito: ImageButton = vista.findViewById(R.id.botonFavorito)
        private val botonEditar: ImageButton = vista.findViewById(R.id.botonEditarContacto)
        private val botonEliminar: ImageButton = vista.findViewById(R.id.botonEliminarContacto)

        fun render(contacto: ContactoEmergencia, acciones: AccionesContacto) {
            textoInicial.text = contacto.inicial
            textoNombre.text = contacto.nombre
            textoTelefono.text = contacto.telefono
            botonFavorito.setImageResource(
                if (contacto.esFavorito) R.drawable.ic_estrella_llena else R.drawable.ic_estrella_vacia
            )
            botonFavorito.setOnClickListener { acciones.alAlternarFavorito(contacto) }
            botonEditar.setOnClickListener { acciones.alEditar(contacto) }
            botonEliminar.setOnClickListener { acciones.alEliminar(contacto) }
        }
    }
}
