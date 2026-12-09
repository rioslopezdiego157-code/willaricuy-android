import { readFile } from 'node:fs/promises';
import { db } from './db.js';
import { consultas } from './consultas.js';

try {
    const accion = process.argv[2];

    if (accion === 'migrar') {
        const sql = await readFile(new URL('../sql/001_alertas_comunitarias.sql', import.meta.url), 'utf8');
        await db.query(sql);
        console.log('Migración de alertas comunitarias aplicada.');
    } else if (accion === 'verificar') {
        const { rows } = await db.query(consultas.verificar);
        console.log('Conexión a PostgreSQL verificada.');
        console.log(rows[0].migracion ? 'Migración instalada.' : 'Migración pendiente.');
    }
} catch (error) {
    if (/tenant\/user.*not found/i.test(error.message)) {
        console.error('El pooler de Supabase no encontró el proyecto o usuario configurado.');
    } else {
        console.error('No se pudo completar la operación de PostgreSQL.', error.code || '');
    }
    process.exitCode = 1;
} finally {
    await db.end();
}
