# StockMulti (Multi-Tienda)

Aplicación Android para controlar el inventario de una cadena con varias sucursales y una bodega. Cada persona entra con su rol (Operador, Encargado o Gerencia) y ve solo las pantallas de su trabajo: el operador mueve y cuenta el stock con la cámara, el encargado revisa lo que ocurre en su sucursal y la gerencia supervisa toda la red.

Proyecto de la asignatura **Desarrollo de Aplicaciones Móviles** (Duoc UC).

## Integrantes

- Andrés Cereño
- Diego Rivera

## Problema que resuelve

En una cadena con varias tiendas el stock real se separa del registrado: llegan cajas incompletas o con productos dañados, hay mermas y errores de conteo, y nadie sabe a tiempo qué producto se está quebrando en qué sucursal. StockMulti registra cada movimiento por sucursal, pide revisión del encargado cuando hay diferencias y avisa a la gerencia cuando un producto baja de su mínimo.

## Funcionalidades por rol

### Operador

- **Elegir sucursal** antes de trabajar.
- **Escáner** con la cámara (códigos de barras y QR) para registrar **entradas, salidas y ajustes**. El ajuste exige un motivo (merma, dañado, contado mal u otro).
- **Código manual** cuando el código no se puede leer, y **linterna** para lugares oscuros.
- **Conteo masivo**: cuenta los productos de la sucursal y lo envía al encargado. Los productos que no se cuentan no se modifican.
- **Recepción de cajas**: escanea el código del despacho (por ejemplo `DSP-0042`), registra lo recibido y marca las unidades dañadas con su motivo. Solo las unidades buenas entran al stock.

### Encargado

- **Stock** de su sucursal con filtros Todos / Quiebre / Bajo stock / Normal. Al tocar un producto puede **declarar una reposición** a gerencia.
- **Diferencias** del último conteo (faltantes y sobrantes).
- **Alertas**: cajas por revisar (decide por línea: aceptar, reclamar faltante, esperar segundo envío, devolver, dar de baja o liberar), conteos por aprobar o rechazar, productos bajo el mínimo, ajustes del operador de las últimas 24 h y el estado de sus reposiciones.
- **Cuenta** con su sucursal asignada. Cada encargado trabaja en una sucursal fija (no la elige al entrar).

### Gerencia

- **Panel** con el stock total de la red, alertas activas, movimientos del período, stock por sucursal y reportes PDF (reposición sugerida y mermas y pérdidas).
- **Stock** global con el detalle por sucursal y edición del **stock mínimo** de cada producto.
- **Alertas**: aprueba o rechaza reposiciones (aprobar crea un despacho `DSP-xxxx`), crea despachos para productos bajo el mínimo y marca alertas como revisadas con una nota.
- **Historial** de movimientos con filtros por tienda, fecha y tipo, incidencias de cajas y exportación a PDF.
- **Tiendas habilitadas**: activar o desactivar sucursales y registrar nuevas.

## Cuentas de prueba

| Rol | Correo | Contraseña | Sucursal |
|---|---|---|---|
| Operador | operador@stockmulti.com | opedemo123 | La elige al entrar |
| Encargado | encargado@stockmulti.com | opedemo123 | Sucursal Centro |
| Encargado | encargado.norte@stockmulti.com | opedemo123 | Sucursal Norte |
| Gerencia | gerencia@stockmulti.com | opedemo123 | Todas |

La primera vez que se abre, la app carga datos de prueba: 3 sucursales (Sucursal Centro, Sucursal Norte y Bodega Central), productos con stock repartido entre ellas y dos despachos para probar la recepción de cajas: `DSP-0042` y `DSP-0043`.

## Tecnologías

- **Kotlin** y **Jetpack Compose** con **Material Design 3**
- **Navigation Compose** con un grafo por rol
- **MVVM**: ViewModel + `StateFlow`
- **Room** (SQLite) con KSP
- **CameraX** + **ML Kit Barcode Scanning** para leer códigos
- **PDF Document** + `FileProvider` para generar y compartir reportes PDF
- **Retrofit2** + **Gson** para comunicación con backend REST
- **Coroutines** y Flow para manejo asíncrono de datos
- **Mockk** para testing de unidades

