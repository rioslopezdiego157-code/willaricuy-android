# Backend de alertas comunitarias

Android consulta esta API y el servidor se conecta a PostgreSQL. Este módulo usa Node.js 22 o superior.

## Conectar la base de datos

Desde la carpeta `backend`, revisa que exista `.env`. Si falta, copia `.env.example` a `.env` y rellena las variables `PGHOST`, `PGPORT`, `PGDATABASE`, `PGUSER` y `PGPASSWORD`. Git ignora el archivo con los valores reales.

```powershell
npm.cmd ci
npm.cmd run db:verificar
```

`db:verificar` comprueba la conexión con una consulta de lectura e indica si la migración está instalada. Para Supabase, usa `PGSSL=true` y `PGSSLROOTCERT=prod-ca-2021.crt`. El certificado incluido es el que publica Supabase para verificar sus conexiones. `PGSSLROOTCERT` también acepta una ruta absoluta o relativa a `backend`. [Certificado de Supabase](https://supabase.com/docs/guides/integrations/build-a-supabase-oauth-integration/database-token-access-for-trusted-partners#step-4-connect)

Aplica la migración cuando quieras crear las tablas y luego arranca el servidor.

```powershell
npm.cmd run db:migrar
npm.cmd start
```

El archivo [001_alertas_comunitarias.sql](sql/001_alertas_comunitarias.sql) crea las tablas en `willaricuy_comunidad` y se puede aplicar nuevamente. Usa para la API el mismo rol que instaló la migración. Verifica el estado en [http://127.0.0.1:3000/api/salud](http://127.0.0.1:3000/api/salud).

## Abrir la app con este backend

Desde la raíz de Android, esta compilación de depuración conecta el emulador a la API local.

```powershell
.\gradlew.bat assembleDebug -PAPI_COMUNITARIA_URL=http://10.0.2.2:3000
```

Con un teléfono conectado por ADB, usa `adb reverse tcp:3000 tcp:3000` y compila con `-PAPI_COMUNITARIA_URL=http://127.0.0.1:3000`. Para instalar la app fuera de ese entorno, publica la API detrás de un proxy HTTPS y compila con la URL pública HTTPS. Para probar entre dos instalaciones, habilita la recepción en una y emite una alerta desde la otra, con ambas ubicaciones dentro del radio de 1 km.

## Activar los avisos FCM

1. Registra la app Android `com.example.willaricuy` en Firebase y coloca su `google-services.json` en `app/`.
2. Habilita Firebase Cloud Messaging API para el proyecto. En el backend configura `FIREBASE_PROJECT_ID` y credenciales de aplicación de Google con permiso de envío. Si usas un archivo de cuenta de servicio, guárdalo fuera del repositorio y señala su ruta en `GOOGLE_APPLICATION_CREDENTIALS`. [Configuración de FCM HTTP v1](https://firebase.google.com/docs/cloud-messaging/send/v1-api)
3. Reinicia el backend, instala la app, concede permiso para avisos y activa la recepción. Para recibir avisos por FCM, el dispositivo tiene que poder conectarse a Google Play Services.

La bandeja funciona con la API aunque no se haya configurado Firebase o se retrase un aviso. El aviso lleva un ID y la app consulta el estado al abrirlo.

## Dónde está cada parte

- [servidor.js](src/servidor.js) recibe las solicitudes y valida sus datos.
- [servicio.js](src/servicio.js) reúne las operaciones de emisión, recepción, respuesta y cancelación.
- [consultas.js](src/consultas.js) contiene las consultas parametrizadas que ejecuta PostgreSQL.
- [notificaciones.js](src/notificaciones.js) toma los avisos pendientes, llama a Firebase y programa reintentos.
- [db.js](src/db.js) lee la configuración y abre las conexiones a PostgreSQL.

El prototipo identifica cada instalación con una credencial aleatoria. La base guarda el resumen de esa credencial. La cuenta del usuario se podrá integrar cuando esté listo el módulo de autenticación. La participación necesita actualizar su posición cada 15 minutos. Una alerta vence en una hora o al cancelarla. El emisor ve la ubicación que compartió. Quien acepta ve una ubicación aproximada. El proceso de limpieza elimina coordenadas vencidas y retira el registro de la alerta 24 horas después de finalizar.
