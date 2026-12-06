package cl.duoc.rinconsurapp.data

import cl.duoc.rinconsurapp.data.remote.*
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

class TurnoRepository(
    private val turnoApi: TurnoApi = RetrofitClient.turnoApi
) {

    suspend fun asignarHabitual(
        observadorId: Long,
        accesoId: Long,
        diasSemana: String,
        horaInicio: String,
        horaFin: String
    ): TurnoResponse = llamar {
        turnoApi.asignarHabitual(
            TurnoRequest(
                observadorId,
                accesoId,
                diasSemana,
                horaInicio,
                horaFin
            )
        )
    }

    suspend fun listarActivos(): List<TurnoResponse> =
        llamar { turnoApi.listarActivos() }

    suspend fun historialAsignaciones(
        observadorId: Long
    ): List<TurnoResponse> =
        llamar { turnoApi.historialAsignaciones(observadorId) }

    suspend fun consultarHoy(
        observadorId: Long
    ): EstadoTurnoResponse =
        llamar { turnoApi.consultarHoy(observadorId) }

    suspend fun listarExcepciones(
        turnoId: Long
    ): List<ExcepcionTurnoResponse> =
        llamar { turnoApi.listarExcepciones(turnoId) }

    suspend fun cambiarAccesoHoy(
        observadorId: Long,
        accesoId: Long
    ): ExcepcionTurnoResponse = llamar {
        turnoApi.cambiarAccesoHoy(
            observadorId,
            CambioAccesoRequest(accesoId)
        )
    }

    suspend fun cambiarTerminoHoy(
        observadorId: Long,
        horaFin: String
    ): ExcepcionTurnoResponse = llamar {
        turnoApi.cambiarTerminoHoy(
            observadorId,
            CambioHorarioRequest(horaFin)
        )
    }

    suspend fun finalizarTurnoAhora(
        observadorId: Long
    ): ExcepcionTurnoResponse =
        llamar { turnoApi.finalizarTurnoAhora(observadorId) }

    suspend fun listarMovimientos(
        turnoId: Long
    ): List<MovimientoTurnoResponse> =
        llamar { turnoApi.listarMovimientos(turnoId) }

    private suspend fun <T> llamar(
        operacion: suspend () -> T
    ): T {
        try {
            return operacion()
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            val contenido = e.response()?.errorBody()?.string()

            val mensaje = runCatching {
                val json = JSONObject(contenido.orEmpty())
                json.optString("message").ifBlank {
                    json.optString("detail")
                }
            }.getOrNull()

            val mensajeAlternativo = when (e.code()) {
                400 -> "No se puede realizar esta operación con los datos ingresados."
                403 -> "No tienes permiso para realizar esta operación."
                404 -> "No se encontró la información solicitada."
                502, 503 -> "El servicio no está disponible temporalmente."
                else -> "No fue posible completar la operación."
            }

            throw IllegalStateException(
                mensaje?.takeIf { it.isNotBlank() }
                    ?: mensajeAlternativo,
                e
            )
        } catch (e: IOException) {
            throw IllegalStateException(
                "No fue posible conectar con el servidor. Inténtalo nuevamente.",
                e
            )
        }
    }
}