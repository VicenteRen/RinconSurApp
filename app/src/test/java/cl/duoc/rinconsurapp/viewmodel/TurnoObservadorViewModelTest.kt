package cl.duoc.rinconsurapp.viewmodel

import cl.duoc.rinconsurapp.data.ObservacionRepository
import cl.duoc.rinconsurapp.data.TurnoRepository
import cl.duoc.rinconsurapp.data.remote.EstadoTurnoResponse
import cl.duoc.rinconsurapp.data.remote.TurnoResponse
import cl.duoc.rinconsurapp.model.Acceso
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class TurnoObservadorViewModelTest {

    private lateinit var turnos: TurnoRepository
    private lateinit var observaciones: ObservacionRepository
    private lateinit var viewModel: TurnoObservadorViewModel

    private val acceso = Acceso(
        1L, "A1", "Norte", true
    )

    private val habitual = TurnoResponse(
        10L, 3L, 1L, "1,3,5",
        "08:00:00", "16:00:00", true
    )

    private val hoy = EstadoTurnoResponse(
        true, "EN_TURNO", 10L, 1L,
        "2026-12-06", "08:00:00", "16:00:00"
    )

    @Before
    fun preparar() {
        turnos = mockk()
        observaciones = mockk()

        viewModel = TurnoObservadorViewModel(
            turnos = turnos,
            observaciones = observaciones
        )

        coEvery {
            turnos.historialAsignaciones(3L)
        } returns listOf(habitual)

        coEvery {
            observaciones.listarTodosLosAccesos()
        } returns listOf(acceso)
    }

    @After
    fun limpiar() {
        unmockkAll()
    }

    @Test
    fun actualizar_conTurnoActivo_permiteRegistrar() = runTest {

        coEvery {
            turnos.consultarHoy(3L)
        } returns hoy


        viewModel.actualizar(3L)


        val estado = viewModel.estado.value

        assertTrue(estado.permitido)
        assertEquals(acceso, estado.accesoAsignado)
        assertEquals(habitual, estado.habitual)
        assertNull(estado.error)

        assertEquals(
            "Puedes registrar observaciones.",
            estado.mensaje
        )
    }

    @Test
    fun actualizar_fueraDeHorario_bloqueaRegistro() = runTest {

        coEvery {
            turnos.consultarHoy(3L)
        } returns hoy.copy(
            permitido = false,
            estado = "FUERA_HORARIO"
        )


        viewModel.actualizar(3L)


        val estado = viewModel.estado.value

        assertFalse(estado.permitido)

        assertEquals(
            "FUERA_HORARIO",
            estado.hoy?.estado
        )

        assertEquals(
            "Estás fuera de tu horario de trabajo.",
            estado.mensaje
        )
    }

    @Test
    fun actualizar_conErrorDeConexion_bloqueaRegistro() = runTest {

        coEvery {
            turnos.consultarHoy(3L)
        } throws Exception("Error de conexión")


        viewModel.actualizar(3L)


        val estado = viewModel.estado.value

        assertFalse(estado.permitido)
        assertNull(estado.hoy)

        assertEquals(
            "Error de conexión",
            estado.error
        )

        assertEquals(
            "Error de conexión",
            estado.mensaje
        )
    }
}