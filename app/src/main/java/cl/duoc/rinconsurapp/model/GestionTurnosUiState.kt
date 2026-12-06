package cl.duoc.rinconsurapp.model

import cl.duoc.rinconsurapp.data.remote.*

data class GestionTurnosUiState(
    val observadores: List<Usuario> = emptyList(),
    val accesos: List<Acceso> = emptyList(),
    val turnos: List<TurnoResponse> = emptyList(),
    val historial: List<TurnoResponse> = emptyList(),
    val excepciones: List<ExcepcionTurnoResponse> = emptyList(),
    val movimientos: List<MovimientoTurnoResponse> = emptyList(),
    val observadorSeleccionado: Usuario? = null,
    val accesoSeleccionado: Long? = null,
    val turnoHoy: EstadoTurnoResponse? = null,
    val diasSeleccionados: Set<Int> = emptySet(),
    val horaInicio: String = "08:00",
    val horaFin: String = "16:00",
    val cargando: Boolean = false,
    val error: String? = null,
    val mensajeExito: String? = null
)