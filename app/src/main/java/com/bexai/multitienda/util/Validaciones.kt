package com.bexai.multitienda.util

import com.bexai.multitienda.model.Rol

/**
 * Validaciones: TODAS las reglas de los formularios de la app, en un solo lugar y sin código
 * visual (no hay Composables ni Android aquí). Las vistas solo llaman a estas funciones y
 * dibujan el resultado (rojo, mensaje, botón activo o apagado).
 *
 * ¿Dónde está la validación de cada formulario?
 *  - Login .................. LoginViewModel.onLoginClick (usa emailValido y passwordValida de aquí)
 *  - Registro ............... RegistroViewModel.registrar (usa emailValido, nombreValido, telefonoValido y passwordValida)
 *  - Recuperar contraseña ... RecuperarViewModel (usa emailValido y passwordValida)
 *  - Perfil y contraseña .... PerfilViewModel (usa nombreValido, telefonoValido y passwordValida)
 *  - Nueva sucursal ......... GerenciaViewModel (formTienda)
 *  - Hojas y diálogos (las funciones de este archivo):
 *      Reposición (encargado) ..... cantidadSugerida, cantidadValida, soloDigitos
 *      Despacho (gerencia) ........ cantidadInicial, cantidadValida, soloDigitos
 *      Cantidad del escáner ....... cantidadEnRango, motivoValido
 *      Stock mínimo (gerencia) .... stockMinimo
 *      Motivo u observación ....... textoValido, limitar
 *      Productos dañados .......... danadoValido, faltaMotivoDanado
 *      Código manual .............. filtrarCodigo, codigoManualValido
 *      Rango de fechas ............ rangoFechas
 *      Acceso de usuario (admin) .. faltaSucursal
 */
object Validaciones {

    // ---------- Correo ----------

    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    /** true si [correo] (sin espacios a los lados) tiene formato de correo: usuario@dominio.ext */
    fun emailValido(correo: String): Boolean = EMAIL.matches(correo.trim())

    // ---------- Nombre, teléfono y contraseña (registro, perfil, login, recuperar) ----------

    const val MINIMO_NOMBRE = 3
    const val MINIMO_PASSWORD = 8
    private val TELEFONO = Regex("^\\+?[0-9 ]{8,15}$")

    /** Nombre de al menos 3 caracteres (sin contar espacios a los lados). */
    fun nombreValido(nombre: String): Boolean = nombre.trim().length >= MINIMO_NOMBRE

    /** El teléfono es opcional: vacío vale; si se escribe, 8 a 15 dígitos (puede llevar + y espacios). */
    fun telefonoValido(telefono: String): Boolean = telefono.isBlank() || TELEFONO.matches(telefono.trim())

    /** Contraseña de al menos 8 caracteres. */
    fun passwordValida(password: String): Boolean = password.length >= MINIMO_PASSWORD

    // ---------- Cantidades (reposición, despacho, escáner, stock mínimo) ----------

    const val MAXIMO_CANTIDAD = 9999
    private const val MAXIMO_DIGITOS_CANTIDAD = 4   // 9999 tiene 4 dígitos

    /** Deja solo los dígitos del texto (hasta 4), para el campo de cantidad. */
    fun soloDigitos(texto: String): String = texto.filter { it.isDigit() }.take(MAXIMO_DIGITOS_CANTIDAD)

    /** Número que escribió el usuario; 0 si el campo está vacío. */
    fun aCantidad(texto: String): Int = texto.toIntOrNull() ?: 0

    /** Cantidad válida para pedir o despachar: entre 1 y 9999. */
    fun cantidadValida(texto: String): Boolean = aCantidad(texto) in 1..MAXIMO_CANTIDAD

    /** Cantidad válida del escáner: no vacía y entre [minimo] y [maximo] (la salida no puede pasar del stock). */
    fun cantidadEnRango(texto: String, minimo: Int, maximo: Int): Boolean =
        texto.isNotEmpty() && aCantidad(texto) in minimo..maximo

    /** Cantidad sugerida para reponer: el doble del mínimo menos lo que hay (entre 1 y 9999). */
    fun cantidadSugerida(stock: Int, minimo: Int): Int = (minimo * 2 - stock).coerceIn(1, MAXIMO_CANTIDAD)

