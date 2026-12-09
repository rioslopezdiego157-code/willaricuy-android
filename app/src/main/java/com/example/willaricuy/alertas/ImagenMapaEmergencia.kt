package com.example.willaricuy.alertas

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.http.HttpResponseCache
import androidx.core.content.ContextCompat
import com.example.willaricuy.BuildConfig
import com.example.willaricuy.R
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.tan

internal data class PuntoMapa(val latitud: Double, val longitud: Double, val aproximado: Boolean)

internal class ImagenMapaEmergencia(private val contexto: Context) {
    fun cargar(punto: PuntoMapa): Bitmap {
        prepararCache()

        // Convierto las coordenadas a píxeles del mapa mundial para ubicar el recuadro.
        val latitud = Math.toRadians(punto.latitud.coerceIn(-85.0511, 85.0511))
        val x = (punto.longitud + 180) / 360 * LADO_MUNDO
        val y = (1 - asinh(tan(latitud)) / PI) / 2 * LADO_MUNDO
        val inicioX = x - TAMANO_IMAGEN / 2
        val inicioY = y - TAMANO_IMAGEN / 2
        val imagen = Bitmap.createBitmap(TAMANO_IMAGEN, TAMANO_IMAGEN, Bitmap.Config.ARGB_8888)
        val dibujo = Canvas(imagen)
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG)
        dibujo.drawColor(ContextCompat.getColor(contexto, R.color.fondo))

        // El servicio solo recibe los índices de los cuadros visibles. El marcador se dibuja aquí.
        val columnas = indiceCuadro(inicioX)..indiceCuadro(inicioX + TAMANO_IMAGEN - 1)
        val filas = indiceCuadro(inicioY)..indiceCuadro(inicioY + TAMANO_IMAGEN - 1)
        for (fila in filas) {
            if (fila !in 0 until CUADROS_POR_LADO) continue
            for (columna in columnas) {
                check(!Thread.currentThread().isInterrupted)
                val indiceX = (columna + CUADROS_POR_LADO) % CUADROS_POR_LADO
                val cuadro = descargarCuadro(indiceX, fila)
                val izquierda = (columna * LADO_CUADRO - inicioX).toFloat()
                val arriba = (fila * LADO_CUADRO - inicioY).toFloat()
                val destino = RectF(izquierda, arriba, izquierda + LADO_CUADRO, arriba + LADO_CUADRO)
                dibujo.drawBitmap(cuadro, null, destino, pintura)
            }
        }

        val centro = TAMANO_IMAGEN / 2f
        pintura.color = ContextCompat.getColor(contexto, R.color.coral_oscuro)
        if (punto.aproximado) {
            val metrosPorPixel = 40_075_017.0 * cos(latitud) / LADO_MUNDO
            val radio = (900 / metrosPorPixel).toFloat().coerceAtMost(centro - 16)
            pintura.alpha = 70
            dibujo.drawCircle(centro, centro, radio, pintura)
            pintura.alpha = 255
            pintura.style = Paint.Style.STROKE
            pintura.strokeWidth = 4f
            dibujo.drawCircle(centro, centro, radio, pintura)
        } else {
            dibujo.drawCircle(centro, centro, 13f, pintura)
            pintura.color = ContextCompat.getColor(contexto, R.color.blanco)
            dibujo.drawCircle(centro, centro, 5f, pintura)
        }
        return imagen
    }

    private fun indiceCuadro(pixel: Double): Int = floor(pixel / LADO_CUADRO).toInt()

    private fun prepararCache() {
        if (HttpResponseCache.getInstalled() == null) {
            // Android conserva los cuadros según las cabeceras HTTP del proveedor.
            HttpResponseCache.install(File(contexto.cacheDir, "cuadros_mapa"), 16L * 1024 * 1024)
        }
    }

    private fun descargarCuadro(x: Int, y: Int): Bitmap {
        val conexion = URL("https://tile.openstreetmap.org/$ACERCAMIENTO/$x/$y.png")
            .openConnection() as HttpURLConnection
        try {
            conexion.connectTimeout = 4_000
            conexion.readTimeout = 4_000
            conexion.setRequestProperty("User-Agent", "Willaricuy-Android/${BuildConfig.VERSION_NAME}")
            return conexion.inputStream.use {
                checkNotNull(BitmapFactory.decodeStream(it))
            }
        } finally {
            conexion.disconnect()
        }
    }

    private companion object {
        const val ACERCAMIENTO = 15
        const val LADO_CUADRO = 256
        const val CUADROS_POR_LADO = 1 shl ACERCAMIENTO
        const val LADO_MUNDO = CUADROS_POR_LADO * LADO_CUADRO
        const val TAMANO_IMAGEN = 600
    }
}
