# Amanu

Amanu es un prototipo de seguridad personal para Android. Al activar el modo escucha, la app usa el reconocimiento de voz de Android (`es-BO`) para detectar una palabra clave. Si la reconoce, solicita al servidor que cree y envíe una alerta, con la última ubicación conocida si está disponible. Después, la app envía fragmentos de audio WAV al servidor para su análisis.

Este repositorio contiene solo el cliente Android: no incluye el servidor de alertas ni el modelo de análisis. Amanu no sustituye a los servicios de emergencia.

## Requisitos

- Android Studio con soporte para Android Gradle Plugin 8.12.3, o las herramientas de línea de comandos del SDK de Android.
- JDK 17 y Android SDK Platform 36. El proyecto incluye el Gradle Wrapper (Gradle 8.13).
- Un dispositivo o emulador con Android 7.0 (API 24) o posterior; para probar el flujo completo, necesita micrófono, un servicio de reconocimiento de voz disponible y un método de autenticación compatible configurado.
- Un servidor compatible accesible desde el dispositivo o emulador para probar el registro, las alertas y el análisis de audio.

## Configuración e instalación

1. Clona el repositorio y abre la carpeta `violence-detection` en Android Studio:

   ```bash
   git clone https://github.com/nukkua/violence-detection.git
   cd violence-detection
   ```

2. Ajusta el valor de `BASE_URL` en [`app/build.gradle.kts`](app/build.gradle.kts) para apuntar a tu servidor. Conserva la barra final de la URL. La configuración de red solo permite HTTP sin cifrar para el host local que ya figura en [`network_security_config.xml`](app/src/main/res/xml/network_security_config.xml). Usa HTTPS o, solo para pruebas locales, ajusta esa excepción al host de prueba si cambias de host y sigues usando HTTP.
3. Sincroniza Gradle, selecciona un dispositivo o emulador y ejecuta el módulo `app`. Como alternativa, configura `ANDROID_HOME` o `sdk.dir` en `local.properties` y ejecuta desde la raíz:

   ```bash
   ./gradlew :app:assembleDebug
   ./gradlew :app:installDebug
   ```

El contrato HTTP del cliente está en [`AmanuApi.kt`](app/src/main/java/com/example/amanu/network/AmanuApi.kt): `POST /users` registra el perfil, `POST /alerts` crea una alerta, `POST /alerts/{id}/send` solicita su envío y `POST /predict` recibe audio WAV como datos multipart para su análisis. Usa un servidor de pruebas y datos ficticios: el flujo envía al servidor datos del perfil, texto reconocido, audio y, si está disponible, ubicación.

## Uso

1. Abre Amanu, completa el registro y autentícate con un método admitido por el dispositivo.
2. En **Ajustes → Palabra clave**, personaliza la frase de activación. Si no configuras una, el servicio escucha «alerta».
3. Concede acceso al micrófono y habilita las notificaciones antes de pulsar **Activar Modo Escucha**. El permiso de ubicación es opcional.
4. En un entorno de pruebas, di la frase para comprobar el flujo de alerta. El modo escucha muestra una notificación mientras el servicio está activo. Pulsa **Detener** si quieres salir del modo escucha antes de activar la alerta.

## Tecnologías y estructura

La interfaz está escrita en Kotlin con Jetpack Compose, Material 3 y Navigation Compose. AndroidX Biometric gestiona la autenticación y Preferences DataStore almacena las preferencias locales. El cliente HTTP usa Retrofit, OkHttp y Moshi.

El código Kotlin de `app` está en [`app/src/main/java/com/example/amanu/`](app/src/main/java/com/example/amanu/):

| Ruta | Contenido |
| --- | --- |
| `navigation/`, `splash/`, `onboarding/`, `auth/`, `biometric/` | Navegación, registro y desbloqueo. |
| `home/`, `settings/`, `keyword/`, `permissions/` | Pantalla principal y configuración del modo escucha. |
| `listening/` | Servicio en primer plano, reconocimiento de voz y captura de WAV. |
| `data/`, `network/` | Preferencias, modelos de datos y cliente de la API. |
| `ui/theme/` | Colores, tipografía y tema de Compose. |

Los recursos de Android están en [`app/src/main/res/`](app/src/main/res/). Para ejecutar las pruebas unitarias, usa `./gradlew :app:testDebugUnitTest`; para las instrumentadas, `./gradlew :app:connectedDebugAndroidTest` con un dispositivo o emulador conectado.