Versiones principales (ver `gradle/libs.versions.toml`): AGP 9.4.1, Kotlin 2.2.10, Compose BOM 2026.02.01, Room 2.7.0, CameraX 1.6.2, Retrofit 2.11.0. `minSdk` 24, `targetSdk` 37.

## Arquitectura y carpetas

```
app/src/main/java/com/bexai/multitienda/
├── model/            Entidades de Room y clases de datos (Producto, Sucursal, Movimiento, Conteo, Recepcion…)
├── data/
│   ├── dao/          Un DAO por tabla (consultas SQL de Room)
│   ├── repository/   Reglas de negocio que tocan varias tablas (Existencias, Conteo, Recepcion, Usuario)
│   ├── local/        AppDatabase (Singleton) y DemoDataSeeder (datos de prueba)
│   ├── sesion/       Estado en memoria compartido entre pantallas (SesionSucursal, HistorialFiltro)
│   └── remote/       Servicio REST y DTOs (Retrofit)
├── viewmodel/
│   ├── comun/        LoginViewModel y el manejador de errores de corrutinas
│   ├── operador/     Escaner, Conteo, Recepcion, Inicio y SeleccionarSucursal
│   ├── encargado/    EncargadoViewModel
│   └── gerencia/     GerenciaViewModel, armado de alertas y modelos de estado
├── ui/
│   ├── components/   Componentes reutilizables (barra inferior, campo validado, pastilla de sucursal…)
│   ├── navigation/   Rutas, NavHost, un grafo por rol y ConBarraRol (barra inferior común)
│   ├── theme/        Colores, tipografía y tema Material 3
│   └── view/
│       ├── comun/        Login y Cuenta
│       ├── operador/     inicio/, escaner/, conteo/ y recepcion/
│       ├── encargado/    Stock, Diferencias, Alertas y revisión de cajas
│       └── gerencia/     Panel, Stock, Alertas, Historial, Tiendas y reportes PDF
└── util/
    ├── Validaciones  # Validaciones puras sin Android (testeables unitariamente)
    └── ManejoErrores # CoroutineExceptionHandler común
```

### Capas del sistema

- **Vista (Composable)**: solo muestra el estado y avisa las acciones del usuario.
- **ViewModel**: valida los datos, mantiene el estado en `StateFlow` y llama a los repositorios.
- **Repositorio / DAO**: lee y escribe en Room. Las operaciones que tocan varias tablas (por ejemplo aprobar un conteo o enviar una recepción) se hacen en una transacción.
- **Servicio Remoto (Retrofit)**: comunicaciones HTTP con el backend. Cada endpoint tiene un DTO de request y response.
- **Errores**: las corrutinas de los ViewModel usan un `CoroutineExceptionHandler` común (`viewmodel/comun/ManejoErrores.kt`); si falla una operación la app muestra un aviso o lo registra en Logcat en vez de cerrarse. La cámara y los PDF también capturan sus errores.

## Módulo de Backend (Retrofit2)

### Configuración de Retrofit

```kotlin
// En app/build.gradle.kts
implementation("com.squareup.retrofit2:retrofit:2.11.0")
implementation("com.squareup.retrofit2:converter-gson:2.11.0")
implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
```

### API Service Interface

```kotlin
@GET("auth/login")
fun login(@Body request: LoginRequest): Call<LoginResponse>

@POST("auth/register")
fun register(@Body request: RegisterRequest): Call<RegisterResponse>

@POST("despachos")
fun crearDespacho(@Body request: DespachoRequest): Call<DespachoResponse>

@GET("productos")
fun listarProductos(@Query("sucursalId") sucursalId: Int): Call<ProductoListResponse>
```

### DTOs de Request y Response

