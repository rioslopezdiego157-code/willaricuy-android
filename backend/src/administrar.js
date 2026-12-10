import { readFile } from 'node:fs/promises';
import { db } from './db.js';
import { consultas } from './consultas.js';

try {
    const accion = process.argv[2];

    if (accion === 'migrar') {
        const sql = await readFile(new URL('../sql/001_alertas_comunitarias.sql', import.meta.url), 'utf8');
        await db.query(sql);
        console.log('Migración de alertas comunitarias aplicada.');
        const cuenta = await readFile(new URL('../sql/002_cuenta_privacidad.sql', import.meta.url), 'utf8');
        await db.query(cuenta);
        console.log('Migración de cuenta y privacidad aplicada.');
    } else if (accion === 'verificar') {
        const { rows } = await db.query(consultas.verificar);
        console.log('Conexión a PostgreSQL verificada.');
        console.log(rows[0].migracion ? 'Migración comunitaria instalada.' : 'Migración comunitaria pendiente.');
        const cuenta = await db.query("SELECT to_regclass('willaricuy_cuenta.usuario') IS NOT NULL AS migracion");
        console.log(cuenta.rows[0].migracion ? 'Migración de cuenta instalada.' : 'Migración de cuenta pendiente.');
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
