package cl.duoc.rinconsurapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import cl.duoc.rinconsurapp.R
import cl.duoc.rinconsurapp.ui.components.TarjetaSeccion
import cl.duoc.rinconsurapp.ui.theme.Primario
import cl.duoc.rinconsurapp.viewmodel.TurnoObservadorUiState

@Composable
fun ResumenTurnoObservador(
    estado: TurnoObservadorUiState
) {
    TarjetaSeccion(titulo = "Mi turno de hoy") {
        Text(textoEstadoTurno(estado.hoy?.estado))

        if (estado.hoy?.estado != "DIA_LIBRE") {
            val acceso = estado.accesos.firstOrNull {
                it.id == estado.hoy?.accesoId
            }

            if (acceso != null) {
                Text(acceso.etiqueta)
            }

            val inicio = estado.hoy?.horaInicio
            val fin = estado.hoy?.horaFin

            if (inicio != null && fin != null) {
                Text("${inicio.take(5)} - ${fin.take(5)}")
            }
        }

        Text(
            text = estado.mensaje,
            color = if (estado.permitido) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
fun HorarioHabitualObservador(
    estado: TurnoObservadorUiState
) {
    TarjetaSeccion(titulo = "Mi horario laboral") {
        val habitual = estado.habitual

        if (habitual == null) {
            Text(
                estado.error ?: if (estado.hoy == null) {
                    "Consultando horario..."
                } else {
                    "Sin horario asignado"
                }
            )
        } else {
            Text(formatearDiasTurno(habitual.diasSemana))

            Text(
                "${habitual.horaInicio.take(5)} - " +
                        habitual.horaFin.take(5)
            )

            Text(
                estado.accesos.firstOrNull {
                    it.id == habitual.accesoId
                }?.etiqueta ?: "Acceso no disponible"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TurnoObservadorBloqueado(
    estado: TurnoObservadorUiState,
    onAbrirMenu: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi turno") },
                navigationIcon = {
                    IconButton(onClick = onAbrirMenu) {
                        Icon(
                            painterResource(R.drawable.ic_menu),
                            contentDescription = "Abrir menú"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Primario,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ResumenTurnoObservador(estado)

            Text("Puedes acceder a tu perfil desde el menú.")
        }
    }
}