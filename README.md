# StockMulti (Multi-Tienda)

Aplicación Android para controlar el inventario de una cadena con varias sucursales y una bodega. Cada persona entra con su rol (Operador, Encargado o Gerencia) y ve solo las pantallas de su trabajo. La app se conecta a un servidor en la nube que guarda toda la información.

Proyecto de la asignatura **Desarrollo de Aplicaciones Móviles** (Duoc UC), realizado para la empresa **BexAI**.

**Integrantes:** Andrés Cereño · Diego Rivera

---

## 📱 Cómo probar la app (guía para cualquier persona)

No necesitas saber de programación ni usar GitHub. Solo necesitas un teléfono **Android 7.0 o superior** con internet. Te llegará un archivo llamado **`app-release.apk`**: ese archivo es la aplicación. Este archivo tambien se encuentra en la columna derecha de este repositorio donde dice Releases: StockMulti v1.0

### Paso 1. Instalar la app

1. Abre el archivo `app-release.apk` en tu teléfono (desde WhatsApp, Drive, el correo o la carpeta Descargas).
2. Si Android te dice que **"por seguridad no se permite instalar apps de esta fuente"**, toca **Ajustes** y activa **"Permitir desde esta fuente"**. Luego vuelve atrás y toca **Instalar**.
3. Si aparece un aviso de Play Protect, toca **"Instalar de todos modos"**. La app no está en la Play Store porque es un proyecto académico.
4. Toca **Abrir** cuando termine.

> **Si dice "No se instaló la app debido a un conflicto con un paquete":** ya tienes instalada otra versión de StockMulti. Desinstálala (mantén presionado el ícono y elige *Desinstalar*) y vuelve a instalar el APK.

### Paso 2. Ten paciencia la primera vez ⏳

El servidor está en la nube, en un plan gratuito que se **"duerme" cuando nadie lo usa**. Por eso:

- **El primer inicio de sesión puede tardar entre 1 y 2 minutos.** Es normal. No cierres la app ni toques varias veces el botón: espera a que cargue.
- Si aparece un error de conexión, espera un momento y **vuelve a intentar**. El segundo intento suele funcionar.
- Cuando el servidor ya despertó, todo funciona rápido.
- La app necesita **internet** (Wi-Fi o datos móviles). **Sin internet no se puede iniciar sesión ni usar la app**, porque toda la información está en el servidor.

### Paso 3. Iniciar sesión

Usa una de estas cuentas de prueba (la contraseña es la misma para todas):

| Rol | Correo | Contraseña |
|---|---|---|
| Operador | `operador@stockmulti.com` | `opedemo123` |
| Encargado (Sucursal Centro) | `encargado@stockmulti.com` | `opedemo123` |
| Encargado (Sucursal Norte) | `encargado.norte@stockmulti.com` | `opedemo123` |
| Gerencia | `gerencia@stockmulti.com` | `opedemo123` |
| Administrador | `admin@stockmulti.com` | `opedemo123` |

### Paso 4. Probar el escáner

- Al abrir la cámara por primera vez, toca **Permitir** para dar acceso.
- No necesitas productos reales: abre el archivo **[`docs/codigos-de-prueba.pdf`](docs/codigos-de-prueba.pdf)**. Trae los códigos de barras de los 12 productos de la app y los QR de las cajas. Puedes escanearlos desde la pantalla de otro dispositivo o impresos.
- Si un código no se lee, usa el botón **Código manual** y escríbelo.
- **Recepción de cajas:** entra con el Operador, elige la sucursal **Sucursal Centro** y escanea el QR **`DSP-0042`** (respaldo: `DSP-0043`). Cada caja se puede recibir una sola vez.
**Productos de prueba** (los mismos códigos están en el PDF):

| Producto | Código |
|---|---|
| Cuaderno universitario 100 hojas | `7800000000016` |
| Lápiz grafito HB | `7800000000023` |
| Resma de papel carta 500 hojas | `7800000000030` |
| Café Tostado Grano 500g | `7800000000047` |
| Aceite Maravilla 1L | `7800000000054` |
| Detergente Líquido 3L | `7800000000061` |
| Arroz Grado 1 1kg | `7800000000078` |
| Leche Entera 1L | `7800000000085` |
| Jabón Líquido Antibacterial 500ml | `7800000000092` |
| Pegamento en barra | `7800000000108` |
| Corrector líquido | `7800000000115` |
| Goma de borrar | `7800000000122` |

