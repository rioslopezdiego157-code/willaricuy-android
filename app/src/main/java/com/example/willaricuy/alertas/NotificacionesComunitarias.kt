package com.example.willaricuy.alertas

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.willaricuy.emergencia.util.EjecutorTareas
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging

internal object NotificacionesComunitarias {
    fun configuradas(contexto: Context): Boolean = FirebaseApp.getApps(contexto).isNotEmpty()

    fun permitidas(contexto: Context): Boolean {
        val permiso = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        val ajustes = contexto.getSharedPreferences("preferenciasWillaricuy", Context.MODE_PRIVATE)
        return permiso && ajustes.getBoolean("notificarAlertas", true) &&
            NotificationManagerCompat.from(contexto).areNotificationsEnabled()
    }

    // Si no hay permiso para mostrar avisos, la bandeja sigue disponible.
    fun registrarSiCorresponde(contexto: Context, alTerminar: (Boolean) -> Unit = {}) {
        val aplicacion = contexto.applicationContext
        if (!configuradas(aplicacion) || !InstalacionComunitaria(aplicacion).participacionVigente()) {
            alTerminar(false)
            return
        }
        if (!permitidas(aplicacion)) {
            enviarToken(aplicacion, null, alTerminar)
            return
        }
        FirebaseMessaging.getInstance().token.addOnCompleteListener { resultado ->
            if (resultado.isSuccessful) enviarToken(aplicacion, resultado.result, alTerminar)
            else alTerminar(false)
        }
    }

    fun enviarToken(contexto: Context, token: String?, alTerminar: (Boolean) -> Unit = {}) {
        EjecutorTareas.enSegundoPlano({
            val tokenAutorizado = token.takeIf { permitidas(contexto) }
            RepositorioAlertasComunitarias.obtener(contexto).actualizarTokenFcm(tokenAutorizado)
            tokenAutorizado != null
        }) { alTerminar(it.getOrDefault(false)) }
    }
}
