package com.example.willaricuy.foro

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.willaricuy.R
import com.example.willaricuy.alertas.ImagenMapaEmergencia
import com.example.willaricuy.alertas.PuntoMapa
import kotlin.math.sqrt

class MapaDistritosForoView @JvmOverloads constructor(
    contexto: Context, atributos: AttributeSet? = null
) : View(contexto, atributos) {
    private val lado = ImagenMapaEmergencia.LADO_IMAGEN.toFloat()
    private val fondo = ContextCompat.getColor(contexto, R.color.turquesa_suave)
    private val seleccion = ContextCompat.getColor(contexto, R.color.turquesa_oscuro)
    private val calor = ContextCompat.getColor(contexto, R.color.coral_oscuro)
    private val pintura = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val recuadro = RectF(0f, 0f, lado, lado)
    private var distritos = emptyList<DistritoForo>()
    private var seleccionado: String? = null
    private var base: Bitmap? = null

    internal fun mostrar(distritos: List<DistritoForo>, seleccionado: String?) {
        this.distritos = distritos
        this.seleccionado = seleccionado
        invalidate()
    }

    internal fun mostrarBase(imagen: Bitmap) {
        base = imagen
        invalidate()
    }

    override fun onDraw(dibujo: Canvas) {
        super.onDraw(dibujo)
        val escala = minOf(width, height) / lado
        dibujo.save()
        dibujo.translate((width - lado * escala) / 2, (height - lado * escala) / 2)
        dibujo.scale(escala, escala)
        dibujo.clipRect(recuadro)
        pintura.color = fondo
        dibujo.drawRect(recuadro, pintura)
        base?.let { dibujo.drawBitmap(it, null, recuadro, pintura) }
        distritos.forEach { distrito ->
            val punto = PuntoMapa(distrito.latitud, distrito.longitud, aproximado = true)
            val posicion = ImagenMapaEmergencia.posicionEnImagen(punto, CENTRO, ACERCAMIENTO)
            val radio = (30 + 18 * sqrt(distrito.reportes.toFloat())).coerceAtMost(98f)
            if (distrito.reportes > 0) {
                pintura.shader = RadialGradient(posicion.x, posicion.y, radio,
                    calor, Color.TRANSPARENT, Shader.TileMode.CLAMP)
                dibujo.drawCircle(posicion.x, posicion.y, radio, pintura)
                pintura.shader = null
            }
            if (distrito.id == seleccionado) {
                pintura.color = seleccion
                pintura.style = Paint.Style.STROKE
                pintura.strokeWidth = 4f
                dibujo.drawCircle(posicion.x, posicion.y, radio, pintura)
                pintura.style = Paint.Style.FILL
            }
        }
        dibujo.restore()
    }

    internal companion object {
        val CENTRO = PuntoMapa(-12.104, -77.032, aproximado = true)
        const val ACERCAMIENTO = 11
    }
}
