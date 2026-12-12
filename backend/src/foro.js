import { createHash, randomBytes, randomUUID, scrypt, timingSafeEqual } from 'node:crypto';
import { promisify } from 'node:util';

const UUID = /^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;
const USUARIO = /^[a-z0-9._-]{3,32}$/;
const TAMANO_FOTO = 1024 * 1024;
const derivarClave = promisify(scrypt);
const OPCIONES_CLAVE = { N: 32768, r: 8, p: 3, maxmem: 64 * 1024 * 1024 };
const SAL_VACIA = Buffer.alloc(16);
const HASH_VACIO = Buffer.alloc(32);

const listarPublicaciones = `
    SELECT p.id, p.tipo, d.nombre AS distrito, p.estado,
        CASE WHEN p.estado = 'APROBADA' THEN p.texto_publico ELSE p.relato END AS mensaje,
        COALESCE(p.autora_id = $1::uuid, false) AS propia,
        trunc(extract(epoch FROM p.creada_en) * 1000)::bigint AS fecha
    FROM willaricuy_foro.publicaciones p
    JOIN willaricuy_foro.distritos d ON d.id = p.distrito_id
    WHERE p.estado = 'APROBADA' OR p.autora_id = $1::uuid
    ORDER BY p.creada_en DESC, p.id DESC`;

const listarDistritos = `
    SELECT d.id, d.nombre, d.latitud, d.longitud, count(p.id)::int AS reportes
    FROM willaricuy_foro.distritos d
    LEFT JOIN willaricuy_foro.publicaciones p ON p.distrito_id = d.id
        AND p.tipo = 'AVISO' AND p.estado = 'APROBADA'
    GROUP BY d.id ORDER BY d.nombre`;

export class ErrorForo extends Error {
    constructor(codigo, mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }
}

export async function decidirPublicacion(db, id, estado, texto = null) {
    const { rows } = await db.query(`UPDATE willaricuy_foro.publicaciones
        SET estado = $2, texto_publico = CASE WHEN $2 = 'APROBADA' THEN COALESCE($3, relato) END,
            revisada_en = now()
        WHERE id = $1 AND estado = 'EN_REVISION' RETURNING estado`, [id, estado, texto]);
    if (!rows[0]) throw new ErrorForo(404, 'No hay una publicación pendiente con ese ID.');
    return rows[0].estado;
}

function resumenToken(token) {
    return createHash('sha256').update(token).digest('hex');
}

function credenciales(datos) {
    const usuario = typeof datos.usuario === 'string' ? datos.usuario.trim().toLowerCase() : '';
    const clave = datos.clave;
    if (!USUARIO.test(usuario) || typeof clave !== 'string' || clave.length < 12
        || Buffer.byteLength(clave) > 128) {
        throw new ErrorForo(400, 'Usa un nombre de usuario válido y una contraseña de 12 a 128 caracteres.');
    }
    return { usuario, clave };
}

function fotoJpeg(valor) {
    if (valor == null) return null;
    if (typeof valor !== 'string' || valor.length > 4 * Math.ceil(TAMANO_FOTO / 3)
        || !/^[A-Za-z0-9+/]+={0,2}$/.test(valor)) {
        throw new ErrorForo(400, 'Adjunta una foto JPEG de hasta 1 MB.');
    }
    const foto = Buffer.from(valor, 'base64');
    if (foto.length < 4 || foto.length > TAMANO_FOTO || foto[0] !== 0xff || foto[1] !== 0xd8
        || foto[foto.length - 2] !== 0xff || foto[foto.length - 1] !== 0xd9) {
        throw new ErrorForo(400, 'La foto no es un JPEG válido.');
    }
    return foto;
}

function validarPublicacion(datos) {
    const mensaje = typeof datos.mensaje === 'string' ? datos.mensaje.trim() : '';
    const referencia = typeof datos.referencia === 'string' ? datos.referencia.trim() : '';
    const { id, tipo, distrito } = datos;
    if (typeof id !== 'string' || !UUID.test(id) || !['MENSAJE', 'AVISO'].includes(tipo)
        || typeof distrito !== 'string' || !/^[a-z-]{1,32}$/.test(distrito)
        || !mensaje || mensaje.length > 1000 || referencia.length > 200
        || (tipo === 'AVISO' && !referencia)) {
        throw new ErrorForo(400, 'Revisa el mensaje, el distrito y la referencia del lugar.');
    }
    return { id, tipo, distrito, mensaje, referencia: referencia || null, foto: fotoJpeg(datos.foto) };
}

