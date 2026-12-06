package cl.duoc.rinconsurapp.data.remote

data class TurnoRequest(
    val observadorId: Long,
    val accesoId: Long,
    val diasSemana: String,
    val horaInicio: String,
    val horaFin: String
)

data class TurnoResponse(
    val id: Long,
    val observadorId: Long,
    val accesoId: Long,
    val diasSemana: String,
    val horaInicio: String,
    val horaFin: String,
    val activo: Boolean
)

data class EstadoTurnoResponse(
    val permitido: Boolean,
    val estado: String,
    val turnoId: Long?,
    val accesoId: Long?,
    val fecha: String,
    val horaInicio: String?,
    val horaFin: String?
)

data class ExcepcionTurnoResponse(
    val id: Long,
    val turnoId: Long,
    val fecha: String,
    val accesoIdAjustado: Long?,
    val horaInicioAjustada: String?,
    val horaFinAjustada: String?,
    val finalizadoEn: String?
)

data class MovimientoTurnoResponse(
    val id: Long,
    val turnoId: Long,
    val tipo: String,
    val valorAnterior: String?,
    val valorNuevo: String?,
    val fechaHora: String
)

data class CambioAccesoRequest(
    val accesoId: Long
)

data class CambioHorarioRequest(
    val horaFin: String
)