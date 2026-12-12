package com.example.willaricuy.foro

import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import com.example.willaricuy.BuildConfig
import com.example.willaricuy.R
import com.example.willaricuy.emergencia.red.ApiClient
import com.example.willaricuy.emergencia.red.RespuestaApi
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

internal data class DistritoForo(
    val id: String,
    val nombre: String,
    val latitud: Double,
    val longitud: Double,
    val reportes: Int
) {
    override fun toString() = nombre
}

internal class ErrorForo(mensaje: String, val codigo: Int = 0) : Exception(mensaje)

internal class ForoComunitario(private val contexto: Context) {
    private val sesion = contexto.getSharedPreferences("cuentaForoWillaricuy", Context.MODE_PRIVATE)
    private val api by lazy {
        if (!configurado) throw ErrorForo(contexto.getString(R.string.foro_sin_servidor))
        ApiClient(BuildConfig.API_COMUNITARIA_URL, permitirHttpLocal = BuildConfig.DEBUG)
    }
    val configurado: Boolean get() = BuildConfig.API_COMUNITARIA_URL.isNotBlank()
    val usuario: String? get() = sesion.getString("usuario", null)
    private val token: String? get() = sesion.getString("token", null)

    fun autenticar(usuario: String, clave: String, registro: Boolean) {
        val ruta = if (registro) "registro" else "sesion"
        val datos = JSONObject().put("usuario", usuario).put("clave", clave)
        val respuesta = validar(api.post("/api/foro/$ruta", datos)).comoJson() ?: respuestaInvalida()
        sesion.edit().putString("usuario", respuesta.getString("usuario"))
            .putString("token", respuesta.getString("token")).apply()
    }

    fun cerrarSesion() {
        val actual = token ?: return
        val respuesta = api.post("/api/foro/sesion/cerrar", JSONObject(), actual)
        if (respuesta.codigo != 401) validar(respuesta)
        olvidarSesion(actual)
    }

    fun publicaciones(): List<PublicacionForo> {
        val ruta = "/api/foro/publicaciones"
        val actual = token
        val inicial = api.get(ruta, actual)
        val respuesta = if (actual != null && inicial.codigo == 401) {
            olvidarSesion(actual)
            api.get(ruta)
        } else inicial

        return arreglo(respuesta) { publicacion ->
            PublicacionForo(
                id = publicacion.getString("id"),
                mensaje = publicacion.getString("mensaje"),
                distrito = publicacion.getString("distrito"),
                fecha = publicacion.getLong("fecha"),
                propia = publicacion.getBoolean("propia"),
                estado = EstadoForo.valueOf(publicacion.getString("estado")),
                aviso = publicacion.getString("tipo") == "AVISO"
            )
        }
    }

    fun distritos(): List<DistritoForo> = arreglo(api.get("/api/foro/distritos")) { distrito ->
        DistritoForo(
            distrito.getString("id"), distrito.getString("nombre"),
            distrito.getDouble("latitud"), distrito.getDouble("longitud"), distrito.getInt("reportes")
        )
    }

    fun enviar(datos: JSONObject) {
        val actual = token ?: throw ErrorForo(contexto.getString(R.string.foro_requiere_cuenta), 401)
        val respuesta = api.post("/api/foro/publicaciones", datos, actual)
        if (respuesta.codigo == 401) olvidarSesion(actual)
        validar(respuesta)
    }

    private fun olvidarSesion(anterior: String) {
        if (token == anterior) sesion.edit().remove("usuario").remove("token").apply()
    }

    private fun <T> arreglo(respuesta: RespuestaApi, convertir: (JSONObject) -> T): List<T> {
        val datos: JSONArray = validar(respuesta).comoArreglo() ?: respuestaInvalida()
        return List(datos.length()) { convertir(datos.getJSONObject(it)) }
    }

    private fun validar(respuesta: RespuestaApi): RespuestaApi {
        if (respuesta.exitosa) return respuesta
        val mensaje = respuesta.comoJson()?.optString("mensaje").orEmpty()
        throw ErrorForo(mensaje.ifBlank { contexto.getString(R.string.foro_error_servidor) }, respuesta.codigo)
    }

    private fun respuestaInvalida(): Nothing = throw ErrorForo(contexto.getString(R.string.foro_error_servidor))
}

internal class TareasForo(private val actividad: AppCompatActivity) {
    private val ejecutor = Executors.newSingleThreadExecutor()

    fun <T> ejecutar(operacion: () -> T, terminar: (Result<T>) -> Unit) {
        ejecutor.execute {
            val resultado = runCatching(operacion)
            actividad.runOnUiThread {
                if (!actividad.isFinishing && !actividad.isDestroyed) terminar(resultado)
            }
        }
    }

    fun cerrar() = ejecutor.shutdownNow()
}
