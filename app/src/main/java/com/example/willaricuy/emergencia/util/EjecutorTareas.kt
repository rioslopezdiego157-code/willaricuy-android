package com.example.willaricuy.emergencia.util

import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

object EjecutorTareas {
    private val ejecutor = Executors.newSingleThreadExecutor()
    private val hiloPrincipal = Handler(Looper.getMainLooper())

    fun <T> enSegundoPlano(tarea: () -> T, alTerminar: (Result<T>) -> Unit) {
        ejecutor.execute {
            val resultado = runCatching(tarea)
            hiloPrincipal.post { alTerminar(resultado) }
        }
    }

    fun enSegundoPlano(tarea: () -> Unit) {
        ejecutor.execute { runCatching(tarea) }
    }
}
