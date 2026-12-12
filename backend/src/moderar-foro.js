import { readFile, writeFile } from 'node:fs/promises';
import { db } from './db.js';
import { decidirPublicacion } from './foro.js';

const UUID = /^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;
const [accion, id, archivo] = process.argv.slice(2);
const detalle = `SELECT p.id, p.tipo, d.nombre AS distrito, p.relato, p.referencia,
    p.foto IS NOT NULL AS tiene_foto, p.creada_en
    FROM willaricuy_foro.publicaciones p JOIN willaricuy_foro.distritos d ON d.id = p.distrito_id
    WHERE p.estado = 'EN_REVISION'`;

async function decidir(estado, texto) {
    const resultado = await decidirPublicacion(db, id, estado, texto);
    console.log(`Publicación ${resultado.toLowerCase()}.`);
}

try {
    if (accion === 'pendientes' && !id) {
        const { rows } = await db.query(`${detalle} ORDER BY p.creada_en ASC`);
        console.log(JSON.stringify(rows, null, 2));
    } else if (UUID.test(id || '') && accion === 'ver' && !archivo) {
        const { rows } = await db.query(`${detalle} AND p.id = $1`, [id]);
        if (!rows[0]) throw new Error('No hay una publicación pendiente con ese ID.');
        console.log(JSON.stringify(rows[0], null, 2));
    } else if (UUID.test(id || '') && accion === 'foto' && archivo) {
        const { rows } = await db.query(`SELECT foto FROM willaricuy_foro.publicaciones
            WHERE id = $1 AND estado = 'EN_REVISION'`, [id]);
        if (!rows[0]?.foto) throw new Error('No hay una foto pendiente para ese ID.');
        await writeFile(archivo, rows[0].foto, { flag: 'wx', mode: 0o600 });
        console.log('Foto guardada para revisión.');
    } else if (UUID.test(id || '') && accion === 'aprobar') {
        const texto = archivo ? (await readFile(archivo, 'utf8')).trim() : null;
        if (texto !== null && (texto.length < 1 || texto.length > 1000)) {
            throw new Error('El texto público debe tener de 1 a 1000 caracteres.');
        }
        await decidir('APROBADA', texto);
    } else if (UUID.test(id || '') && accion === 'rechazar' && !archivo) {
        await decidir('RECHAZADA', null);
    } else {
        throw new Error('Usa pendientes, ver <id>, foto <id> <archivo>, aprobar <id> [texto.txt] o rechazar <id>.');
    }
} catch (error) {
    console.error(error.code ? `No se pudo completar la revisión (${error.code}).` : error.message);
    process.exitCode = 1;
} finally {
    await db.end();
}
