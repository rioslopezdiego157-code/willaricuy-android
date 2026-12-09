// Aquí quedan las consultas SQL. Los valores de la app pasan como parámetros.
export const consultas = {
    verificar: `
        SELECT to_regclass('willaricuy_comunidad.destinatario') IS NOT NULL AS migracion
    `,

    registrarInstalacion: `
        INSERT INTO willaricuy_comunidad.instalacion (credencial_hash)
        VALUES ($1)
        ON CONFLICT DO NOTHING
    `,

    habilitarParticipacion: `
        INSERT INTO willaricuy_comunidad.instalacion (
            credencial_hash, participa, latitud, longitud, token_fcm, ubicacion_hasta
        )
        VALUES ($1, true, $2, $3, $4, now() + interval '15 minutes')
        ON CONFLICT (credencial_hash) DO UPDATE SET
            participa = true,
            latitud = EXCLUDED.latitud,
            longitud = EXCLUDED.longitud,
            token_fcm = CASE WHEN $5 THEN EXCLUDED.token_fcm ELSE instalacion.token_fcm END,
            ubicacion_hasta = EXCLUDED.ubicacion_hasta,
            actualizada_en = now()
        RETURNING participa AS activo, ubicacion_hasta AS "expiraEn"
    `,

    pausarParticipacion: `
        UPDATE willaricuy_comunidad.instalacion
        SET participa = false, latitud = NULL, longitud = NULL,
            token_fcm = NULL, ubicacion_hasta = NULL, actualizada_en = now()
        WHERE credencial_hash = $1
    `,

    actualizarToken: `
        UPDATE willaricuy_comunidad.instalacion
        SET token_fcm = $2, actualizada_en = now()
        WHERE credencial_hash = $1 AND participa AND ubicacion_hasta > now()
    `,

    bloquearEmisor: `
        SELECT 1 FROM willaricuy_comunidad.instalacion WHERE credencial_hash = $1 FOR UPDATE
    `,

    buscarAlertaExistente: `
        SELECT emisor_hash FROM willaricuy_comunidad.alerta WHERE alerta_id = $1
    `,

    contarAlertasRecientes: `
        SELECT count(*)::integer AS cantidad
        FROM willaricuy_comunidad.alerta
        WHERE emisor_hash = $1 AND creada_en > now() - interval '5 minutes'
    `,

    crearAlerta: `
        INSERT INTO willaricuy_comunidad.alerta (alerta_id, emisor_hash, latitud, longitud)
        VALUES ($2, $1, $3, $4)
        ON CONFLICT DO NOTHING
    `,

    // Uso la distancia en línea recta para elegir hasta 30 instalaciones a 1 km.
    elegirDestinatarios: `
        WITH distancias AS (
            SELECT credencial_hash,
                12742017.6 * asin(sqrt(least(1.0,
                    power(sin(radians(latitud - $3::float8) / 2), 2) +
                    cos(radians($3::float8)) * cos(radians(latitud)) *
                    power(sin(radians(longitud - $4::float8) / 2), 2)
                ))) AS metros
            FROM willaricuy_comunidad.instalacion
            WHERE credencial_hash <> $1 AND participa AND ubicacion_hasta > now()
        )
        INSERT INTO willaricuy_comunidad.destinatario (alerta_id, receptor_hash)
        SELECT $2, credencial_hash FROM distancias
        WHERE metros <= 1000
        ORDER BY metros, credencial_hash
        LIMIT 30
    `,

    // Solo el emisor ve su ubicación precisa. Si alguien acepta, ve una zona aproximada.
    alertasVisibles: `
        SELECT a.alerta_id AS id, a.creada_en AS "creadaEn", a.expira_en AS "expiraEn",
            CASE WHEN a.cancelada_en IS NOT NULL THEN 'CANCELADA'
                WHEN a.expira_en <= now() THEN 'EXPIRADA' ELSE 'ACTIVA' END AS estado,
            d.respuesta,
            CASE WHEN a.cancelada_en IS NULL AND a.expira_en > now() THEN
                CASE WHEN a.emisor_hash = $1 THEN a.latitud
                    WHEN d.respuesta = 'ACEPTADA' THEN round(a.latitud::numeric, 2)::float8 END
            END AS latitud,
            CASE WHEN a.cancelada_en IS NULL AND a.expira_en > now() THEN
                CASE WHEN a.emisor_hash = $1 THEN a.longitud
                    WHEN d.respuesta = 'ACEPTADA' THEN round(a.longitud::numeric, 2)::float8 END
            END AS longitud,
            CASE WHEN a.emisor_hash = $1 THEN (
                SELECT count(*)::integer FROM willaricuy_comunidad.destinatario x
                WHERE x.alerta_id = a.alerta_id
            ) END AS destinatarios,
            CASE WHEN a.emisor_hash = $1 THEN (
                SELECT count(*)::integer FROM willaricuy_comunidad.destinatario x
                WHERE x.alerta_id = a.alerta_id AND x.respuesta = 'ACEPTADA'
            ) END AS aceptadas
        FROM willaricuy_comunidad.alerta a
        LEFT JOIN willaricuy_comunidad.destinatario d
            ON d.alerta_id = a.alerta_id AND d.receptor_hash = $1
        LEFT JOIN willaricuy_comunidad.instalacion i ON i.credencial_hash = d.receptor_hash
        WHERE (
            (a.emisor_hash = $1 AND $3 <> 'recibidas')
            OR (i.participa AND $3 <> 'emitidas')
        ) AND ($2::uuid IS NULL OR a.alerta_id = $2)
        ORDER BY a.creada_en DESC, a.alerta_id DESC
        LIMIT 50
    `,

    bloquearAlerta: `
        SELECT a.cancelada_en IS NULL AND a.expira_en > now() AS activa, d.respuesta
        FROM willaricuy_comunidad.alerta a
        LEFT JOIN willaricuy_comunidad.destinatario d
            ON d.alerta_id = a.alerta_id AND d.receptor_hash = $1
        LEFT JOIN willaricuy_comunidad.instalacion i ON i.credencial_hash = d.receptor_hash
        WHERE a.alerta_id = $2 AND (a.emisor_hash = $1 OR i.participa)
        FOR UPDATE OF a
    `,

    responderAlerta: `
        UPDATE willaricuy_comunidad.destinatario d
        SET respuesta = $3, proximo_aviso_en = NULL
        FROM willaricuy_comunidad.instalacion i
        WHERE d.receptor_hash = $1 AND d.alerta_id = $2
            AND i.credencial_hash = d.receptor_hash AND i.participa
    `,

    cancelarAlerta: `
        UPDATE willaricuy_comunidad.alerta
        SET cancelada_en = now(), latitud = NULL, longitud = NULL
        WHERE emisor_hash = $1 AND alerta_id = $2 AND cancelada_en IS NULL AND expira_en > now()
    `,

    // Reservo cada aviso para evitar que dos instancias envíen el mismo lote a la vez.
    reservarAvisos: `
        WITH pendientes AS (
            SELECT d.alerta_id, d.receptor_hash, i.token_fcm, a.expira_en
            FROM willaricuy_comunidad.destinatario d
            JOIN willaricuy_comunidad.alerta a USING (alerta_id)
            JOIN willaricuy_comunidad.instalacion i ON i.credencial_hash = d.receptor_hash
            WHERE d.proximo_aviso_en <= now() AND d.intentos_aviso < 10
                AND d.respuesta = 'PENDIENTE' AND i.participa AND i.token_fcm IS NOT NULL
                AND a.cancelada_en IS NULL AND a.expira_en > now()
            ORDER BY d.proximo_aviso_en
            LIMIT 10 FOR UPDATE OF d SKIP LOCKED
        )
        UPDATE willaricuy_comunidad.destinatario d
        SET intentos_aviso = d.intentos_aviso + 1,
            proximo_aviso_en = now() + interval '90 seconds'
        FROM pendientes p
        WHERE d.alerta_id = p.alerta_id AND d.receptor_hash = p.receptor_hash
        RETURNING d.alerta_id, d.receptor_hash, d.intentos_aviso, p.token_fcm, p.expira_en
    `,

    actualizarAviso: `
        UPDATE willaricuy_comunidad.destinatario
        SET proximo_aviso_en = now() + $3::integer * interval '1 second'
        WHERE alerta_id = $1 AND receptor_hash = $2 AND intentos_aviso = $4
            AND respuesta = 'PENDIENTE'
    `,

    retirarTokenVencido: `
        UPDATE willaricuy_comunidad.instalacion SET token_fcm = NULL
        WHERE credencial_hash = $1 AND token_fcm = $2
    `,

    depurarDatos: `
        UPDATE willaricuy_comunidad.alerta SET latitud = NULL, longitud = NULL
        WHERE expira_en <= now() AND latitud IS NOT NULL;

        UPDATE willaricuy_comunidad.instalacion
        SET latitud = NULL, longitud = NULL, ubicacion_hasta = NULL
        WHERE ubicacion_hasta <= now();

        DELETE FROM willaricuy_comunidad.alerta
        WHERE coalesce(cancelada_en, expira_en) < now() - interval '24 hours';

        DELETE FROM willaricuy_comunidad.instalacion i
        WHERE actualizada_en < now() - interval '30 days'
            AND NOT EXISTS (SELECT 1 FROM willaricuy_comunidad.alerta a
                WHERE a.emisor_hash = i.credencial_hash)
            AND NOT EXISTS (SELECT 1 FROM willaricuy_comunidad.destinatario d
                WHERE d.receptor_hash = i.credencial_hash);
    `,
};
