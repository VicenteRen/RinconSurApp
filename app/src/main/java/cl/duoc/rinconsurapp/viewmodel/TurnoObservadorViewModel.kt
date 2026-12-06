package cl.duoc.rinconsurapp.viewmodel

import androidx.lifecycle.ViewModel
import cl.duoc.rinconsurapp.data.TurnoRepository
import cl.duoc.rinconsurapp.data.ObservacionRepository
import cl.duoc.rinconsurapp.data.remote.EstadoTurnoResponse
import cl.duoc.rinconsurapp.data.remote.TurnoResponse
import cl.duoc.rinconsurapp.model.Acceso
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TurnoObservadorUiState(
    val usuarioId: Long? = null,
    val hoy: EstadoTurnoResponse? = null,
    val habitual: TurnoResponse? = null,
    val accesos: List<Acceso> = emptyList(),
    val error: String? = null
) {
    val accesoAsignado: Acceso?
        get() = accesos.firstOrNull {
            it.id == hoy?.accesoId && it.activo
        }

    val permitido: Boolean
        get() = error == null &&
                hoy?.permitido == true &&
                accesoAsignado != null

    val mensaje: String
        get() = error ?: when {
            hoy == null ->
                "Consultando tu turno..."

            hoy.estado == "SIN_TURNO" ->
                "No tienes un turno activo. Contacta al administrador."

            hoy.estado == "DIA_LIBRE" ->
                "Hoy no tienes jornada laboral."

            hoy.estado == "FINALIZADO_HOY" ->
                "Tu jornada de hoy fue finalizada."

            hoy.estado == "FUERA_HORARIO" ->
                "Estás fuera de tu horario de trabajo."

            hoy.permitido && accesoAsignado == null ->
                "El acceso asignado no está habilitado. Contacta al administrador."

            permitido ->
                "Puedes registrar observaciones."

            else ->
                "No tienes un turno activo. Contacta al administrador."
        }
}

class TurnoObservadorViewModel(
    private val turnos: TurnoRepository = TurnoRepository(),
    private val observaciones: ObservacionRepository = ObservacionRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow(TurnoObservadorUiState())
    val estado = _estado.asStateFlow()

    fun limpiar(usuarioId: Long? = null) {
        _estado.value = TurnoObservadorUiState(
            usuarioId = usuarioId
        )
    }

    suspend fun actualizar(usuarioId: Long) {
        if (_estado.value.usuarioId != usuarioId) {
            limpiar(usuarioId)
        }

        try {
            val habitual = turnos.historialAsignaciones(usuarioId)
                .firstOrNull { it.activo }

            val accesos = observaciones.listarTodosLosAccesos()
            val hoy = turnos.consultarHoy(usuarioId)

            if (_estado.value.usuarioId == usuarioId) {
                _estado.value = TurnoObservadorUiState(
                    usuarioId = usuarioId,
                    hoy = hoy,
                    habitual = habitual,
                    accesos = accesos
                )
            }

        } catch (e: CancellationException) {
            throw e

        } catch (e: Exception) {
            if (_estado.value.usuarioId == usuarioId) {
                _estado.value = _estado.value.copy(
                    hoy = null,
                    error = e.message ?: "No fue posible consultar tu turno."
                )
            }
        }
    }
}