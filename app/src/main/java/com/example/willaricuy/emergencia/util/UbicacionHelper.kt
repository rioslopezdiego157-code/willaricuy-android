package com.example.willaricuy.emergencia.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.willaricuy.emergencia.NivelUbicacion
import com.example.willaricuy.emergencia.PosicionUbicacion

enum class MotivoFalloUbicacion { SIN_PERMISO, SIN_PROVEEDOR, ERROR }

interface UbicacionListener {
    fun alRecibirPosicion(posicion: PosicionUbicacion)
    fun alFallar(motivo: MotivoFalloUbicacion)
}

class UbicacionHelper(contexto: Context) {
    private val contexto = contexto.applicationContext
    private val manager = this.contexto.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var escuchaActiva: LocationListener? = null

    fun tienePermisoPreciso(): Boolean = concedido(Manifest.permission.ACCESS_FINE_LOCATION)

    fun tienePermiso(): Boolean = tienePermisoPreciso() || concedido(Manifest.permission.ACCESS_COARSE_LOCATION)

    fun nivelDisponible(): NivelUbicacion =
        if (tienePermisoPreciso()) NivelUbicacion.PRECISA else NivelUbicacion.APROXIMADA

    @SuppressLint("MissingPermission")
    fun iniciar(listener: UbicacionListener) {
        detener()
        if (!tienePermiso()) {
            listener.alFallar(MotivoFalloUbicacion.SIN_PERMISO)
            return
        }
        val proveedores = proveedoresActivos()
        if (proveedores.isEmpty()) {
            listener.alFallar(MotivoFalloUbicacion.SIN_PROVEEDOR)
            return
        }
        try {
            proveedores.mapNotNull { manager.getLastKnownLocation(it) }
                .maxByOrNull { it.time }
                ?.let { listener.alRecibirPosicion(aPosicion(it)) }
            val escucha = crearEscucha(listener)
            proveedores.forEach {
                manager.requestLocationUpdates(it, INTERVALO_MS, DISTANCIA_MINIMA_M, escucha, Looper.getMainLooper())
            }
            escuchaActiva = escucha
        } catch (e: SecurityException) {
            listener.alFallar(MotivoFalloUbicacion.SIN_PERMISO)
        } catch (e: RuntimeException) {
            listener.alFallar(MotivoFalloUbicacion.ERROR)
        }
    }

    fun detener() {
        escuchaActiva?.let { manager.removeUpdates(it) }
        escuchaActiva = null
    }

    private fun proveedoresActivos(): List<String> {
        val candidatos = mutableListOf<String>()
        if (tienePermisoPreciso()) candidatos.add(LocationManager.GPS_PROVIDER)
        candidatos.add(LocationManager.NETWORK_PROVIDER)
        return candidatos.filter { manager.isProviderEnabled(it) }
    }

    private fun crearEscucha(listener: UbicacionListener) = object : LocationListener {
        override fun onLocationChanged(location: Location) = listener.alRecibirPosicion(aPosicion(location))

        override fun onProviderEnabled(provider: String) = Unit

        override fun onProviderDisabled(provider: String) = Unit

        @Deprecated("Requerido para Android anterior a 10.")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    private fun aPosicion(ubicacion: Location) =
        PosicionUbicacion(ubicacion.latitude, ubicacion.longitude, ubicacion.accuracy)

    private fun concedido(permiso: String): Boolean =
        ContextCompat.checkSelfPermission(contexto, permiso) == PackageManager.PERMISSION_GRANTED

    companion object {
        private const val INTERVALO_MS = 15_000L
        private const val DISTANCIA_MINIMA_M = 10f
    }
}
