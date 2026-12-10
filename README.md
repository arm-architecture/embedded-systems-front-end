# Master ESP32 Android App (`master-esp32-app`)

Aplicación nativa de Android desarrollada en Kotlin que combina una **plataforma educativa interactiva de electrónica y microcontroladores** con una **estación de control remoto y telemetría en tiempo real** para el robot con orugas basado en **ESP32-WROVER-CAM (`TrackedRobot`)** mediante su API HTTP.

---

## Arquitectura general: Frontend Android y Backend ESP32

El sistema completo se divide en dos proyectos coordinados:

1. **Frontend Android (`master-esp32-app`)**: Aplicación Kotlin (XML + ViewBinding + MVVM + Coroutines + Retrofit/OkHttp/Gson + WebView + Firebase Auth) que se comunica por HTTP en red local con el robot.
2. **Backend ESP32 (`TrackedRobot`)**: Firmware en Arduino/ESP-IDF para la placa **Freenove ESP32-WROVER-CAM (FNK0060)** con dos servidores HTTP embebidos en FreeRTOS:
   - **Core 0 — Puerto `80` (`web_api.cpp`, prioridad 6)**: API REST JSON para motores (`/cmd`), ventilador PWM (`/fan`) y lecturas del sensor de gas MQ-2 (`/gas`), además de la tarea periódica `gasTelemetryTask` cada 10 s.
   - **Core 1 — Puerto `81` (`camera_server.cpp`, prioridad 5)**: Transmisión de video MJPEG (`/stream`) desde la cámara OV2640 (con respaldo automático a `RGB565` + conversión JPEG por software si el sensor no soporta JPEG nativo).

