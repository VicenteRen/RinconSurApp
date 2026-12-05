package cl.duoc.rinconsurapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cl.duoc.rinconsurapp.R
import cl.duoc.rinconsurapp.model.Acceso
import cl.duoc.rinconsurapp.model.Usuario
import cl.duoc.rinconsurapp.ui.theme.PrimarioOscuro
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelFiltrosHistorial(
    panelAbierto: Boolean,
    fechaSeleccionada: String,
    accesoSeleccionado: String?,
    accesosDisponibles: List<Acceso>,
    mostrarFiltroObservador: Boolean,
    observadorSeleccionado: Usuario?,
    observadoresDisponibles: List<Usuario>,
    cargando: Boolean,
    errorMensaje: String?,
    alAlternarPanel: () -> Unit,
    alCambiarFecha: (String) -> Unit,
    alCambiarAcceso: (String?) -> Unit,
    alCambiarObservador: (Usuario?) -> Unit,
    alBuscar: () -> Unit,
    alLimpiar: () -> Unit
) {
    var mostrarCalendario by remember { mutableStateOf(false) }
    var menuAccesoAbierto by remember { mutableStateOf(false) }
    var menuObservadorAbierto by remember { mutableStateOf(false) }

    val cantidadFiltrosActivos = remember(
        fechaSeleccionada,
        accesoSeleccionado,
        observadorSeleccionado
    ) {
        var total = 0
        if (fechaSeleccionada.isNotBlank()) total++
        if (!accesoSeleccionado.isNullOrBlank()) total++
        if (mostrarFiltroObservador && observadorSeleccionado != null) total++
        total
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FilterChip(
                selected = panelAbierto || cantidadFiltrosActivos > 0,
                onClick = alAlternarPanel,
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_buscar),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = {
                    Text(
                        text = when {
                            panelAbierto -> stringResource(R.string.historial_filtro_ocultar)
                            cantidadFiltrosActivos > 0 -> stringResource(
                                R.string.historial_filtro_boton_activos,
                                cantidadFiltrosActivos
                            )
                            else -> stringResource(R.string.historial_filtro_boton)
                        }
                    )
                }
            )

            if (cantidadFiltrosActivos > 0) {
                TextButton(
                    onClick = alLimpiar,
                    enabled = !cargando
                ) {
                    Text(stringResource(R.string.historial_filtro_limpiar))
                }
            }
        }

        if (!panelAbierto && cantidadFiltrosActivos > 0) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (fechaSeleccionada.isNotBlank()) {
                    AssistChip(
                        onClick = alAlternarPanel,
                        label = {
                            Text(
                                stringResource(
                                    R.string.historial_filtro_chip_fecha,
                                    fechaSeleccionada
                                )
                            )
                        }
                    )
                }
                if (!accesoSeleccionado.isNullOrBlank()) {
                    AssistChip(
                        onClick = alAlternarPanel,
                        label = {
                            Text(
                                stringResource(
                                    R.string.historial_filtro_chip_acceso,
                                    accesoSeleccionado
                                )
                            )
                        }
                    )
                }
                if (mostrarFiltroObservador && observadorSeleccionado != null) {
                    AssistChip(
                        onClick = alAlternarPanel,
                        label = {
                            Text(
                                stringResource(
                                    R.string.historial_filtro_chip_observador,
                                    observadorSeleccionado.nombreCompleto
                                )
                            )
                        }
                    )
                }
            }
        }

        if (panelAbierto) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !cargando) {
                                mostrarCalendario = true
                            }
                    ) {
                        OutlinedTextField(
                            value = fechaSeleccionada,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(stringResource(R.string.historial_filtro_fecha_label))
                            },
                            placeholder = {
                                Text(stringResource(R.string.historial_filtro_fecha_placeholder))
                            },
                            trailingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_historial),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                disabledBorderColor = MaterialTheme.colorScheme.outline,
                                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !cargando) {
                                    menuAccesoAbierto = true
                                }
                        ) {
                            OutlinedTextField(
                                value = accesoSeleccionado
                                    ?: stringResource(R.string.historial_filtro_acceso_todos),
                                onValueChange = {},
                                readOnly = true,
                                enabled = false,
                                modifier = Modifier.fillMaxWidth(),
                                label = {
                                    Text(stringResource(R.string.historial_filtro_acceso_label))
                                },
                                trailingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_accesos),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                    disabledBorderColor = MaterialTheme.colorScheme.outline,
                                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }

                        DropdownMenu(
                            expanded = menuAccesoAbierto,
                            onDismissRequest = { menuAccesoAbierto = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(stringResource(R.string.historial_filtro_acceso_todos))
                                },
                                onClick = {
                                    alCambiarAcceso(null)
                                    menuAccesoAbierto = false
                                }
                            )
                            accesosDisponibles.forEach { acceso ->
                                DropdownMenuItem(
                                    text = { Text(acceso.nombre) },
                                    onClick = {
                                        alCambiarAcceso(acceso.nombre)
                                        menuAccesoAbierto = false
                                    }
                                )
                            }
                        }
                    }

                    if (mostrarFiltroObservador) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !cargando) {
                                        menuObservadorAbierto = true
                                    }
                            ) {
                                OutlinedTextField(
                                    value = observadorSeleccionado?.nombreCompleto
                                        ?: stringResource(R.string.historial_filtro_observador_todos),
                                    onValueChange = {},
                                    readOnly = true,
                                    enabled = false,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = {
                                        Text(stringResource(R.string.historial_filtro_observador_label))
                                    },
                                    trailingIcon = {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_persona),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }

                            DropdownMenu(
                                expanded = menuObservadorAbierto,
                                onDismissRequest = { menuObservadorAbierto = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(stringResource(R.string.historial_filtro_observador_todos))
                                    },
                                    onClick = {
                                        alCambiarObservador(null)
                                        menuObservadorAbierto = false
                                    }
                                )
                                observadoresDisponibles.forEach { observador ->
                                    DropdownMenuItem(
                                        text = { Text(observador.nombreCompleto) },
                                        onClick = {
                                            alCambiarObservador(observador)
                                            menuObservadorAbierto = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (!errorMensaje.isNullOrBlank()) {
                        Text(
                            text = errorMensaje,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = alLimpiar,
                            enabled = !cargando && cantidadFiltrosActivos > 0,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.historial_filtro_limpiar))
                        }

                        Button(
                            onClick = alBuscar,
                            enabled = fechaSeleccionada.isNotBlank() && !cargando,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimarioOscuro,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_buscar),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.historial_filtro_buscar))
                        }
                    }
                }
            }
        }
    }

    if (mostrarCalendario) {
        val limiteHoyUtc = remember { obtenerFinDeHoyUtcMillis() }
        val estadoFecha = rememberDatePickerState(
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= limiteHoyUtc
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        estadoFecha.selectedDateMillis?.let { millis ->
                            alCambiarFecha(formatearFechaDesdeUtc(millis))
                        }
                        mostrarCalendario = false
                    },
                    enabled = estadoFecha.selectedDateMillis != null
                ) {
                    Text(stringResource(R.string.historial_filtro_aceptar))
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendario = false }) {
                    Text(stringResource(R.string.historial_filtro_cancelar))
                }
            }
        ) {
            DatePicker(state = estadoFecha)
        }
    }
}

private fun obtenerFinDeHoyUtcMillis(): Long {
    val local = Calendar.getInstance()
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    utc.set(
        local.get(Calendar.YEAR),
        local.get(Calendar.MONTH),
        local.get(Calendar.DAY_OF_MONTH),
        23,
        59,
        59
    )
    utc.set(Calendar.MILLISECOND, 999)
    return utc.timeInMillis
}

private fun formatearFechaDesdeUtc(millis: Long): String {
    val formato = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    formato.timeZone = TimeZone.getTimeZone("UTC")
    return formato.format(Date(millis))
}