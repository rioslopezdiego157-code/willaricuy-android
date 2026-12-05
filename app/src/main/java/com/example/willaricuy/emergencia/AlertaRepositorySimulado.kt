package com.example.willaricuy.emergencia

class AlertaRepositorySimulado(private val almacen: AlmacenAlertasLocal) : AlertaRepository {

    override fun crear(alerta: Alerta, posicion: PosicionUbicacion?): Alerta {
        almacen.guardar(alerta)
        return alerta
    }

    override fun enviarPosicion(alerta: Alerta, posicion: PosicionUbicacion) = Unit

    override fun terminar(alerta: Alerta, estado: EstadoAlerta) {
        if (alerta.estado == EstadoAlerta.ACTIVA) alerta.cambiarEstado(estado)
        almacen.guardar(alerta)
    }

    override fun actualizarEstadosEnvio(alerta: Alerta): List<DestinatarioAlerta> {
        alerta.destinatarios.forEach { destinatario ->
            destinatario.estadoEnvio = when (destinatario.estadoEnvio) {
                EstadoEnvio.PENDIENTE -> EstadoEnvio.ACEPTADO_PROVEEDOR
                EstadoEnvio.ACEPTADO_PROVEEDOR -> EstadoEnvio.CONFIRMADO
                else -> destinatario.estadoEnvio
            }
        }
        almacen.guardar(alerta)
        return alerta.destinatarios
    }

    override fun obtenerActiva(): Alerta? = almacen.obtenerActiva()

    override fun obtenerHistorial(): List<Alerta> = almacen.obtenerHistorial()
}
