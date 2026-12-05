package cl.duoc.rinconsurapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.rinconsurapp.R
import cl.duoc.rinconsurapp.model.Acceso
import cl.duoc.rinconsurapp.model.Usuario
import cl.duoc.rinconsurapp.ui.theme.PrimarioOscuro
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelFiltrosHistorial(
    panelAbierto: Boolean,
    fechaDesde: String,
    fechaHasta: String,
    accesosSeleccionados: List<String>,
    accesosDisponibles: List<Acceso>,
    mostrarFiltroObservador: Boolean,
    observadoresSeleccionados: List<Usuario>,
    observadoresDisponibles: List<Usuario>,
    cargando: Boolean,
    errorMensaje: String?,
    alAlternarPanel: () -> Unit,
    alCambiarFechaDesde: (String) -> Unit,
    alCambiarFechaHasta: (String) -> Unit,
    alAlternarAcceso: (String) -> Unit,
    alLimpiarAccesos: () -> Unit,
    alAlternarObservador: (Usuario) -> Unit,
    alLimpiarObservadores: () -> Unit,
    alBuscar: () -> Unit,
    alLimpiar: () -> Unit
) {
    var selectorFechaActivo by remember { mutableStateOf<String?>(null) }
    var menuAccesoAbierto by remember { mutableStateOf(false) }
    var dialogoObservadorAbierto by remember { mutableStateOf(false) }

    val cantidadFiltrosActivos = remember(
        fechaDesde,
        accesosSeleccionados,
        observadoresSeleccionados,
        mostrarFiltroObservador
    ) {
        var total = 0
        if (fechaDesde.isNotBlank()) total++
        if (accesosSeleccionados.isNotEmpty()) total++
        if (mostrarFiltroObservador && observadoresSeleccionados.isNotEmpty()) total++
        total
    }

    val textoAccesos = when (accesosSeleccionados.size) {
        0 -> stringResource(R.string.historial_filtro_acceso_todos)
        1 -> accesosSeleccionados.first()
        else -> stringResource(
            R.string.historial_filtro_accesos_seleccionados,
            accesosSeleccionados.size
        )
    }

    val textoObservadores = when (observadoresSeleccionados.size) {
        0 -> stringResource(R.string.historial_filtro_observador_todos)
        1 -> {
            val obs = observadoresSeleccionados.first()
            if (obs.activo) obs.nombreCompleto
            else stringResource(R.string.historial_filtro_observador_inactivo_etiqueta, obs.nombreCompleto)
        }
        else -> stringResource(
            R.string.historial_filtro_observadores_seleccionados,
            observadoresSeleccionados.size
        )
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
                        painter = painterResource(R.drawable.ic_filtro),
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
                if (fechaDesde.isNotBlank()) {
                    val etiquetaFecha = if (fechaHasta.isBlank() || fechaHasta == fechaDesde) {
                        stringResource(R.string.historial_filtro_chip_fecha, fechaDesde)
                    } else {
                        stringResource(
                            R.string.historial_filtro_chip_rango_fechas,
                            fechaDesde,
                            fechaHasta
                        )
                    }
                    AssistChip(
                        onClick = alAlternarPanel,
                        label = { Text(etiquetaFecha) }
                    )
                }
                if (accesosSeleccionados.isNotEmpty()) {
                    val etiquetaAcceso = if (accesosSeleccionados.size == 1) {
                        stringResource(
                            R.string.historial_filtro_chip_acceso,
                            accesosSeleccionados.first()
                        )
                    } else {
                        stringResource(
                            R.string.historial_filtro_chip_accesos_varios,
                            accesosSeleccionados.size
                        )
                    }
                    AssistChip(
                        onClick = alAlternarPanel,
                        label = { Text(etiquetaAcceso) }
                    )
                }
                if (mostrarFiltroObservador && observadoresSeleccionados.isNotEmpty()) {
                    val etiquetaObs = if (observadoresSeleccionados.size == 1) {
                        stringResource(
                            R.string.historial_filtro_chip_observador,
                            observadoresSeleccionados.first().nombreCompleto
                        )
                    } else {
                        stringResource(
                            R.string.historial_filtro_chip_observadores_varios,
                            observadoresSeleccionados.size
                        )
                    }
                    AssistChip(
                        onClick = alAlternarPanel,
                        label = { Text(etiquetaObs) }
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
                    // Fecha Desde (obligatoria)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !cargando) {
                                selectorFechaActivo = "DESDE"
                            }
                    ) {
                        OutlinedTextField(
                            value = fechaDesde,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(stringResource(R.string.historial_filtro_fecha_desde_label))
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

                    // Fecha Hasta (opcional)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !cargando && fechaDesde.isNotBlank()) {
                                selectorFechaActivo = "HASTA"
                            }
                    ) {
                        OutlinedTextField(
                            value = fechaHasta,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(stringResource(R.string.historial_filtro_fecha_hasta_label))
                            },
                            placeholder = {
                                Text(stringResource(R.string.historial_filtro_fecha_hasta_placeholder))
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

                    // Accesos (selección múltiple)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !cargando) {
                                    menuAccesoAbierto = true
                                }
                        ) {
                            OutlinedTextField(
                                value = textoAccesos,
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
                                    alLimpiarAccesos()
                                    menuAccesoAbierto = false
                                }
                            )
                            accesosDisponibles.forEach { acceso ->
                                val seleccionado = acceso.etiqueta in accesosSeleccionados
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Checkbox(
                                            checked = seleccionado,
                                            onCheckedChange = null
                                        )
                                    },
                                    text = { Text(acceso.etiqueta) },
                                    onClick = { alAlternarAcceso(acceso.etiqueta) }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.historial_filtro_listo),
                                        color = PrimarioOscuro,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                onClick = { menuAccesoAbierto = false }
                            )
                        }
                    }

                    // Observadores (diálogo con buscador + switch de inactivos, solo Admin)
                    if (mostrarFiltroObservador) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !cargando) {
                                    dialogoObservadorAbierto = true
                                }
                        ) {
                            OutlinedTextField(
                                value = textoObservadores,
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
                            enabled = fechaDesde.isNotBlank() && !cargando,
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

    if (dialogoObservadorAbierto && mostrarFiltroObservador) {
        DialogoSeleccionObservadores(
            observadoresDisponibles = observadoresDisponibles,
            observadoresSeleccionados = observadoresSeleccionados,
            alAlternarObservador = alAlternarObservador,
            alLimpiarObservadores = alLimpiarObservadores,
            alCerrar = { dialogoObservadorAbierto = false }
        )
    }

    if (selectorFechaActivo != null) {
        val esHasta = selectorFechaActivo == "HASTA"
        val limiteHoyUtc = remember { obtenerFinDeHoyUtcMillis() }
        val minimoDesdeUtc = remember(fechaDesde) { parsearFechaUtcMillis(fechaDesde) }
        val fechaInicial = remember(selectorFechaActivo, fechaDesde, fechaHasta) {
            if (esHasta) parsearFechaUtcMillis(fechaHasta) ?: minimoDesdeUtc
            else minimoDesdeUtc
        }

        val estadoFecha = rememberDatePickerState(
            initialSelectedDateMillis = fechaInicial,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    if (utcTimeMillis > limiteHoyUtc) return false
                    if (esHasta && minimoDesdeUtc != null && utcTimeMillis < minimoDesdeUtc) {
                        return false
                    }
                    return true
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { selectorFechaActivo = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        estadoFecha.selectedDateMillis?.let { millis ->
                            val formateada = formatearFechaDesdeUtc(millis)
                            if (esHasta) alCambiarFechaHasta(formateada)
                            else alCambiarFechaDesde(formateada)
                        }
                        selectorFechaActivo = null
                    },
                    enabled = estadoFecha.selectedDateMillis != null
                ) {
                    Text(stringResource(R.string.historial_filtro_aceptar))
                }
            },
            dismissButton = {
                TextButton(onClick = { selectorFechaActivo = null }) {
                    Text(stringResource(R.string.historial_filtro_cancelar))
                }
            }
        ) {
            DatePicker(state = estadoFecha)
        }
    }
}

