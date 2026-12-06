package cl.duoc.rinconsurapp.viewmodel

import cl.duoc.rinconsurapp.data.ObservacionRepository
import cl.duoc.rinconsurapp.data.TurnoRepository
import cl.duoc.rinconsurapp.data.UsuarioRepository
import cl.duoc.rinconsurapp.data.remote.EstadoTurnoResponse
import cl.duoc.rinconsurapp.data.remote.TurnoResponse
import cl.duoc.rinconsurapp.model.Acceso
import cl.duoc.rinconsurapp.model.Rol
import cl.duoc.rinconsurapp.model.Usuario
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)

class GestionTurnosViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    private val observador = Usuario(
        id = 3L,
        rut = "123456789",
        contrasena = "",
        nombreCompleto = "Observador de prueba",
        correo = "observador@correo.cl",
        telefono = "912345678",
        rolId = Rol.ID_OBSERVADOR
    )

    private val administrador = observador.copy(
        id = 1L,
        rolId = Rol.ID_ADMIN
    )

    private val acceso = Acceso(
        1L, "A1", "Norte", true
    )

    private val turno = TurnoResponse(
        10L, 3L, 1L, "1,3,5",
        "08:00:00", "16:00:00", true
    )

    private val hoy = EstadoTurnoResponse(
        true, "EN_TURNO", 10L, 1L,
        "2026-12-06", "08:00:00", "16:00:00"
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(testDispatcher)

        mockkConstructor(TurnoRepository::class)
        mockkConstructor(UsuarioRepository::class)
        mockkConstructor(ObservacionRepository::class)

        coEvery {
            anyConstructed<UsuarioRepository>().listarActivos()
        } returns listOf(observador, administrador)

        coEvery {
            anyConstructed<ObservacionRepository>()
                .listarTodosLosAccesos()
        } returns listOf(acceso)

        coEvery {
            anyConstructed<TurnoRepository>().listarActivos()
        } returns listOf(turno)

        coEvery {
            anyConstructed<TurnoRepository>().historialAsignaciones(3L)
        } returns listOf(turno)

        coEvery {
            anyConstructed<TurnoRepository>().consultarHoy(3L)
        } returns hoy

        coEvery {
            anyConstructed<TurnoRepository>().listarExcepciones(10L)
        } returns emptyList()

        coEvery {
            anyConstructed<TurnoRepository>().listarMovimientos(10L)
        } returns emptyList()
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun cargarDatos_filtraObservadoresYObtieneTurnos() = runTest {

        val observadoresEsperados = listOf(observador)
        val turnosEsperados = listOf(turno)


        val viewModel = GestionTurnosViewModel()
        advanceUntilIdle()


        val estado = viewModel.uiState.value

        assertEquals(observadoresEsperados, estado.observadores)
        assertEquals(turnosEsperados, estado.turnos)
        assertEquals(listOf(acceso), estado.accesos)
        assertFalse(estado.cargando)
        assertNull(estado.error)
    }

    @Test
    fun guardarAsignacion_valida_actualizaHorario() = runTest {

        val nuevoTurno = turno.copy(
            horaInicio = "09:00:00",
            horaFin = "17:00:00"
        )

        val viewModel = GestionTurnosViewModel()
        advanceUntilIdle()

        viewModel.seleccionarObservador(observador)
        advanceUntilIdle()

        viewModel.cambiarHoraInicio("09:00")
        viewModel.cambiarHoraFin("17:00")

        coEvery {
            anyConstructed<TurnoRepository>().asignarHabitual(
                3L, 1L, "1,3,5", "09:00:00", "17:00:00"
            )
        } returns nuevoTurno

        coEvery {
            anyConstructed<TurnoRepository>().listarActivos()
        } returns listOf(nuevoTurno)

        coEvery {
            anyConstructed<TurnoRepository>().historialAsignaciones(3L)
        } returns listOf(nuevoTurno)


        viewModel.guardarAsignacion()
        advanceUntilIdle()


        val estado = viewModel.uiState.value

        assertEquals(
            "Horario habitual guardado correctamente",
            estado.mensajeExito
        )

        assertEquals(listOf(nuevoTurno), estado.turnos)
        assertEquals("09:00", estado.horaInicio)
        assertEquals("17:00", estado.horaFin)
        assertNull(estado.error)

        coVerify(exactly = 1) {
            anyConstructed<TurnoRepository>().asignarHabitual(
                3L, 1L, "1,3,5", "09:00:00", "17:00:00"
            )
        }
    }

    @Test
    fun guardarAsignacion_superaDiezHoras_muestraError() = runTest {

        val viewModel = GestionTurnosViewModel()
        advanceUntilIdle()

        viewModel.seleccionarObservador(observador)
        advanceUntilIdle()

        viewModel.cambiarHoraInicio("08:00")
        viewModel.cambiarHoraFin("19:00")


        viewModel.guardarAsignacion()
        advanceUntilIdle()


        assertEquals(
            "El turno no puede superar 10 horas",
            viewModel.uiState.value.error
        )

        assertNull(viewModel.uiState.value.mensajeExito)

        coVerify(exactly = 0) {
            anyConstructed<TurnoRepository>().asignarHabitual(
                any(), any(), any(), any(), any()
            )
        }
    }
}