export function crearManejadorForo(db, responder, leerJson) {
    const intentos = new Map();

    function limitarAcceso(origen, ahora = Date.now()) {
        if (intentos.size >= 2048) {
            for (const [direccion, acceso] of intentos) {
                if (ahora >= acceso.vence) intentos.delete(direccion);
            }
        }
        const anterior = intentos.get(origen);
        if (!anterior && intentos.size >= 2048) throw new ErrorForo(429, 'Intenta nuevamente en un minuto.');
        const acceso = anterior && anterior.vence > ahora ? anterior : { cuenta: 0, vence: ahora + 60000 };
        if (++acceso.cuenta > 12) throw new ErrorForo(429, 'Intenta nuevamente en un minuto.');
        intentos.set(origen, acceso);
    }

    async function identificar(solicitud, obligatorio) {
        const cabecera = solicitud.headers.authorization;
        if (!cabecera && !obligatorio) return null;
        const coincidencia = /^Bearer ([0-9a-f]{64})$/.exec(cabecera || '');
        if (coincidencia) {
            const hash = resumenToken(coincidencia[1]);
            const { rows } = await db.query(`SELECT cuenta_id FROM willaricuy_foro.sesiones
                WHERE token_hash = $1 AND vence_en > now()`, [hash]);
            if (rows[0]) return { cuenta: rows[0].cuenta_id, hash };
        }
        throw new ErrorForo(401, 'Inicia sesión para continuar.');
    }

    async function iniciar(solicitud, registro) {
        limitarAcceso(solicitud.socket.remoteAddress || 'local');
        const { usuario, clave } = credenciales(await leerJson(solicitud));
        const token = randomBytes(32).toString('hex');
        const hash = resumenToken(token);
        if (registro) {
            const sal = randomBytes(16);
            const claveHash = await derivarClave(clave, sal, 32, OPCIONES_CLAVE);
            const { rows } = await db.query(`WITH nueva AS (
                INSERT INTO willaricuy_foro.cuentas (id, usuario, sal, clave_hash)
                VALUES ($1, $2, $3, $4) ON CONFLICT (usuario) DO NOTHING RETURNING id
            ) INSERT INTO willaricuy_foro.sesiones (cuenta_id, token_hash)
                SELECT id, $5::text FROM nueva RETURNING cuenta_id`,
            [randomUUID(), usuario, sal, claveHash, hash]);
            if (!rows[0]) throw new ErrorForo(409, 'Ese nombre de usuario ya está en uso.');
        } else {
            const { rows: [cuenta] } = await db.query(`SELECT id, sal, clave_hash
                FROM willaricuy_foro.cuentas WHERE usuario = $1`, [usuario]);
            const derivada = await derivarClave(clave, cuenta?.sal ?? SAL_VACIA, 32, OPCIONES_CLAVE);
            if (!timingSafeEqual(derivada, cuenta?.clave_hash ?? HASH_VACIO) || !cuenta) {
                throw new ErrorForo(401, 'El nombre de usuario o la contraseña no coincide.');
            }
            await db.query(`INSERT INTO willaricuy_foro.sesiones (cuenta_id, token_hash)
                VALUES ($1, $2)`, [cuenta.id, hash]);
        }
        await db.query('DELETE FROM willaricuy_foro.sesiones WHERE vence_en <= now()');
        return { usuario, token };
    }

    async function enviar(solicitud, autora) {
        const datos = validarPublicacion(await leerJson(solicitud, 1_405_000));
        const { rows } = await db.query(`INSERT INTO willaricuy_foro.publicaciones
            (id, autora_id, tipo, distrito_id, relato, referencia, foto)
            SELECT $1::uuid, $2::uuid, $3::text, d.id, $5::text, $6::text, $7::bytea
            FROM willaricuy_foro.distritos d WHERE d.id = $4
            ON CONFLICT (id) DO NOTHING RETURNING id, estado`,
        [datos.id, autora, datos.tipo, datos.distrito, datos.mensaje, datos.referencia, datos.foto]);
        if (rows[0]) return rows[0];
        const anterior = await db.query(`SELECT id, estado FROM willaricuy_foro.publicaciones
            WHERE id = $1 AND autora_id = $2`, [datos.id, autora]);
        if (anterior.rows[0]) return anterior.rows[0];
        throw new ErrorForo(400, 'El distrito o el envío no es válido.');
    }

    return async function atenderForo(solicitud, respuesta, ruta) {
        const metodo = solicitud.method;
        if (metodo === 'POST' && ruta === '/api/foro/registro') {
            return responder(respuesta, 201, await iniciar(solicitud, true));
        }
        if (metodo === 'POST' && ruta === '/api/foro/sesion') {
            return responder(respuesta, 200, await iniciar(solicitud, false));
        }
        if (metodo === 'POST' && ruta === '/api/foro/sesion/cerrar') {
            const { hash } = await identificar(solicitud, true);
            await db.query('DELETE FROM willaricuy_foro.sesiones WHERE token_hash = $1', [hash]);
            return responder(respuesta, 204);
        }
        if (metodo === 'GET' && ruta === '/api/foro/distritos') {
            const { rows } = await db.query(listarDistritos);
            return responder(respuesta, 200, rows);
        }
        if (ruta === '/api/foro/publicaciones') {
            if (metodo === 'GET') {
                const sesion = await identificar(solicitud, false);
                const { rows } = await db.query(listarPublicaciones, [sesion?.cuenta ?? null]);
                return responder(respuesta, 200, rows);
            }
            if (metodo === 'POST') {
                const { cuenta } = await identificar(solicitud, true);
                return responder(respuesta, 201, await enviar(solicitud, cuenta));
            }
        }
        throw new ErrorForo(404, 'No encontramos la ruta solicitada.');
    };
}
