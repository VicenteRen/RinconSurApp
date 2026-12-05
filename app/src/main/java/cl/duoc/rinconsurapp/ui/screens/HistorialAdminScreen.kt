package cl.duoc.rinconsurapp.ui.screens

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.rinconsurapp.R
import cl.duoc.rinconsurapp.model.RegistroObservacion
import cl.duoc.rinconsurapp.model.Usuario
import cl.duoc.rinconsurapp.ui.components.DialogoAnularObservacion
import cl.duoc.rinconsurapp.ui.components.PanelFiltrosHistorial
import cl.duoc.rinconsurapp.ui.theme.Primario
import cl.duoc.rinconsurapp.viewmodel.HistorialAdminUiState
import cl.duoc.rinconsurapp.viewmodel.HistorialAdminViewModel
import kotlinx.coroutines.launch
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

@Composable
fun HistorialAdminScreen(
    onAbrirMenu: () -> Unit = {},
    viewModel: HistorialAdminViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HistorialAdminContent(
        uiState = uiState,
        alCambiarFechaDesde = { viewModel.onFechaDesdeCambiada(it) },
        alCambiarFechaHasta = { viewModel.onFechaHastaCambiada(it) },
        alAlternarAcceso = { viewModel.onAlternarAcceso(it) },
        alLimpiarAccesos = { viewModel.onLimpiarAccesos() },
        alAlternarObservador = { viewModel.onAlternarObservador(it) },
        alLimpiarObservadores = { viewModel.onLimpiarObservadores() },
        alBuscar = { viewModel.buscarRegistros() },
        alLimpiar = { viewModel.limpiarFiltros() },
        alAnular = { id, motivo, contrasena, onResultado ->
            viewModel.anularRegistro(
                idRegistro = id,
                motivo = motivo,
                contrasena = contrasena,
                onResultado = onResultado
            )
        },
        onAbrirMenu = onAbrirMenu
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialAdminContent(
    uiState: HistorialAdminUiState,
    alCambiarFechaDesde: (String) -> Unit,
    alCambiarFechaHasta: (String) -> Unit,
    alAlternarAcceso: (String) -> Unit,
    alLimpiarAccesos: () -> Unit,
    alAlternarObservador: (Usuario) -> Unit,
    alLimpiarObservadores: () -> Unit,
    alBuscar: () -> Unit,
    alLimpiar: () -> Unit,
    alAnular: (
        Long,
        String,
        String,
        (Boolean, String) -> Unit
    ) -> Unit,
    onAbrirMenu: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var panelAbierto by remember { mutableStateOf(true) }

    LaunchedEffect(uiState.errorFiltro) {
        if (!uiState.errorFiltro.isNullOrBlank()) {
            panelAbierto = true
        }
    }

    val filtrosActivos = listOf(
        uiState.fechaDesde.isNotBlank(),
        uiState.accesosSeleccionados.isNotEmpty(),
        uiState.observadoresSeleccionados.isNotEmpty()
    ).count { it }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.historial_admin_titulo), // en Observador: historial_observador_titulo
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onAbrirMenu) {
                        Icon(
                            painter = painterResource(R.drawable.ic_menu),
                            contentDescription = stringResource(
                                R.string.dashboard_abrir_menu
                            )
                        )
                    }
                },
                actions = {
                    if (uiState.autorizado) {
                        IconButton(onClick = { panelAbierto = !panelAbierto }) {
                            BadgedBox(
                                badge = {
                                    if (filtrosActivos > 0) {
                                        Badge { Text(filtrosActivos.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_filtro),
                                    contentDescription = stringResource(
                                        R.string.historial_filtros_mostrar
                                    )
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Primario,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            if (!uiState.autorizado) {
                Text(
                    stringResource(R.string.historial_admin_acceso)
                )
            } else {
                PanelFiltrosHistorial(
                    panelAbierto = panelAbierto,
                    fechaDesde = uiState.fechaDesde,
                    fechaHasta = uiState.fechaHasta,
                    accesosSeleccionados = uiState.accesosSeleccionados,
                    accesosDisponibles = uiState.accesos,
                    mostrarFiltroObservador = true,
                    observadoresSeleccionados = uiState.observadoresSeleccionados,
                    observadoresDisponibles = uiState.observadores,
                    cargando = uiState.cargando,
                    errorMensaje = uiState.errorFiltro,
                    alAlternarPanel = { panelAbierto = !panelAbierto },
                    alCambiarFechaDesde = alCambiarFechaDesde,
                    alCambiarFechaHasta = alCambiarFechaHasta,
                    alAlternarAcceso = alAlternarAcceso,
                    alLimpiarAccesos = alLimpiarAccesos,
                    alAlternarObservador = alAlternarObservador,
                    alLimpiarObservadores = alLimpiarObservadores,
                    alBuscar = {
                        panelAbierto = false
                        alBuscar()
                    },
                    alLimpiar = alLimpiar
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (uiState.cargando) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Primario)
                    }
                } else if (!uiState.busquedaHecha) {
                    Text(
                        text = stringResource(R.string.historial_sin_busqueda),
                        style = MaterialTheme.typography.bodyLarge
                    )
                } else if (uiState.registros.isEmpty()) {
                    Text(
                        text = stringResource(R.string.historial_sin_resultados_filtro),
                        style = MaterialTheme.typography.bodyLarge
                    )
                } else {
                    Text(
                        text = stringResource(
                            R.string.historial_total_registros,
                            uiState.registros.size
                        ),
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = uiState.registros,
                            key = { it.id }
                        ) { registro ->

                            TarjetaRegistroAdmin(
                                registro = registro,
                                alAnular = { motivo, contrasena, onResultado ->
                                    alAnular(
                                        registro.id,
                                        motivo,
                                        contrasena,
                                        onResultado
                                    )
                                },
                                onExito = { mensaje ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(mensaje)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaRegistroAdmin(
    registro: RegistroObservacion,
    alAnular: (
        String,
        String,
        (Boolean, String) -> Unit
    ) -> Unit,
    onExito: (String) -> Unit
) {
    var mostrarConfirmacion by remember {
        mutableStateOf(false)
    }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = registro.clasificacion,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                stringResource(
                    R.string.historial_rango_etario,
                    registro.rangoEtario
                )
            )

            Text(
                stringResource(
                    R.string.historial_compania,
                    registro.compania
                )
            )

            if (registro.accesoDestino != null) {
                Text(
                    stringResource(
                        R.string.historial_destino,
                        registro.accesoDestino
                    )
                )
            }

            Text(
                stringResource(
                    R.string.historial_fecha_hora,
                    registro.fechaHora
                )
            )

            Text(
                stringResource(
                    R.string.historial_registrado_por,
                    registro.nombreObservador
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    mostrarConfirmacion = true
                }
            ) {
                Text(stringResource(R.string.historial_anular_observacion))
            }
        }
    }

    if (mostrarConfirmacion) {
        DialogoAnularObservacion(
            onCerrar = {
                mostrarConfirmacion = false
            },
            onConfirmar = alAnular,
            onExito = onExito
        )
    }
}