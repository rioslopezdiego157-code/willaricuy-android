package com.example.willaricuy.emergencia.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

class LlamadaHelper(private val contexto: Context) {

    fun abrirMarcador(numero: String): Boolean =
        lanzar(Intent(Intent.ACTION_DIAL, Uri.parse("$ESQUEMA_TELEFONO$numero")))

    fun abrirMensaje(numero: String, texto: String): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("$ESQUEMA_SMS$numero"))
        intent.putExtra(EXTRA_CUERPO_SMS, texto)
        return lanzar(intent)
    }

    private fun lanzar(intent: Intent): Boolean = try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        contexto.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }

    companion object {
        private const val ESQUEMA_TELEFONO = "tel:"
        private const val ESQUEMA_SMS = "smsto:"
        private const val EXTRA_CUERPO_SMS = "sms_body"
    }
}
