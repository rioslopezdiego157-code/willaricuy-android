import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import pg from 'pg';

// Cargo el archivo de conexión desde el servidor.
try {
    process.loadEnvFile(new URL('../.env', import.meta.url));
} catch (error) {
    if (error.code !== 'ENOENT') throw error;
}

const variables = process.env;
const certificado = variables.PGSSLROOTCERT?.trim();
const carpetaBackend = fileURLToPath(new URL('../', import.meta.url));

export const db = new pg.Pool({
    host: variables.PGHOST,
    port: Number(variables.PGPORT || 5432),
    database: variables.PGDATABASE,
    user: variables.PGUSER,
    password: variables.PGPASSWORD,
    ssl: variables.PGSSL === 'false' ? false : {
        rejectUnauthorized: true,
        ...(certificado && { ca: readFileSync(resolve(carpetaBackend, certificado)) }),
    },
    max: 5,
    connectionTimeoutMillis: 5000,
});

db.on('error', (error) => {
    console.error('Se cerró una conexión inactiva con PostgreSQL.', error.code || '');
});

export async function transaccion(operacion) {
    const conexion = await db.connect();

    try {
        await conexion.query('BEGIN');
        const resultado = await operacion(conexion);
        await conexion.query('COMMIT');
        return resultado;
    } catch (error) {
        await conexion.query('ROLLBACK');
        throw error;
    } finally {
        conexion.release();
    }
}