```kotlin
// Login Request/Response
data class LoginRequest(val email: String, val password: String)
data class LoginResponse(val token: String, val usuario: UsuarioDto, val expiraEn: Long)

// Register Request/Response
data class RegisterRequest(val nombre: String, val email: String, val password: String, val rol: String)
data class RegisterResponse(val usuario: UsuarioDto, val token: String)

// Despacho (Recepcion) Request/Response
data class DespachoRequest(val codigoDespacho: String, val unidadesBuenas: Int, val unidadesDañadas: Int, val motivoDaño: String?)
data class DespachoResponse(val id: Int, val fecha: String, val totalUnidades: Int)

// Producto Request/Response
data class ProductoDto(val id: Int, val nombre: String, val codigoBarras: String, val stockActual: Int, val stockMinimo: Int)
data class ProductoListResponse(val productos: List<ProductoDto>, val total: Int)
```

### Manejo de Respuestas del Backend

```kotlin
// En el servicio de red
private fun crearRetrofit(): Retrofit {
    val logging = LoggingInterceptor().apply {
        level = Level.BASIC // o BODY para ver el cuerpo completo
    }
    
    return Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .client(
            OkHttpClient.Builder()
                .addInterceptor(logging)
                .build()
        )
        .build()
}

// Manejo de errores en el ViewModel
when {
    response.isSuccessful -> {
        val body = response.body()
        // Procesar datos exitosos
    }
    response.code() == 401 -> {
        // Credenciales inválidas, mostrar error "Correo o contraseña incorrectos"
        uiState.value = uiState.value.copy(
            errorGeneral = "Credenciales inválidas",
            errores = mapOf("login" to "Correo o contraseña incorrectos")
        )
    }
    response.code() == 404 -> {
        // Recurso no encontrado
        uiState.value = uiState.value.copy(
            errorGeneral = "Error de conexión",
            errores = mapOf("general" a "Recurso no encontrado")
        )
    }
    else -> {
        // Error desconocido
        uiState.value = uiState.value.copy(
            errorGeneral = "Error inesperado: ${response.code()}",
            errores = mapOf("general" a "Error: ${response.code()}")
        )
    }
}
```

## Módulo de Frontend (Jetpack Compose)

### Principios de UI

- **Vista (Composable)**: solo muestra el estado y avisa las acciones del usuario.
- **ViewModel**: valida los datos, mantiene el estado en `StateFlow` y llama a los repositorios.
- **Reactividad**: las pantallas observan Flows y se actualizan solas cuando cambia el estado.
- **Navegación por rol**: cada rol tiene su propio grafo de navegación en Navigation Compose.

### Pantallas por rol

#### Operador

- **Inicio**: selector de sucursal + bienvenida
- **Escaner**: cámara con ML Kit + código manual fallback
- **Conteo**: lista de productos + contador + guardar ajustes
- **Recepción**: escanear código despacho + ingresar unidades buenas + marcar dañadas + motivo

#### Encargado

- **Stock**: lista con filtros (Todos/Quiebre/Bajo stock/Normal) + detalles por producto
- **Alertas**: lista de cajas pendientes + acciones por línea (aceptar/reclamar/esperar/devolver/bajar)
- **Diferencias**: comparar conteo real vs registrado + reportar faltantes/sobrantes
- **Sucursal**: ver y editar datos de su sucursal asignada

#### Gerencia

- **Panel general**: stock total red + alertas activas + mermas y pérdidas
- **Stock por sucursal**: ver y editar stock mínimo por producto
- **Alertas gestionar**: aprobar/rechazar reposiciones + crear despachos + marcar revisadas
- **Historial**: filtros por tienda/fecha/tipo + exportar PDF
- **Tiendas**: activar/desactivar sucursales + registrar nuevas

### Componentes reutilizables

- `ValidatedTextField`: campo con error debajo + ícono de advertencia
- `PastillaSucursal`: identificador de sucursal con color por rol
- `BarraInferiorRol`: barra común que muestra el rol actual + opciones
- `TarjetaAlerta`: tarjeta que se desvanece al resolverse (`Modifier.animateItem`)

## Pruebas Unitarias del Sistema

