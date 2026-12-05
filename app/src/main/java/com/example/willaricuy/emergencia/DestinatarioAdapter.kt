package com.example.willaricuy.emergencia

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.willaricuy.R

// Adaptador de la lista "Contactos notificados" dentro de CompartirUbicacionActivity.
class DestinatarioAdapter : RecyclerView.Adapter<DestinatarioAdapter.DestinatarioViewHolder>() {

    private val destinatarios = mutableListOf<DestinatarioAlerta>()
    private var comparticionDetenida = false

    fun actualizar(nuevaLista: List<DestinatarioAlerta>) {
        destinatarios.clear()
        destinatarios.addAll(nuevaLista)
        notifyDataSetChanged()
    }

    fun marcarDetenida(detenida: Boolean) {
        comparticionDetenida = detenida
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(padre: ViewGroup, tipoVista: Int): DestinatarioViewHolder {
        val vista = LayoutInflater.from(padre.context)
            .inflate(R.layout.item_destinatario_ubicacion, padre, false)
        return DestinatarioViewHolder(vista)
    }

    override fun onBindViewHolder(holder: DestinatarioViewHolder, posicion: Int) {
        holder.render(destinatarios[posicion], comparticionDetenida) {}
    }

    override fun getItemCount(): Int = destinatarios.size

    class DestinatarioViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        private val textoInicial: TextView = vista.findViewById(R.id.textoInicialDestinatario)
        private val textoNombre: TextView = vista.findViewById(R.id.textoNombreDestinatario)
        private val textoEstado: TextView = vista.findViewById(R.id.textoEstadoDestinatario)

        fun render(
            destinatario: DestinatarioAlerta,
            detenida: Boolean,
            onAction: (DestinatarioAlerta) -> Unit
        ) {
            textoInicial.text = destinatario.iniciales.take(1)
            textoNombre.text = destinatario.nombre
            textoEstado.text = if (detenida && destinatario.estadoEnvio != EstadoEnvio.CONFIRMADO) {
                itemView.context.getString(R.string.estado_cancelado_envio)
            } else {
                textoSegunEstado(destinatario.estadoEnvio)
            }
        }

        private fun textoSegunEstado(estado: EstadoEnvio): String = when (estado) {
            EstadoEnvio.PENDIENTE -> "Enviando…"
            EstadoEnvio.ACEPTADO_PROVEEDOR -> "Enviando…"
            EstadoEnvio.CONFIRMADO -> "✓ Notificada"
            EstadoEnvio.FALLIDO -> "✕ Sin confirmar"
        }
    }
}