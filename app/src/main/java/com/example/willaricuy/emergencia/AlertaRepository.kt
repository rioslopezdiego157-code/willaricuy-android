package com.example.willaricuy.emergencia

interface AlertaRepository {
    fun crear(alerta: Alerta, posicion: PosicionUbicacion?): Alerta
    fun enviarPosicion(alerta: Alerta, posicion: PosicionUbicacion)
    fun terminar(alerta: Alerta, estado: EstadoAlerta)
    fun actualizarEstadosEnvio(alerta: Alerta): List<DestinatarioAlerta>
    fun obtenerActiva(): Alerta?
    fun obtenerHistorial(): List<Alerta>
}
