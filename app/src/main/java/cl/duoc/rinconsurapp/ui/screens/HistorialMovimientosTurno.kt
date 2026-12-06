package cl.duoc.rinconsurapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.rinconsurapp.data.remote.MovimientoTurnoResponse
import cl.duoc.rinconsurapp.model.Acceso
import cl.duoc.rinconsurapp.ui.components.TarjetaSeccion

@Composable
fun HistorialMovimientosTurno(
    movimientos: List<MovimientoTurnoResponse>,
    accesos: List<Acceso>
) {
    fun nombreAcceso(valor: String?): String {
        val id = valor?.trim()?.toLongOrNull()

        return accesos.firstOrNull {
            it.id == id
        }?.etiqueta ?: "Acceso no disponible"
    }

    if (movimientos.isEmpty()) {
        Text("No hay modificaciones registradas")
    }

    movimientos.sortedByDescending { it.fechaHora }.forEach { movimiento ->

        val titulo = when (movimiento.tipo) {
            "ASIGNACION_HABITUAL" -> "Asignación de horario"
            "CAMBIO_HABITUAL" -> "Horario habitual modificado"
            "CAMBIO_ACCESO" -> "Cambio temporal de acceso"
            "EXTENSION_HORARIO" -> "Extensión de jornada"
            "REDUCCION_HORARIO" -> "Reducción de jornada"
            "FINALIZACION_ANTICIPADA" -> "Finalización anticipada"
            else -> "Modificación de turno"
        }

        TarjetaSeccion(titulo = titulo) {
            Text(
                formatearFechaMovimiento(movimiento.fechaHora),
                style = MaterialTheme.typography.bodySmall
            )

            HorizontalDivider()

            when (movimiento.tipo) {
                "ASIGNACION_HABITUAL", "CAMBIO_HABITUAL" -> {
                    val anterior = separarResumen(movimiento.valorAnterior)
                    val nuevo = separarResumen(movimiento.valorNuevo)

                    listOf("Acceso", "Días", "Horario").forEach { campo ->
                        val antes = anterior[campo]
                        val despues = nuevo[campo]

                        if (antes != despues && despues != null) {
                            val valorAntes = when (campo) {
                                "Acceso" -> antes?.let { nombreAcceso(it) }
                                "Días" -> antes?.let { formatearDiasTurno(it) }
                                else -> antes
                            }

                            val valorDespues = when (campo) {
                                "Acceso" -> nombreAcceso(despues)
                                "Días" -> formatearDiasTurno(despues)
                                else -> despues
                            }

                            CambioTurnoItem(
                                campo = campo,
                                anterior = valorAntes,
                                nuevo = valorDespues
                            )
                        }
                    }

                    if (anterior == nuevo) {
                        Text("Sin diferencias en la configuración")
                    }
                }

                "CAMBIO_ACCESO" -> {
                    CambioTurnoItem(
                        campo = "Acceso",
                        anterior = nombreAcceso(movimiento.valorAnterior),
                        nuevo = nombreAcceso(movimiento.valorNuevo)
                    )
                }

                "FINALIZACION_ANTICIPADA" -> {
                    CambioTurnoItem(
                        campo = "Hora de término",
                        anterior = movimiento.valorAnterior?.take(5),
                        nuevo = movimiento.valorNuevo?.take(5).orEmpty()
                    )
                }

                else -> {
                    CambioTurnoItem(
                        campo = "Hora de término",
                        anterior = movimiento.valorAnterior?.take(5),
                        nuevo = movimiento.valorNuevo?.take(5).orEmpty()
                    )
                }
            }
        }
    }
}

@Composable
private fun CambioTurnoItem(
    campo: String,
    anterior: String?,
    nuevo: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            campo,
            style = MaterialTheme.typography.titleSmall
        )

        if (anterior != null) {
            Text(
                "Anterior: $anterior",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            "Nuevo: $nuevo",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

private fun separarResumen(valor: String?): Map<String, String> {
    return valor.orEmpty()
        .split("|")
        .mapNotNull { parte ->
            val datos = parte.trim().split(":", limit = 2)

            if (datos.size == 2) {
                datos[0].trim() to datos[1].trim()
            } else {
                null
            }
        }
        .toMap()
}

private fun formatearFechaMovimiento(fecha: String): String {
    val partes = fecha.take(10).split("-")

    return if (partes.size == 3) {
        "${partes[2]}/${partes[1]}/${partes[0]} · ${fecha.drop(11).take(5)}"
    } else {
        fecha
    }
}