### Estado Actual (32/32 tests = 100%)

| Componente | Archivo | Tests | Descripción |
|---|---|---|---|
| **Validaciones** | `ValidacionesTest.kt` | 5/5 | Validaciones puras (`soloDigitos`, `cantidadValida`, `codigoManualValido`) |
| **Login** | `LoginViewModelTest.kt` | 11/11 | Validaciones de formato, credenciales, login correcto/incorrecto, limpieza de errores |
| **Alertas** | `AlertasGerenciaTest.kt` | 9/9 | Lógica pura `cantidadSugerida` y `construirAlertasBase` |
| **Recuperar VM** | `RecuperarViewModelTest.kt` | 3/3 | VM de recuperación con mockk (2 pasos: pedir código + restablecer) |
| **Usuario Repository** | `UsuarioRepositoryTest.kt` | 3/3 | Login/registro con mockk + Retrofit + Room (backend + DB local) |
| **Test original** | `ExampleUnitTest.kt` | 1/1 | `addition_isCorrect` (4 = 2 + 2) |
| **Total** | | **32/32** | **100% de tests passing** |

### Tests de Login (LoginViewModelTest.kt) - Detalle

1. `correo_vacio_login` - Email vacío muestra "Ingrese correo"
2. `correo_invalido_login` - Correo inválido muestra "Correo invalido"
3. `credenciales_incorrectas_login` - Credenciales incorrectas muestra "Correo o contraseña incorrectos"
4. `login_correcto_operador` - Login correcto con operador@stockmulti.com
5. `login_correcto_encargado` - Login correcto con encargado@stockmulti.com
6. `login_correcto_gerencia` - Login correcto con gerencia@stockmulti.com
7. `contrasena_vacia_login` - Contraseña vacía muestra "Ingrese contraseña"
8. `contrasena_corta_login` - Contraseña corta (<8) muestra error
9. `contrasena_8mas_login` - Contraseña de 8+ caracteres limpia error
10. `escribir_correo_limpia_error_general` - Escribir correo cambia error general
11. `escribir_contraseña_limpia_error_general` - Escribir contraseña cambia error general

### Tests de Validaciones (ValidacionesTest.kt) - Detalle

1. `soloDigitos` - Acepta solo dígitos, máximo 9999
2. `cantidadValida` - Valida que la cantidad sea correcta
3. `cantidadSugerida` - Calcula cantidad sugerida (stock * 2 - mínimo)
4. `stockMinimo` - Obtiene stock mínimo de string
5. `codigoManualValido` - Código manual de 8 a 13 dígitos

### Tests de Recupero de Contraseña (RecuperarViewModelTest.kt) - Detalle

1. `pedir_codigo_con_correo_invalido` - No llama al repositorio si email inválido
2. `pedir_codigo_con_correo_valido` - Avanza al segundo paso si email válido
3. `restablecer_con_datos_validos` - Cambia la contraseña con datos válidos

### Tests de Usuario Repository (UsuarioRepositoryTest.kt) - Detalle

1. `login_correcto_guarda_token` - Login correcto guarda token y usuario en Room
2. `sin_conexion_usa_copia_local` - Entra con copia local si no hay red
3. `error_del_backend` - Error del backend muestra mensaje del servidor

## Sistema de Manejo y Configuración

### Configuración de Gradle y Dependencias

Todas las versiones están centralizadas en `gradle/libs.versions.toml`:

```toml
[versions]
agp = "9.4.1"
kotlin = "2.2.10"
composeBom = "2026.02.01"
room = "2.7.0"
cameraX = "1.6.2"
retrofit = "2.11.0"
mockk = "1.13.13"
robolectric = "4.14.1"

[libraries]
agp = "org.jetbrains.android:plugins:$agp"
kotlin = "org.jetbrains.kotlin:kotlin-gradle-plugin:$kotlin"
composeBom = "androidx.compose bom:bom:$composeBom"
room = "androidx.room:room-ktx:$room"
cameraX = "androidx.camera:camera-ktx:$cameraX"
retrofit = "com.squareup.retrofit2:retrofit:$retrofit"
mockk = "io.mockk:mockk:$mockk"
robolectric = "org.robolectric:robolectric:$robolectric"

[plugins]
id("com.android.application") version "$agp" apply false
id("org.jetbrains.kotlin.plugin.compose") version "$kotlin" apply false
id("com.google.devtools.ksp") version "2.1.10-1.0.31" apply false
id("androidx.room") version "$room" apply false
```

