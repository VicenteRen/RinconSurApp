package cl.duoc.rinconsurapp.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.rinconsurapp.R
import cl.duoc.rinconsurapp.model.Acceso
import cl.duoc.rinconsurapp.ui.components.BotonPrincipal
import cl.duoc.rinconsurapp.ui.components.TarjetaSeccion
import cl.duoc.rinconsurapp.ui.theme.Primario
import cl.duoc.rinconsurapp.viewmodel.GestionTurnosViewModel
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GestionTurnosScreen(
    onAbrirMenu: () -> Unit = {},
    viewModel: GestionTurnosViewModel = viewModel()
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    var pantalla by remember { mutableStateOf("LISTADO") }
    var buscador by remember { mutableStateOf("") }
    var mostrarFinalizar by remember { mutableStateOf(false) }
    var mostrarCambioAcceso by remember { mutableStateOf(false) }
    var mostrarCambioHorario by remember { mutableStateOf(false) }
    var nuevoTermino by remember { mutableStateOf("") }

    val snackbar = remember { SnackbarHostState() }

    val habitual = estado.historial.firstOrNull { it.activo }
    val hoy = estado.turnoHoy
    val accesosActivos = estado.accesos.filter { it.activo }

    fun nombreAcceso(id: Long?): String {
        if (id == null) return "Sin acceso asignado"
        return estado.accesos.firstOrNull { it.id == id }?.etiqueta
            ?: "Acceso no disponible"
    }

    LaunchedEffect(estado.error, estado.mensajeExito) {
        val mensaje = estado.error ?: estado.mensajeExito

        if (mensaje != null) {
            snackbar.showSnackbar(mensaje)
            viewModel.limpiarMensajes()
        }
    }

    BackHandler(enabled = pantalla != "LISTADO") {
        pantalla = when (pantalla) {
            "HISTORIAL", "ASIGNACION" -> "DETALLE"
            else -> "LISTADO"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (pantalla) {
                            "DETALLE" -> "Detalle del turno"
                            "ASIGNACION" -> "Horario habitual"
                            "HISTORIAL" -> "Historial de cambios"
                            else -> "Gestión de turnos"
                        }
                    )
                },
                navigationIcon = {
                    if (pantalla == "LISTADO") {
                        IconButton(onClick = onAbrirMenu) {
                            Icon(
                                painter = painterResource(R.drawable.ic_menu),
                                contentDescription = "Abrir menú"
                            )
                        }
                    } else {
                        IconButton(
                            onClick = {
                                pantalla = when (pantalla) {
                                    "HISTORIAL", "ASIGNACION" -> "DETALLE"
                                    else -> "LISTADO"
                                }
                            }
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_volver),
                                contentDescription = "Volver",
                                tint = Color.White
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Primario,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (estado.cargando) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }

            when (pantalla) {
                "LISTADO" -> {

                    OutlinedTextField(
                        value = buscador,
                        onValueChange = { buscador = it },
                        label = { Text("Buscar observador") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    TextButton(
                        onClick = { viewModel.cargarDatos() },
                        enabled = !estado.cargando
                    ) {
                        Text("Actualizar")
                    }

                    val observadores = estado.observadores.filter {
                        it.nombreCompleto.contains(
                            buscador,
                            ignoreCase = true
                        )
                    }

                    if (observadores.isEmpty() && !estado.cargando) {
                        Text("No hay observadores disponibles")
                    }

                    observadores.forEach { usuario ->
                        val turno = estado.turnos.firstOrNull {
                            it.observadorId == usuario.id
                        }

                        TarjetaSeccion(titulo = usuario.nombreCompleto) {
                            if (turno == null) {
                                Text("Sin horario asignado")
                            } else {
                                Text(nombreAcceso(turno.accesoId))
                                Text(formatearDiasTurno(turno.diasSemana))
                                Text(
                                    "${turno.horaInicio.take(5)} - " +
                                            turno.horaFin.take(5)
                                )
                            }

                            BotonPrincipal(
                                texto = if (turno == null) {
                                    "Asignar turno"
                                } else {
                                    "Gestionar turno"
                                },
                                habilitado = !estado.cargando,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    viewModel.seleccionarObservador(usuario)
                                    pantalla = "DETALLE"
                                }
                            )
                        }
                    }
                }

                "DETALLE" -> {

                    Text(
                        estado.observadorSeleccionado?.nombreCompleto.orEmpty(),
                        style = MaterialTheme.typography.titleLarge
                    )

                    TarjetaSeccion(titulo = "Horario habitual") {
                        if (habitual == null) {
                            Text("Sin asignación habitual")
                        } else {
                            Text(nombreAcceso(habitual.accesoId))
                            Text(formatearDiasTurno(habitual.diasSemana))
                            Text(
                                "${habitual.horaInicio.take(5)} - " +
                                        habitual.horaFin.take(5)
                            )
                        }

                        BotonPrincipal(
                            texto = if (habitual == null) {
                                "Asignar horario"
                            } else {
                                "Modificar horario habitual"
                            },
                            modifier = Modifier.fillMaxWidth(),
                            habilitado = !estado.cargando,
                            onClick = { pantalla = "ASIGNACION" }
                        )
                    }

                    if (habitual != null) {
                        TarjetaSeccion(titulo = "Jornada de hoy") {
                            Text(
                                textoEstadoTurno(hoy?.estado),
                                color = if (hoy?.permitido == true) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )

                            Text(nombreAcceso(hoy?.accesoId))

                            if (hoy?.horaInicio != null && hoy.horaFin != null) {
                                Text(
                                    "${hoy.horaInicio.take(5)} - " +
                                            hoy.horaFin.take(5)
                                )
                            }

                            OutlinedButton(
                                onClick = { mostrarCambioAcceso = true },
                                enabled = !estado.cargando,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Cambiar acceso de hoy")
                            }

                            OutlinedButton(
                                onClick = {
                                    nuevoTermino = hoy?.horaFin?.take(5).orEmpty()
                                    mostrarCambioHorario = true
                                },
                                enabled = !estado.cargando,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Modificar término de hoy")
                            }

                            OutlinedButton(
                                onClick = { mostrarFinalizar = true },
                                enabled = !estado.cargando,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text("Finalizar turno ahora")
                            }
                        }

                        OutlinedButton(
                            onClick = { pantalla = "HISTORIAL" },
                            enabled = !estado.cargando,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Ver historial de cambios")
                        }
                    }

                    TextButton(
                        onClick = { viewModel.actualizarDetalle() },
                        enabled = !estado.cargando
                    ) {
                        Text("Actualizar información")
                    }
                }

                "ASIGNACION" -> {

                    Text(
                        estado.observadorSeleccionado?.nombreCompleto.orEmpty(),
                        style = MaterialTheme.typography.titleLarge
                    )

                    TarjetaSeccion(titulo = "Acceso habitual") {
                        SelectorAccesoTurno(
                            accesos = accesosActivos,
                            seleccionado = estado.accesoSeleccionado,
                            onSeleccionar = viewModel::seleccionarAcceso
                        )
                    }

                    TarjetaSeccion(titulo = "Días laborales") {
                        val nombres = listOf(
                            "L", "M", "X", "J", "V", "S", "D"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            nombres.forEachIndexed { indice, nombre ->
                                FilterChip(
                                    selected = indice + 1 in estado.diasSeleccionados,
                                    onClick = {
                                        viewModel.seleccionarDia(indice + 1)
                                    },
                                    label = { Text(nombre) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text(
                            "${estado.diasSeleccionados.size} días seleccionados",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    TarjetaSeccion(titulo = "Horario") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = estado.horaInicio,
                                onValueChange = { valor ->
                                    if (valor.matches(Regex("^[0-9]{0,2}(:[0-9]{0,2})?$"))) {
                                        viewModel.cambiarHoraInicio(valor)
                                    }
                                },
                                label = { Text("Inicio") },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text
                                ),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )

                            OutlinedTextField(
                                value = estado.horaFin,
                                onValueChange = { valor ->
                                    if (valor.matches(Regex("^[0-9]{0,2}(:[0-9]{0,2})?$"))) {
                                        viewModel.cambiarHoraFin(valor)
                                    }
                                },
                                label = { Text("Término") },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text
                                ),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            "Horario permitido: 08:00 a 22:00. Máximo 10 horas diarias.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    BotonPrincipal(
                        texto = "Guardar horario habitual",
                        modifier = Modifier.fillMaxWidth(),
                        habilitado = !estado.cargando,
                        onClick = viewModel::guardarAsignacion
                    )

                    Text(
                        "El horario se repetirá todas las semanas.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                "HISTORIAL" -> {
                    HistorialMovimientosTurno(
                        movimientos = estado.movimientos,
                        accesos = estado.accesos
                    )
                }
            }
        }
    }

    if (mostrarCambioAcceso) {
        var accesoNuevo by remember {
            mutableStateOf(hoy?.accesoId)
        }

        AlertDialog(
            onDismissRequest = { mostrarCambioAcceso = false },
            title = { Text("Cambiar acceso de hoy") },
            text = {
                SelectorAccesoTurno(
                    accesos = accesosActivos,
                    seleccionado = accesoNuevo,
                    onSeleccionar = { accesoNuevo = it }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = accesoNuevo != null && !estado.cargando,
                    onClick = {
                        accesoNuevo?.let {
                            viewModel.cambiarAccesoHoy(it)
                        }
                        mostrarCambioAcceso = false
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mostrarCambioAcceso = false }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (mostrarCambioHorario) {
        AlertDialog(
            onDismissRequest = { mostrarCambioHorario = false },
            title = { Text("Modificar término de hoy") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("El cambio solamente afectará la jornada de hoy.")

                    OutlinedTextField(
                        value = nuevoTermino,
                        onValueChange = { valor ->
                            if (valor.matches(Regex("^[0-9]{0,2}(:[0-9]{0,2})?$"))) {
                                nuevoTermino = valor
                            }
                        },
                        label = { Text("Nueva hora de término") },
                        placeholder = { Text("HH:mm") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text
                        ),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !estado.cargando,
                    onClick = {
                        viewModel.cambiarTerminoHoy(nuevoTermino)
                        mostrarCambioHorario = false
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mostrarCambioHorario = false }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (mostrarFinalizar) {
        AlertDialog(
            onDismissRequest = { mostrarFinalizar = false },
            title = { Text("Finalizar jornada") },
            text = {
                Text(
                    "El observador dejará de poder registrar durante el resto del día. Su horario habitual se mantendrá."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !estado.cargando,
                    onClick = {
                        viewModel.finalizarTurnoAhora()
                        mostrarFinalizar = false
                    }
                ) {
                    Text(
                        "Finalizar",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mostrarFinalizar = false }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun SelectorAccesoTurno(
    accesos: List<Acceso>,
    seleccionado: Long?,
    onSeleccionar: (Long) -> Unit
) {
    var expandido by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expandido = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                accesos.firstOrNull {
                    it.id == seleccionado
                }?.etiqueta ?: "Seleccionar acceso"
            )
        }

        DropdownMenu(
            expanded = expandido,
            onDismissRequest = { expandido = false }
        ) {
            accesos.forEach { acceso ->
                DropdownMenuItem(
                    text = { Text(acceso.etiqueta) },
                    onClick = {
                        onSeleccionar(acceso.id)
                        expandido = false
                    }
                )
            }
        }
    }

    if (accesos.isEmpty()) {
        Text(
            "No hay accesos habilitados",
            color = MaterialTheme.colorScheme.error
        )
    }
}

internal fun formatearDiasTurno(dias: String): String {
    val nombres = listOf(
        "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"
    )

    return dias.split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..7 }
        .distinct()
        .sorted()
        .joinToString(", ") { nombres[it - 1] }
}

internal fun textoEstadoTurno(estado: String?): String {
    return when (estado) {
        "EN_TURNO" -> "En turno"
        "FUERA_HORARIO" -> "Fuera del horario laboral"
        "DIA_LIBRE" -> "Día libre"
        "FINALIZADO_HOY" -> "Jornada finalizada"
        "SIN_TURNO" -> "Sin turno asignado"
        else -> "Estado no disponible"
    }
}