@Composable
private fun DialogoSeleccionObservadores(
    observadoresDisponibles: List<Usuario>,
    observadoresSeleccionados: List<Usuario>,
    alAlternarObservador: (Usuario) -> Unit,
    alLimpiarObservadores: () -> Unit,
    alCerrar: () -> Unit
) {
    var textoBusqueda by remember { mutableStateOf("") }
    var incluirInactivos by remember {
        mutableStateOf(observadoresSeleccionados.any { !it.activo })
    }

    val consultaNormalizada = remember(textoBusqueda) {
        normalizarParaBusqueda(textoBusqueda)
    }

    val observadoresFiltrados = remember(
        observadoresDisponibles,
        incluirInactivos,
        consultaNormalizada
    ) {
        observadoresDisponibles.filter { obs ->
            val cumpleEstado = incluirInactivos || obs.activo
            val cumpleNombre = consultaNormalizada.isBlank() ||
                    normalizarParaBusqueda(obs.nombreCompleto).contains(consultaNormalizada)
            cumpleEstado && cumpleNombre
        }
    }

    AlertDialog(
        onDismissRequest = alCerrar,
        title = {
            Text(stringResource(R.string.historial_filtro_observador_dialog_titulo))
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = textoBusqueda,
                    onValueChange = { textoBusqueda = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(stringResource(R.string.historial_filtro_observador_buscar_placeholder))
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_buscar),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.historial_filtro_observador_incluir_inactivos),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = incluirInactivos,
                        onCheckedChange = { incluir ->
                            incluirInactivos = incluir
                            if (!incluir) {
                                observadoresSeleccionados
                                    .filter { !it.activo }
                                    .forEach { alAlternarObservador(it) }
                            }
                        }
                    )
                }

                if (observadoresSeleccionados.isNotEmpty()) {
                    Text(
                        text = stringResource(
                            R.string.historial_filtro_observadores_seleccionados,
                            observadoresSeleccionados.size
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimarioOscuro,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                HorizontalDivider()

                if (observadoresFiltrados.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.historial_filtro_observador_sin_coincidencias),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        items(
                            items = observadoresFiltrados,
                            key = { it.id }
                        ) { observador ->
                            val seleccionado = observadoresSeleccionados.any { it.id == observador.id }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { alAlternarObservador(observador) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = seleccionado,
                                    onCheckedChange = { alAlternarObservador(observador) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (observador.activo) {
                                        observador.nombreCompleto
                                    } else {
                                        stringResource(
                                            R.string.historial_filtro_observador_inactivo_etiqueta,
                                            observador.nombreCompleto
                                        )
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (observador.activo) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = alLimpiarObservadores,
                enabled = observadoresSeleccionados.isNotEmpty()
            ) {
                Text(stringResource(R.string.historial_filtro_limpiar))
            }
        },
        confirmButton = {
            TextButton(onClick = alCerrar) {
                Text(stringResource(R.string.historial_filtro_listo))
            }
        }
    )
}

private fun normalizarParaBusqueda(texto: String): String {
    val sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    return sinTildes.lowercase(Locale.getDefault()).trim()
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

private fun parsearFechaUtcMillis(fecha: String): Long? {
    if (fecha.isBlank()) return null
    return try {
        val formato = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        formato.parse(fecha)?.time
    } catch (_: Exception) {
        null
    }
}

private fun formatearFechaDesdeUtc(millis: Long): String {
    val formato = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    formato.timeZone = TimeZone.getTimeZone("UTC")
    return formato.format(Date(millis))
}