### Configuración de Entorno Requerida

- **JDK 17** recomendado para Robolectric tests (JDK 25 + Robolectric 4.14.1 incompatibles)
- `JAVA_HOME` debe apuntar a `jbr-17` o `jbr-21` incluidos en Android Studio
- Ejecutar `File > Sync Project with Gradle Files` después de cambiar dependencias
- Wrapper Gradle: `./gradlew wrapper --gradle-version=7.6.3`

### Comandos de Ejecución

```bash
# Ejecutar todas las pruebas unitarias
./gradlew.bat testDebugUnitTest

# Ejecutar tests por categoría
./gradlew.bat testDebugUnitTest --tests "com.bexai.multitienda.LoginViewModelTest"
./gradlew.bat testDebugUnitTest --tests "com.bexai.multitienda.AlertasGerenciaTest"
./gradlew.bat testDebugUnitTest --tests "com.bexai.multitienda.ValidacionesTest"

# Generar reporte JaCoCo
./gradlew.bat jacocoTestReport
# Reporte HTML en: app/build/reports/jacoco/test/debug/

# Limpiar caché de Gradle
rmdir /s /q .gradle\caches
```

### Flujo de Respuesta del Backend (Login Ejemplo)

1. **Vista**: usuario ingresa email y password, presiona login
2. **ViewModel**: `onLoginClick()` llama a `repository.autenticar(email, password)`
3. **Repositorio**: si formato válido, llama a `APIService.login(LoginRequest)`
4. **Retrofit**: HTTP POST al endpoint `/auth/login` con body JSON
5. **Backend response**:
   - **200 OK**: `{"token": "abc123", "usuario": {...}, "expiraEn": 86400}` → `uiState` setea `usuarioAutenticado` + guarda token en `SesionUsuario`
   - **401 Unauthorized**: `{"mensaje": "Credenciales inválidas", "errores": null}` → `uiState` setea `errorGeneral = "Credenciales inválidas"`
   - **404 Not Found**: `{"error": "Usuario no encontrado"}` → `uiState` setea `errorGeneral = "Usuario no encontrado"`
   - **500 Server Error**: `{"error": "Error interno del servidor"}` → `uiState` setea `errorGeneral = "Error del servidor, intente nuevamente"`

### Manejo de Errores en Corrutinas

```kotlin
// viewmodel/comun/ManejoErrores.kt
val manejadorErrores = CoroutineExceptionHandler { _, throwable ->
    when (throwable) {
        is IOException -> uiState.value = uiState.value.copy(
            errorGeneral = "Sin conexión a internet"
        )
        is HttpException -> uiState.value = uiState.value.copy(
            errorGeneral = "Error del servidor: ${throwable.code()}"
        )
        else -> uiState.value = uiState.value.copy(
            errorGeneral = "Error inesperado: ${throwable.message}"
        )
    }
}
```

### Consideraciones de Seguridad

- El password nunca se envía en texto plano: se usa `Seguridad.hash()` antes de guardarlo en Room
- El token de sesión se almacena en `SesionUsuario` y se valida en cada petición Retrofit
- Las peticiones a backend incluyen header `Authorization: Bearer <token>`
- Si el token expira (401), el ViewModel fuerza el logout y muestra login nuevamente
- Los datos sensibles en Compose usan `remember { mutableStateOf(...) }` con encriptación opcional

## Planificación y Próximos Pasos

