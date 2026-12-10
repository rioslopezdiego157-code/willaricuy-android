# Willaricuy

Aplicación Android de acompañamiento y ayuda ante situaciones de violencia, desarrollada en Kotlin con interfaces XML.

## Funciones actuales

- Inicio con **Emergencia**, **Pedir ayuda** y acceso a la bandeja de alertas. La navegación principal reúne **Inicio**, **Guía** y **Perfil**.
- Emisión, recepción y cancelación de alertas comunitarias. Los receptores pueden aceptar o rechazar la solicitud y consultar la zona aproximada en el mapa al aceptar.
- Perfil y configuración de privacidad, notificaciones e idioma, con preferencias guardadas en el teléfono. La cuenta es opcional y las funciones de emergencia siguen disponibles como invitado.
- Opción **Ocultar**, que muestra una vista discreta con fecha y hora.

El proyecto está en desarrollo. El módulo de cuenta, perfil y privacidad añade registro, inicio/cierre de sesión, edición de alias, PIN local y respaldo voluntario de contactos; requiere configurar la API y aplicar la migración 002 en una base de pruebas. Para probar las alertas, cada instalación usa su propia credencial y la disponibilidad como receptor se activa desde la bandeja. La aplicación consulta la API del backend, que se conecta a PostgreSQL.

## Tecnologías

Kotlin, layouts XML, AppCompat y SharedPreferences. El mapa usa OpenStreetMap y los avisos usan Firebase Cloud Messaging cuando está configurado. Compatible con Android 5.0 (API 21) o superior.

## Ejecutar el proyecto

1. Abre la carpeta `WillaricuyAndroid` en Android Studio.
2. Selecciona **JDK 17** en la configuración de Gradle e instala **Android SDK Platform 33**.
3. Sincroniza el proyecto con Gradle.
4. Selecciona un emulador o teléfono y pulsa **Run**.

Para generar el APK de depuración desde PowerShell con JDK 17 configurado:

```powershell
.\gradlew.bat assembleDebug
```

El APK se genera en `app/build/outputs/apk/debug/app-debug.apk`.

Para usar las alertas, configura la URL de la API al compilar. El [README del backend](backend/README.md) explica la conexión a PostgreSQL, la migración, la compilación para el emulador y los avisos con Firebase.

## Estructura

- `app/src/main/java/com/example/willaricuy/`: pantallas y comportamiento de la aplicación.
- `app/src/main/java/com/example/willaricuy/alertas/`: conexión con la API y recepción de avisos del módulo de alertas comunitarias.
- `app/src/main/res/`: diseños, textos, colores, imágenes y fuentes.
- `backend/`: API, conexión a PostgreSQL, consultas y migración de alertas comunitarias.
- `gradle/`: configuración del Gradle Wrapper.
- `licencias/`: licencias de las fuentes Inter y Nunito.

### Configuración inicial (cuenta y privacidad)

Desde la primera apertura mediante el icono de Willaricuy se muestra un asistente de cuatro pasos: bienvenida, cuenta (registro/inicio de sesión o invitado), contactos de confianza, y PIN/preferencias/pantalla discreta. Usa las pantallas existentes y la paleta compartida. Se puede saltar todo desde cualquier paso con «Ir a Inicio ahora», sin requerir conexión ni cuenta; el avance se conserva localmente y al terminar no vuelve a aparecer. El respaldo de los contactos en el asistente se solicita explícitamente después de agregarlos y solo aparece con consentimiento vigente; recuperar agrega sin eliminar contactos locales.

Pruebas en un emulador de desarrollo (sin datos reales):
1. Primera apertura: comprobar «Ir a Inicio ahora», sin backend ni sesión. Verificar que Inicio y el menú de ayuda se abren sin registrarse. No efectuar llamadas reales.
2. Primera apertura con backend: crear cuenta de prueba, alternar registro/login si procede, comprobar que al regresar con sesión válida se muestran los contactos. Cancelar el formulario no debe avanzar.
3. Añadir un contacto ficticio desde el gestor; verificar el contador. Sin consentimiento, los botones de respaldo/recuperación no aparecen. Con consentimiento, respaldar mediante confirmación y recuperar sin duplicar.
4. Configurar PIN opcional, comprobar la pantalla discreta y elegir preferencias; finalizar y volver a abrir para verificar que el asistente no se repite. Comprobar que Perfil permite cambiar las opciones.
5. Girar el emulador en cada paso y confirmar que se conserva el avance. Probar el botón Atrás y omitir contactos y PIN.