- Si escaneas un producto con código de barras real de comida, por ejemplo `3017620422003`, la hoja de cantidad muestra una tarjeta con datos de **Open Food Facts** (nombre, marca, tamaño y Nutri-Score).

---

## Funcionalidades por rol

### Operador
- **Elegir sucursal** antes de trabajar.
- **Escáner** con la cámara (códigos de barras y QR) para registrar **entradas, salidas y ajustes**. El ajuste exige un motivo.
- **Código manual** cuando el código no se puede leer, y **linterna** para lugares oscuros.
- **Conteo masivo** de los productos de la sucursal, enviado al encargado.
- **Recepción de cajas**: escanea el código del despacho (por ejemplo `DSP-0042`), registra lo recibido y marca las unidades dañadas con su motivo. Solo las unidades buenas entran al stock.

### Encargado
- **Stock** de su sucursal con filtros y **declaración de reposición** a gerencia.
- **Diferencias** del último conteo (faltantes y sobrantes).
- **Alertas**: cajas por revisar, conteos por aprobar o rechazar, productos bajo el mínimo, ajustes recientes y estado de reposiciones.

### Gerencia
- **Panel** con el stock total de la red, alertas, movimientos y reportes PDF.
- **Stock** global con el detalle por sucursal y edición del stock mínimo.
- **Alertas**: aprueba o rechaza reposiciones, crea despachos y marca alertas como revisadas.
- **Historial** de movimientos con filtros y exportación a PDF.
- **Tiendas habilitadas**: activar, desactivar y registrar sucursales.

### Administrador
- Gestión de usuarios y sus accesos.

---

## Arquitectura

```
App Android (Kotlin + Compose)  ──HTTPS──▶  Backend Spring Boot (Render)  ──▶  PostgreSQL (Render)
        │                                              │
        └── Room (copia local)                         └── Swagger (documentación de la API)
        └── Open Food Facts (API externa pública)
```

### App Android
Patrón **MVVM**: **View → ViewModel → Repositorio**, con las validaciones en una capa aparte.

- **Vista (Composable):** solo muestra el estado y avisa las acciones del usuario.
- **ViewModel:** mantiene el estado en `StateFlow` y llama a los repositorios. Cada formulario (hojas y diálogos) tiene su propio ViewModel en `viewmodel/formularios/`.
- **Validaciones:** toda la lógica de validación está en `util/Validaciones.kt`, fuera de las vistas.
- **Repositorio / DAO:** hablan con el backend por **Retrofit** y guardan una copia en **Room** para consultar rápido (por ejemplo, el escáner busca el producto en Room).
- **Errores:** las corrutinas usan un `CoroutineExceptionHandler` común; si algo falla la app avisa en vez de cerrarse.

```
app/src/main/java/com/bexai/multitienda/
├── model/        Entidades y clases de datos
├── data/         DAO, repositorios y base local (Room)
├── service/      Retrofit (backend), OpenFoodApi (API externa) y DTO
├── viewmodel/    ViewModels por rol y formularios/
├── ui/           Vistas (Compose), navegación y tema
└── util/         Validaciones, PDF
```

### Backend
- **Spring Boot 4 / Java 21** con API REST bajo `/api/**`.
- **PostgreSQL**; las tablas se crean solas al iniciar.
- Autenticación con **JWT**: todas las rutas `/api/**` exigen token, salvo el login.
- Los datos de prueba se cargan solos si la base está vacía.
- Desplegado con **Docker** en **Render**.

Organización del backend (`backend/src/main/java/com/bexai/stockmulti/`), en capas y con una carpeta por módulo (`usuario`, `inventario`, `sucursal`, `conteo`, `recepcion`, `reposicion`):

```
stockmulti/
├── config/       Seguridad y arranque: AuthInterceptor (valida el JWT), Permisos (qué rol puede qué),
│                 WebConfig, BeansConfig, OpenApiConfig (Swagger) y DataLoader (datos de prueba)
├── controller/   Endpoints REST /api/**. Reciben la petición y llaman al servicio
├── service/      Reglas de negocio (por ejemplo AuthService, JwtService, MovimientoService, RecepcionService)
├── repository/   Interfaces Spring Data JPA: consultas a PostgreSQL
├── model/        Entidades JPA (tablas) y enums (Rol, TipoMovimiento, EstadoConteo…)
├── dto/          Objetos de entrada y salida de la API (requests y respuestas), para no exponer las entidades
└── exception/    GlobalExceptionHandler: convierte los errores en respuestas JSON claras
```

