import { db, transaccion } from './db.js';
import { consultas } from './consultas.js';

export class ErrorApi extends Error {
    constructor(codigo, mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }
}

export async function guardarParticipacion(credencial, datos) {
    if (!datos.activo) {
        await db.query(consultas.pausarParticipacion, [credencial]);
        return { activo: false, expiraEn: null };
    }

    // Para elegir receptores guardo una sola posición redondeada durante 15 minutos.
    const latitud = Math.round(datos.latitud * 1000) / 1000;
    const longitud = Math.round(datos.longitud * 1000) / 1000;
    const { rows } = await db.query(consultas.habilitarParticipacion, [
        credencial, latitud, longitud, datos.tokenFcm ?? null, 'tokenFcm' in datos,
    ]);
    return rows[0];
}

export async function actualizarToken(credencial, token) {
    const { rowCount } = await db.query(consultas.actualizarToken, [credencial, token]);
    if (!rowCount) throw new ErrorApi(409, 'Actualiza tu ubicación para recibir avisos.');
}

export async function listarAlertas(credencial, tipo) {
    const { rows } = await db.query(consultas.alertasVisibles, [credencial, null, tipo]);
    return rows;
}

export async function verAlerta(credencial, id, conexion = db) {
    const { rows } = await conexion.query(consultas.alertasVisibles, [credencial, id, 'todas']);
    if (!rows.length) throw new ErrorApi(404, 'No encontramos esta alerta.');
    return rows[0];
}

export function emitirAlerta(credencial, datos) {
    const { id, latitud, longitud } = datos;

    // Guardo la alerta y sus destinatarios juntos. El mismo ID permite volver a intentar.
    return transaccion(async (conexion) => {
        await conexion.query(consultas.registrarInstalacion, [credencial]);
        await conexion.query(consultas.bloquearEmisor, [credencial]);
        const existente = await conexion.query(consultas.buscarAlertaExistente, [id]);

        if (existente.rowCount) {
            if (existente.rows[0].emisor_hash !== credencial) {
                throw new ErrorApi(409, 'Esta solicitud ya existe.');
            }
            return verAlerta(credencial, id, conexion);
        }

        const recientes = await conexion.query(consultas.contarAlertasRecientes, [credencial]);
        if (recientes.rows[0].cantidad >= 3) {
            throw new ErrorApi(429, 'Ya enviaste varias alertas. Espera unos minutos.');
        }

        const valores = [credencial, id, latitud, longitud];
        const creada = await conexion.query(consultas.crearAlerta, valores);
        if (!creada.rowCount) throw new ErrorApi(409, 'Esta solicitud ya existe.');
        await conexion.query(consultas.elegirDestinatarios, valores);
        return verAlerta(credencial, id, conexion);
    });
}

export function responderAlerta(credencial, id, respuesta) {
    return transaccion(async (conexion) => {
        // El bloqueo evita registrar dos respuestas distintas al mismo tiempo.
        const { rows } = await conexion.query(consultas.bloquearAlerta, [credencial, id]);
        const alerta = rows[0];
        if (!alerta?.respuesta) throw new ErrorApi(404, 'No encontramos esta alerta.');
        if (!alerta.activa) throw new ErrorApi(409, 'La alerta ya terminó.');
        if (alerta.respuesta !== 'PENDIENTE' && alerta.respuesta !== respuesta) {
            throw new ErrorApi(409, 'Ya respondiste a esta alerta.');
        }

        await conexion.query(consultas.responderAlerta, [credencial, id, respuesta]);
        return verAlerta(credencial, id, conexion);
    });
}

export function cancelarAlerta(credencial, id) {
    return transaccion(async (conexion) => {
        const alerta = await verAlerta(credencial, id, conexion);
        if (alerta.respuesta !== null) throw new ErrorApi(404, 'No encontramos esta alerta.');
        await conexion.query(consultas.cancelarAlerta, [credencial, id]);
        return verAlerta(credencial, id, conexion);
    });
}
