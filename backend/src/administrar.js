import { readFile } from 'node:fs/promises';
import { db } from './db.js';
import { consultas } from './consultas.js';

try {
    const accion = process.argv[2];

    if (accion === 'migrar') {
        for (const archivo of ['001_alertas_comunitarias.sql', '002_foro_comunitario.sql', '003_cuenta_privacidad.sql', '004_foro_cuenta_unica.sql']) {
            const sql = await readFile(new URL(`../sql/${archivo}`, import.meta.url), 'utf8');
            await db.query(sql);
            console.log(`Migración aplicada: ${archivo}.`);
        }
    } else if (accion === 'verificar') {
        const { rows } = await db.query(consultas.verificar);
        console.log('Conexión a PostgreSQL verificada.');
        console.log(rows[0].migracion ? 'Migración comunitaria instalada.' : 'Migración comunitaria pendiente.');
        const { rows: [estado] } = await db.query(`SELECT
            to_regclass('willaricuy_foro.publicaciones') IS NOT NULL AS foro,
            to_regclass('willaricuy_cuenta.usuario') IS NOT NULL AS cuenta,
            EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema='willaricuy_foro'
                AND table_name='publicaciones' AND column_name='usuario_id') AS integracion`);
        console.log(estado.foro ? 'Migración del foro instalada.' : 'Migración del foro pendiente.');
        console.log(estado.cuenta ? 'Migración de cuenta instalada.' : 'Migración de cuenta pendiente.');
        console.log(estado.integracion ? 'Integración de cuenta única instalada.' : 'Integración de cuenta única pendiente.');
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
