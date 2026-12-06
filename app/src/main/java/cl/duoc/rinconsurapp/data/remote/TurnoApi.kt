package cl.duoc.rinconsurapp.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface TurnoApi {
    @POST("api/usuarios/turnos")
    suspend fun asignarHabitual(
        @Body datos: TurnoRequest
    ): TurnoResponse

    @GET("api/usuarios/turnos/activos")
    suspend fun listarActivos(): List<TurnoResponse>

    @GET("api/usuarios/turnos/observadores/{observadorId}/historial")
    suspend fun historialAsignaciones(
        @Path("observadorId") observadorId: Long
    ): List<TurnoResponse>

    @GET("api/usuarios/turnos/observadores/{observadorId}/hoy")
    suspend fun consultarHoy(
        @Path("observadorId") observadorId: Long
    ): EstadoTurnoResponse

    @GET("api/usuarios/turnos/{turnoId}/excepciones")
    suspend fun listarExcepciones(
        @Path("turnoId") turnoId: Long
    ): List<ExcepcionTurnoResponse>

    @PUT("api/usuarios/turnos/observadores/{observadorId}/acceso-hoy")
    suspend fun cambiarAccesoHoy(
        @Path("observadorId") observadorId: Long,
        @Body datos: CambioAccesoRequest
    ): ExcepcionTurnoResponse

    @PUT("api/usuarios/turnos/observadores/{observadorId}/termino-hoy")
    suspend fun cambiarTerminoHoy(
        @Path("observadorId") observadorId: Long,
        @Body datos: CambioHorarioRequest
    ): ExcepcionTurnoResponse

    @POST("api/usuarios/turnos/observadores/{observadorId}/finalizar-hoy")
    suspend fun finalizarTurnoAhora(
        @Path("observadorId") observadorId: Long
    ): ExcepcionTurnoResponse

    @GET("api/usuarios/turnos/{turnoId}/movimientos")
    suspend fun listarMovimientos(
        @Path("turnoId") turnoId: Long
    ): List<MovimientoTurnoResponse>

}