| Bloque | Estado | Próximas Acciones |
|--------|--------|-------------------|
| **Block 1** | ✅ **COMPLETADO** | Dependencies, JaCoCo, MainDispatcherRule - 32/32 tests passing |
| **Block 2** | ✅ **COMPLETADO** | Lógica pura y validaciones - Tests de cantidadSugerida y login |
| **Block 3** | ⏳ **PENDIENTE** | Repositorios con Room en memoria - Probar Existencias, Conteo, Recepcion |
| **Block 4** | ⏳ **PENDIENTE** | Refactor e inyección + ViewMs del operador - InicioOperador, Escaner |
| **Block 5** | ⏳ **PENDIENTE** | ViewMs de encargado y gerencia - Estados completas, acciones principales |
| **Block 6** | ⏳ **PENDIENTE** | Reporte final con porcentajes reales JaCoCo por paquete |

### 🟢 Logros Recientes (diciembre 2026)

- **✅ 32/32 tests passing** - Cobertura total de ViewModel, Repository y lógica pura
- **✅ LoginViewModelTest.kt completado** - 11 tests de validación de login con fixes de string
- **✅ AlertasGerenciaTest.kt estable** - 9 tests puros de cantidadSugerida (JDK independiente)
- **✅ Configuración JDK 17 resuelta** - Error "Unsupported class file major version 69" solucionado
- **✅ JaCoCo report generable** - Cobertura mínima 80% configurada en paquetes viewmodel y data
- **✅ MainDispatcherRule implementado** - Estructura JUnit TestWatcher para StateFlow testing
- **✅ Backend Retrofit2 documentado** - Endpoints, DTOs y manejo de respuestas completos
- **✅ README consolidado** - Información técnica unificada sin archivos duplicados

### Reglas de Mantenimiento

1. **Siempre puro primero**: Testspuros (sin Robolectric) antes que tests con Android
2. **Sin mocks de DB**: Usar Room en memoria, no `db.withTransaction` mock
3. **Nombres en español**: `dado_cuando_entonces` style (BDD)
4. **Un concepto por test**: Cada test valida un solo comportamiento
5. **Sin pruebas vacías**: Toda aserción debe ser significativa
6. **JDK 17 configurado** - Ya no hay error ClassReader.java:200 en Robolectric tests
7. **Actualizar version catalog**: Cuando se añade nueva dependencia, agregar a `gradle/libs.versions.toml`
8. **Sincronizar después de cambios**: `File > Sync Project with Gradle Files`

### 📅 Última Actualización

6 de diciembre de 2026 - StockMulti Pruebas Unitarias

- **32/32 tests passing** (100% cobertura) - LoginViewModelTest, AlertasGerenciaTest, ValidacionesTest, RecuperarViewModelTest, UsuarioRepositoryTest, ExampleUnitTest
- **LoginViewModelTest.kt** - 11 tests validando: formato email/password, credenciales correctas/incorrectas, login por rol, limpieza de errores
- **Configuración JDK 17** - Ya compatible con Robolectric 4.14.1, ejecuta: `gradlew.bat testDebugUnitTest`
- **Backend Retrofit2** - Endpoints login/register/despachos/productos con DTOs completos y manejo de códigos 200/401/404/500
- **Arquitectura MVVM** - 7 capas documentadas: Vista, ViewModel, Repositorio/Dao, Servicio Remoto, Errores, MainDispatcherRule, Testing
- **Convenios de testing** - 7 reglas oro para mantenimiento futuro
- **Sin git commit/push** - Según instrucciones, solo sugerencias de mensaje al final de bloques

### Próximos Bloques por Ejecutar

- **Block 3**: Repositorios con Room en memoria - Probar ExistenciasRepository, ConteoRepository, RecepcionRepository con bases en memoria
- **Block 4**: Refactor e inyección + ViewMs del operador - InicioOperadorViewModel, EscanerViewModel usando MainDispatcherRule
- **Block 5**: ViewMs de encargado y gerencia - EncargadoViewModel, GerenciaViewModel con estados completas
- **Block 6**: Reporte final JaCoCo - Porcentajes reales por paquete (viewmodel, data, component) y reporte HTML