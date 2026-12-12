BEGIN;

-- Este esquema conecta el prototipo sin cambiar el modelo del resto del equipo.
CREATE SCHEMA IF NOT EXISTS willaricuy_comunidad;
REVOKE ALL ON SCHEMA willaricuy_comunidad FROM PUBLIC;

CREATE TABLE IF NOT EXISTS willaricuy_comunidad.instalacion (
    credencial_hash text PRIMARY KEY CHECK (char_length(credencial_hash) = 64),
    participa boolean NOT NULL DEFAULT false,
    latitud double precision CHECK (latitud BETWEEN -90 AND 90),
    longitud double precision CHECK (longitud BETWEEN -180 AND 180),
    ubicacion_hasta timestamptz,
    token_fcm text,
    actualizada_en timestamptz NOT NULL DEFAULT now(),
    CHECK ((latitud IS NULL) = (longitud IS NULL)),
    CHECK ((latitud IS NULL) = (ubicacion_hasta IS NULL))
);

CREATE TABLE IF NOT EXISTS willaricuy_comunidad.alerta (
    alerta_id uuid PRIMARY KEY,
    emisor_hash text NOT NULL REFERENCES willaricuy_comunidad.instalacion(credencial_hash),
    latitud double precision CHECK (latitud BETWEEN -90 AND 90),
    longitud double precision CHECK (longitud BETWEEN -180 AND 180),
    creada_en timestamptz NOT NULL DEFAULT now(),
    expira_en timestamptz NOT NULL DEFAULT now() + interval '1 hour',
    cancelada_en timestamptz,
    CHECK ((latitud IS NULL) = (longitud IS NULL))
);

CREATE TABLE IF NOT EXISTS willaricuy_comunidad.destinatario (
    alerta_id uuid NOT NULL REFERENCES willaricuy_comunidad.alerta(alerta_id) ON DELETE CASCADE,
    receptor_hash text NOT NULL REFERENCES willaricuy_comunidad.instalacion(credencial_hash),
    respuesta text NOT NULL DEFAULT 'PENDIENTE'
        CHECK (respuesta IN ('PENDIENTE', 'ACEPTADA', 'RECHAZADA')),
    proximo_aviso_en timestamptz DEFAULT now(),
    intentos_aviso integer NOT NULL DEFAULT 0,
    PRIMARY KEY (alerta_id, receptor_hash)
);

CREATE INDEX IF NOT EXISTS comunidad_alertas_por_emisor
    ON willaricuy_comunidad.alerta (emisor_hash, creada_en DESC);

CREATE INDEX IF NOT EXISTS comunidad_alertas_por_receptor
    ON willaricuy_comunidad.destinatario (receptor_hash, alerta_id);

CREATE INDEX IF NOT EXISTS comunidad_avisos_pendientes
    ON willaricuy_comunidad.destinatario (proximo_aviso_en)
    WHERE respuesta = 'PENDIENTE' AND proximo_aviso_en IS NOT NULL;

-- Las tablas se consultan desde el backend con el rol que aplica la migración.
ALTER TABLE willaricuy_comunidad.instalacion ENABLE ROW LEVEL SECURITY;
ALTER TABLE willaricuy_comunidad.alerta ENABLE ROW LEVEL SECURITY;
ALTER TABLE willaricuy_comunidad.destinatario ENABLE ROW LEVEL SECURITY;

COMMIT;