Flujo de una petición: **Controller → Service → Repository → PostgreSQL**. Cada capa tiene una sola responsabilidad: el controller no tiene lógica de negocio y el service no conoce HTTP. La carpeta `backend/API.md` documenta los endpoints, y Swagger los muestra en vivo.

**URL del backend:** https://multi-tienda-7coo.onrender.com/

**Documentación de la API (Swagger):** https://multi-tienda-7coo.onrender.com/swagger-ui.html
(también tarda en abrir si el servidor estaba dormido)

### API externa: Open Food Facts
Al escanear un producto, la app consulta `https://world.openfoodfacts.org/api/v2/product/{código}.json` (API pública, sin clave) con un cliente HTTP propio, separado del que usa el backend. Muestra nombre, marca, tamaño y Nutri-Score. Es solo informativo: si no hay internet o el código no existe, la app funciona igual sin la tarjeta.

---

## Tecnologías

- Kotlin y **Jetpack Compose** con Material Design 3
- **Navigation Compose** con un grafo por rol
- **MVVM**: ViewModel + `StateFlow`
- **Retrofit** + Gson + OkHttp
- **Room** (SQLite) con KSP
- **CameraX** + **ML Kit Barcode Scanning**
- `PdfDocument` + `FileProvider` para reportes PDF
- Backend: Spring Boot, Spring Data JPA, PostgreSQL, springdoc (Swagger)

`minSdk` 24 (Android 7.0). Versiones en `gradle/libs.versions.toml`.

## Recursos nativos
- **Cámara** (permiso `CAMERA` pedido en tiempo de ejecución) y **linterna**.
- **Compartir archivos**: los reportes PDF se comparten con el selector de Android mediante `FileProvider`.

## Validaciones de formularios
Los campos con error se marcan en rojo con un mensaje debajo. Las reglas viven en `util/Validaciones.kt` y los ViewModel las aplican; las vistas solo muestran el resultado. Ejemplos:

- **Correo** con formato válido y **contraseña** de al menos 8 caracteres.
- **Cantidades:** solo dígitos, entre 1 y 9999.
- **Código manual:** producto de 8 a 13 dígitos; caja solo cuando se permite.
- **Motivos** de ajuste y de unidades dañadas obligatorios.
- **Sucursal:** nombre de 3 a 40 caracteres, sin repetir, y dirección de al menos 5.

## Pruebas unitarias
JUnit4 + **MockK** + coroutines-test, un archivo por componente (`app/src/test/`):

- `UsuarioRepositoryTest` (repositorio)
- `RecuperarViewModelTest` (ViewModel)
- `AlertasGerenciaTest` (lógica de alertas)
- `ValidacionesTest` (validaciones)

Para ejecutarlas: `./gradlew testDebugUnitTest` (en Windows: `gradlew.bat testDebugUnitTest`).

## Animaciones
- En **Alertas** (Gerencia y Encargado), cuando una alerta se resuelve su fila se desvanece y las de abajo suben (`Modifier.animateItem`).

---

## 🛠️ Para desarrolladores: ejecutar el proyecto

### App Android
1. Clonar el repositorio:
   ```bash
   git clone https://github.com/Lawssito/Multi-Tienda.git
   ```
2. Abrir la carpeta en **Android Studio** y esperar a que Gradle sincronice.
3. En `app/src/main/java/com/bexai/multitienda/service/RetrofitService.kt` elegir el servidor con `USAR_RENDER`:
   - `true`: usa el backend en la nube.
   - `false`: usa un backend local (`http://127.0.0.1:8080/`). Con un teléfono por USB hay que ejecutar `adb reverse tcp:8080 tcp:8080`.
4. Ejecutar la configuración `app` en un emulador o teléfono con Android 7.0 o superior.

### Backend local
1. Tener **Java 21** y un **PostgreSQL** local; configurar la conexión en `backend/src/main/resources/application.yaml`.
2. Desde la carpeta `backend`: `./gradlew bootRun` (en Windows: `gradlew.bat bootRun`).
3. Swagger local: http://localhost:8080/swagger-ui.html

### Generar el APK firmado
En Android Studio: **Build > Generate Signed App Bundle / APK > APK**, con la variante `release`. El archivo de firma (`.jks`) no se sube al repositorio.

## Planificación
Las tareas se organizaron en Jira. Los commits siguen el formato `tipo(área): descripción`.