El backend está disponible en: [https://github.com/arm-architecture/embedded-systems-back-end](https://github.com/arm-architecture/embedded-systems-back-end)

---

## Características del Frontend (`master-esp32-app`)

### 1. Módulos Educativos (Lecciones 01 a 09)
Guías ilustradas paso a paso con soporte bilingüe (inglés y español) y títulos de lección centrados en la parte superior de cada vista:
- **Lesson 01**: Introducción al microcontrolador ESP32.
- **Lesson 02**: Pines GPIO y su propósito.
- **Lesson 03**: Estructura interna y polaridades de la protoboard.
- **Lesson 04**: Circuitos eléctricos, diodos LED y resistencias de protección.
- **Lesson 05**: Zumbadores (*Buzzers*) y diagramas esquemáticos en serie.
- **Lesson 06**: Simbología electrónica (resistencias, baterías, LEDs, interruptores, tierra).
- **Lesson 07**: Interruptores de botón y su mapeo lógico (`HIGH`/`LOW`).
- **Lesson 08**: Conectividad Wi-Fi del ESP32 (Estación y Punto de Acceso AP).
- **Lesson 09**: Arquitectura de transmisión de video y compresión MJPEG en sistemas embebidos.

### 2. Autenticación y Control de Acceso con Firebase (`AuthActivity`)
- **Protección de la Interfaz de Control**: El acceso a la estación de control remoto (`Esp32CameraControlActivity`) está protegido por **Firebase Authentication**.
- **Funcionalidades de Autenticación**:
  - **Iniciar Sesión**: Autenticación segura por correo electrónico y contraseña/PIN.
  - **Registro de Cuenta**: Creación de nueva cuenta con envío automático de correo de verificación (`sendEmailVerification`).
  - **Recuperación por PIN/Correo**: Envío de enlace o PIN de recuperación al correo electrónico registrado (`sendPasswordResetEmail`).
- **Seguridad por Sesión**: Cada vez que se sale de la interfaz de control (hacia el menú o al cerrar la actividad), la sesión se cierra automáticamente (`signOut()`), exigiendo autenticación obligatoria en cada nuevo ingreso.

### 3. Estación de Control Remoto y Telemetría (`Esp32CameraControlActivity`)
- **Panel Superior de Estado y Endpoints (`cardTopStatusHeader`)**: Ubicado de manera prominente en la parte superior de la pantalla de control, muestra en tiempo real la IP actual, el estado devuelto por `/status`, la intensidad de señal (`RSSI`) y las URLs activas para la API REST (Puerto `80`) y la transmisión de video en tiempo real (Puerto `81`), permitiendo al usuario saber exactamente dónde se ejecutan las llamadas y el video.
- **Descubrimiento por Dirección MAC y Tabla ARP (ej. `XX:XX:XX:XX:XX:XX`)**: La aplicación consulta automáticamente la tabla ARP del sistema operativo Linux/Android (`/proc/net/arp`) para resolver la dirección IP real asignada al ESP32 a partir de su dirección MAC conocida (ej. `XX:XX:XX:XX:XX:XX`). Si la entrada no existe aún en la caché ARP, realiza un escaneo de baja latencia en la red inalámbrica local (LAN) para identificar la IP activa y actualizar automáticamente los controles de la aplicación.
- **Configuración de conexión persistente**: Dirección IP del ESP32 y puerto de video (predeterminado `81`) guardados automáticamente en `SharedPreferences`. Los endpoints REST (`/cmd`, `/fan`, `/gas`, `/status`) siempre se dirigen al puerto `80` normalizando el host ingresado (`Esp32CameraRepository.extractHost`).
- **Consulta de Estado y IP (`/status`)**: Al iniciar la interfaz de control o al pulsar el botón *Ver Estado / IP*, la app consulta automáticamente el endpoint `/status` del ESP32 para extraer y actualizar la dirección IP de comunicación en el campo de texto de la UI, asegurando que el usuario sepa exactamente a qué IP está conectado.
- **Streaming de Video MJPEG (`:81/stream`)**: Visualización en tiempo real dentro de un `WebView` configurado con `WebSettings.LOAD_NO_CACHE`. El botón alterna dinámicamente entre **Rojo** (*Iniciar video*) y **Verde** (*Detener video*).
- **Control de Motores Táctil (`D-Pad` + Slider PWM)**:
  - Eventos táctiles de presión (`ACTION_DOWN`) envían `F` (avanzar), `B` (retroceder), `L` (izquierda) o `R` (derecha) con la velocidad seleccionada.
  - Al soltar (`ACTION_UP` o `ACTION_CANCEL`), se envía automáticamente `GET /cmd?dir=S` para detener ambas orugas de inmediato.
  - Barra deslizable (`SeekBar`) de **Velocidad PWM de motores (`0–255`)**, con valor predeterminado `200` (`DEFAULT_SPEED` en `config.h`) persistido localmente.
- **Control de Ventilador Blower 5 V (`GPIO 2`, `/fan`)**:
  - Botón de encendido/apagado rápido y `SeekBar` de ciclo útil PWM directo (`0–255`, donde `0` es apagado y `255` es máximo).
  - Admite pulsación táctil (`ACTION_UP` / `ACTION_STOP`) y arrastre fluido para reducir o aumentar el RPM con precisión.
- **Monitoreo de Sensor de Gas MQ-2 (`/gas`)**:
  - Sondeo automático cada **10 segundos** (sincronizado con `GAS_REPORT_INTERVAL_US` en el ESP32) y botón de actualización manual.
  - Porcentaje calculado de forma uniforme sobre la resolución ADC de **12 bits (`0–4095`)**.
  - Muestra la telemetría completa: `ADC` (`raw`), voltaje en pin (`pin_v`), voltaje estimado del sensor antes del divisor (`sensor_v`) y estado (`NORMAL` / `ALERTA`).
  - Indicador visual progresivo y parpadeo de alerta cuando `alert == true` (`pin_v >= 1.25 V`) o según el porcentaje:
    - **0% – 15%**: Verde (Normal)
    - **16% – 32%**: Amarillo (Precaución)
    - **33% – 50%**: Naranja (Parpadeo lento)
    - **> 50% o `alert == true`**: Rojo (Parpadeo rápido - Alerta crítica)
- **Barra de estado HTTP en vivo**: Muestra la URL activa del stream y la confirmación o mensaje de error de cada comando enviado a `/cmd`, `/fan` y `/gas`.

### 4. Internacionalización (i18n) y Preferencias (`PreferencesActivity`)
- Selector dinámico de idioma entre **Español (`es`)** e **Inglés (`en`)** mediante `AppCompatDelegate.setApplicationLocales`.
- Recursos localizados en `app/src/main/res/values/strings.xml` y `app/src/main/res/values-es/strings.xml`.

---

## Estructura del Proyecto Android

```text
app/src/main/java/com/example/master_esp32_app/
├── data_layer/
│   ├── model/
│   │   ├── DeviceItem.kt
│   │   ├── Esp32StatusResponse.kt     # Modelo JSON de respuesta para /status (IP y estado de red)
│   │   ├── FanControlResponse.kt      # Modelo JSON de respuesta para /fan
│   │   ├── GasSensorResponse.kt       # Modelo JSON de respuesta para /gas (ADC 12 bits)
│   │   └── MotorCommandResponse.kt    # Modelo JSON de respuesta para /cmd
│   ├── network/
│   │   ├── Esp32ApiService.kt         # Endpoints Retrofit (@GET /cmd, /fan, /gas, /status)
│   │   └── Esp32NetworkClient.kt      # Singleton OkHttp + Retrofit + Gson leniente
│   └── repository/
│       └── Esp32CameraRepository.kt   # Búsqueda ARP por MAC (ej. XX:XX:XX:XX:XX:XX), escaneo LAN, normalización de URLs y HTTP
└── ui_layer/
    ├── view_layer/
    │   ├── AuthActivity.kt            # Autenticación Firebase (Email/PIN/Registro)
    │   ├── Esp32CameraControlActivity.kt
    │   ├── MenuActivity.kt
    │   ├── PreferencesActivity.kt
    │   ├── WelcomeActivity.kt
    │   └── Lesson01..09Activities
    └── viewmodel_layer/
        └── Esp32CameraViewModel.kt    # StateFlows, SharedPreferences y corrutinas
```

### Optimización de Red y Sockets LwIP (`Esp32NetworkClient.kt`)
El servidor HTTP del puerto `80` en el ESP32 configura `max_open_sockets = 5` (con `lru_purge_enable = true`) y el servidor de video en el puerto `81` mantiene un socket persistente para MJPEG. Para evitar agotar la pila LwIP del microcontrolador:
- **`Dispatcher` limitado**: `maxRequests = 2` y `maxRequestsPerHost = 2`.
- **Sin reutilización de sockets colgados**: `ConnectionPool(0, 1, TimeUnit.MILLISECONDS)` y encabezado `Connection: close` (emparejado con `Connection: close` en `web_api.cpp`).
- **Timeouts cortos**: `connectTimeout`, `readTimeout` y `writeTimeout` de `2` segundos, con `retryOnConnectionFailure(false)`.
- **Tráfico HTTP plano**: Habilitado en `AndroidManifest.xml` con `android:usesCleartextTraffic="true"` para redes Wi-Fi locales.
- **Gson leniente + `@Keep`**: Protege los modelos JSON ante optimización R8 en compilaciones `release`.

---

## Resumen del Backend ESP32 (`TrackedRobot`)

### Hardware y Asignación de Pines (`config.h`)

| Periférico | GPIO / Recurso | Configuración |
| --- | --- | --- |
| Cámara OV2640 | `XCLK 21`, `SCCB 26/27`, datos `4, 5, 18, 19, 34, 35, 36, 39`, sync `22, 23, 25` | `LEDC Timer 0 / Channel 0` a `10 MHz`, QVGA, framebuffer en PSRAM/DRAM |
| Motores L298N (Dirección A) | `IN1 14`, `IN2 13` | Control bidireccional de oruga A |
| Motores L298N (Dirección B) | `IN3 12`, `IN4 15` | Control bidireccional de oruga B (respetar pines de arranque MTDI/GPIO 15) |
| Motores L298N (Velocidad) | `ENA` y `ENB` compartidos en `GPIO 33` | `LEDC Timer 1 / Channel 2`, PWM `1 kHz`, 8 bits (`0–255`), `DEFAULT_SPEED = 200` |
| Ventilador Foxconn 5 V | `GPIO 2` (PWM) | `LEDC Timer 2 / Channel 4`, PWM `25 kHz`, 8 bits (`FAN_DEFAULT_DUTY = 128`) |
| Sensor de Gas MQ-2 | `GPIO 32` (`ADC1`) | Divisor resistivo `10 kΩ / 10 kΩ`, promedio de 4 muestras cada `10 s`, alerta desde `1.25 V` en pin (~`2.50 V` en sensor) |

---

## Contrato Completo de la API HTTP (Backend ↔ Frontend)

| Endpoint | Método | Parámetros | Respuesta JSON / Contenido | Uso en la App Android |
| --- | --- | --- | --- | --- |
| `http://<ESP32_IP>/cmd` | `GET` | `dir=<F\|B\|L\|R\|S>` (también acepta `forward`, `backward`, `left`, `right`, `stop`), `speed=<0..255>` (opcional, predeterminado `200`) | `{"status":"ok","dir":"F","speed":200}` | D-Pad (`ACTION_DOWN`/`ACTION_UP`) y `SeekBar` de velocidad de motores |
| `http://<ESP32_IP>/fan` | `GET` | `speed=<0..255>` (opcional, predeterminado `128`) | `200 OK`: `{"status":"ok","requested_duty":128,"applied_duty":128}`<br>`400`/`503`: `{"status":"error","message":"..."}` | Botón ON/OFF del ventilador y `SeekBar` PWM (`0–255`) |
| `http://<ESP32_IP>/gas` | `GET` | Ninguno | `{"raw":480,"pin_v":0.39,"sensor_v":0.78,"alert":false}` | Sondeo cada 10 s y botón *Actualizar* en tarjeta MQ-2 |
| `http://<ESP32_IP>/status` | `GET` | Ninguno | `{"status":"ok","ip":"192.168.1.150","rssi":-55}` | Consulta automática de estado y recuperación de IP de comunicación |
| `http://<ESP32_IP>:81/stream` | `GET` | Ninguno | Flujo continuo `multipart/x-mixed-replace;boundary=frame` (JPEG) | `<img src="...">` dentro de `WebView` (`LOAD_NO_CACHE`) |

Todos los endpoints del puerto `80` incluyen encabezados CORS (`Access-Control-Allow-Origin: *`, soporte `OPTIONS`), `Cache-Control: no-store, no-cache, must-revalidate` y `Connection: close`.

---

## Resumen de Corrutinas en Kotlin (*Kotlin Coroutines*)

### ¿Qué son las Corrutinas?
Las **corrutinas** son un marco de trabajo (*framework*) de diseño de software asíncrono y no bloqueante integrado en Kotlin. A diferencia de los hilos (*threads*) tradicionales del sistema operativo —que son pesados y costosos de crear y alternar—, las corrutinas son "hilos ligeros" (*lightweight threads*). Permiten ejecutar miles de tareas concurrentes sobre un número reducido de hilos reales sin bloquear la interfaz de usuario.

### ¿Para qué sirven?
1. **Evitar el bloqueo del hilo principal (*Main Thread / UI Thread*)**: En Android, realizar operaciones de red (como solicitudes HTTP), lectura de archivos o procesamiento pesado en el hilo principal provoca congelamientos de pantalla (*lag*), pérdidas de cuadros y fallos **ANR** (*Application Not Responding*). Las corrutinas permiten suspender la ejecución temporalmente mientras se espera una respuesta E/S y reanudarla sin detener la interfaz visual.
2. **Código asíncrono limpio y secuencial**: Eliminan los llamados *callbacks* anidados (*Callback Hell*) permitiendo escribir código asíncrono mediante funciones de suspensión (`suspend fun`), las cuales se leen de forma secuencial y estructurada.
3. **Concurrencia estructurada (*Structured Concurrency*)**: Garantizan que las tareas asíncronas estén vinculadas al ciclo de vida de componentes como `ViewModel` (`viewModelScope`) o `Activity` (`lifecycleScope`). Si la pantalla se cierra, las tareas pendientes se cancelan automáticamente, previniendo fugas de memoria (*memory leaks*).

### ¿Para qué se utilizan en este proyecto (`master-esp32-app`)?
En esta aplicación, las corrutinas se utilizan ampliamente para gestionar la comunicación asíncrona con el microcontrolador ESP32:
- **Llamadas a la API REST (`Dispatchers.IO`)**: El envío de comandos de motor (`/cmd`), ajuste de ventilador (`/fan`), lectura de gas (`/gas`) y estado (`/status`) se ejecutan fuera del hilo principal usando `withContext(Dispatchers.IO)` y Retrofit.
- **Sondeo periódico de telemetría (*Gas Sensor Polling*)**: Se utiliza un ciclo no bloqueante `while(isActive)` con `delay(10_000L)` en un `Job` de corrutina para consultar el sensor MQ-2 cada 10 segundos de forma eficiente.
- **Escaneo concurrente de red local y tabla ARP**: Para resolver la dirección IP del ESP32 a partir de su dirección MAC (ej. `XX:XX:XX:XX:XX:XX`), se utilizan constructores de corrutinas concurrentes (`coroutineScope` y `async`) que escanean la subred inalámbrica local simultáneamente sin congelar la app.
- **Transmisión reactiva de estado (`StateFlow` & `repeatOnLifecycle`)**: La capa de presentación escucha los cambios emitidos por `Esp32CameraViewModel` mediante corrutinas atadas al ciclo de vida de la vista (`Lifecycle.State.STARTED`).

---

## Compilación y Pruebas (Android)

Ejecutar desde la raíz de `master-esp32-app`:

```bash
# Compilar APK de depuración
./gradlew :app:assembleDebug

# Ejecutar pruebas unitarias (incluye Esp32ApiRepositoryTest)
./gradlew :app:testDebugUnitTest
```
