package com.bexai.multitienda.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Fechas: formateo y cálculo de fechas en un solo lugar.
 *
 * Todas las fechas de la app se guardan como milisegundos (Long) y aquí se muestran o calculan
 * en la zona horaria local del teléfono. Cada función crea su propio SimpleDateFormat porque
 * esa clase no es segura entre hilos.
 */
object Fechas {

    private fun formato(patron: String, locale: Locale = Locale.getDefault()) =
        SimpleDateFormat(patron, locale)

    /** "dd/MM HH:mm", por ejemplo 03/12 14:05. */
    fun diaHora(ms: Long): String = formato("dd/MM HH:mm").format(Date(ms))

    /** "dd/MM HH:mm", o "—" si no hay fecha. */
    fun diaHoraOGuion(ms: Long?): String = ms?.let { diaHora(it) } ?: "—"

    /** "HH:mm", por ejemplo 14:05. */
    fun hora(ms: Long): String = formato("HH:mm").format(Date(ms))

    /** "dd/MM/yyyy", por ejemplo 03/12/2026. */
    fun dia(ms: Long): String = formato("dd/MM/yyyy").format(Date(ms))

    /** "dd/MM/yyyy HH:mm", por ejemplo 03/12/2026 14:05 (encabezado de los PDF). */
    fun diaHoraCompleta(ms: Long): String = formato("dd/MM/yyyy HH:mm").format(Date(ms))

    /** Fecha de hoy como la muestra el Inicio del operador: "3 dic". */
    fun hoyCorto(): String =
        formato("d MMM", Locale.forLanguageTag("es")).format(Date()).removeSuffix(".")

    /** Hora de hoy si [ms] es de hoy; si no, "dd/MM HH:mm". */
    fun horaODiaHora(ms: Long): String = if (ms >= inicioDelDia()) hora(ms) else diaHora(ms)

    /** Inicio (00:00:00.000) del día de hoy menos [diasAtras] días. */
    fun inicioDelDia(diasAtras: Int = 0): Long = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -diasAtras)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** Fin (23:59:59.999) del día al que pertenece [ms]. */
    fun finDelDia(ms: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
    }.timeInMillis

    /** Convierte "dd/MM/aaaa" a milisegundos (inicio del día), o null si no es una fecha válida. */
    fun parsearDia(texto: String): Long? = try {
        formato("dd/MM/yyyy").apply { isLenient = false }.parse(texto.trim())?.time
    } catch (e: Exception) {
        null
    }
}