    /** Cantidad con la que parte el diálogo de despacho (entre 1 y 9999). */
    fun cantidadInicial(cantidad: Int): Int = cantidad.coerceIn(1, MAXIMO_CANTIDAD)

    /** Stock mínimo escrito (0 a 9999), o null si no es válido. */
    fun stockMinimo(texto: String): Int? = texto.toIntOrNull()?.takeIf { it in 0..MAXIMO_CANTIDAD }

    // ---------- Textos (motivos, notas, proveedor) ----------

    /** Recorta [texto] a [maximo] caracteres. */
    fun limitar(texto: String, maximo: Int): String = texto.take(maximo)

    /** Un texto obligatorio no puede estar en blanco; uno opcional siempre es válido. */
    fun textoValido(texto: String, obligatorio: Boolean): Boolean = !obligatorio || texto.isNotBlank()

    /** En un ajuste el motivo es obligatorio; en una entrada o salida no. */
    fun motivoValido(esAjuste: Boolean, motivo: String): Boolean = !esAjuste || motivo.isNotEmpty()

    // ---------- Productos dañados (recepción de cajas) ----------

    /** Con 0 unidades dañadas se quita la marca; con 1 o más hay que indicar el motivo. */
    fun danadoValido(cantidad: Int, motivo: String): Boolean = cantidad == 0 || motivo.isNotBlank()

    /** true si hay que mostrar el error "falta el motivo" (solo después de intentar guardar). */
    fun faltaMotivoDanado(intentoGuardar: Boolean, cantidad: Int, motivo: String): Boolean =
        intentoGuardar && !danadoValido(cantidad, motivo)

    // ---------- Código manual ----------

    const val MINIMO_DIGITOS_CODIGO = 8
    const val MAXIMO_DIGITOS_CODIGO = 13
    const val MAXIMO_CODIGO_CAJA = 16
    private val CODIGO_CAJA = Regex("[A-Za-z]{2,5}-?[0-9]{2,10}")   // por ejemplo DSP-0042

    /** Filtra lo que se escribe: solo dígitos para un producto; letras, dígitos y "-" si también se acepta una caja. */
    fun filtrarCodigo(texto: String, permiteCaja: Boolean): String =
        if (permiteCaja) texto.filter { it.isLetterOrDigit() || it == '-' }.take(MAXIMO_CODIGO_CAJA)
        else texto.filter { it.isDigit() }.take(MAXIMO_DIGITOS_CODIGO)

    /** true si el texto es el código de una caja (DSP-0042) y en esta pantalla se aceptan cajas. */
    fun esCodigoCaja(texto: String, permiteCaja: Boolean): Boolean = permiteCaja && CODIGO_CAJA.matches(texto)

    /** Código de barras de 8 a 13 dígitos, o el código de una caja. */
    fun codigoManualValido(texto: String, permiteCaja: Boolean): Boolean =
        (texto.length in MINIMO_DIGITOS_CODIGO..MAXIMO_DIGITOS_CODIGO && texto.all { it.isDigit() }) ||
            esCodigoCaja(texto, permiteCaja)

    // ---------- Rango de fechas ----------

    /** Resultado de validar dos fechas dd/MM/aaaa: las fechas ya convertidas (o null) y el error a mostrar. */
    data class RangoFechas(val desde: Long?, val hasta: Long?, val error: String?) {
        /** Se puede aplicar solo si ambas fechas son válidas y no hay error. */
        val valido: Boolean get() = desde != null && hasta != null && error == null
    }

    fun rangoFechas(desde: String, hasta: String): RangoFechas {
        val d = Fechas.parsearDia(desde)
        val h = Fechas.parsearDia(hasta)
        val error = when {
            desde.isNotBlank() && d == null -> "Fecha desde inválida (usa dd/mm/aaaa)"
            hasta.isNotBlank() && h == null -> "Fecha hasta inválida (usa dd/mm/aaaa)"
            d != null && h != null && d > h -> "La fecha desde no puede ser mayor que la fecha hasta"
            else -> null
        }
        return RangoFechas(d, h, error)
    }

    // ---------- Acceso de usuario (administrador) ----------

    /** Un encargado necesita una sucursal asignada. */
    fun faltaSucursal(rol: Rol, sucursalId: Int?): Boolean = rol == Rol.ENCARGADO && sucursalId == null
}
