package cl.duoc.rinconsurapp.viewmodel

import android.app.Application
import cl.duoc.rinconsurapp.data.ObservacionRepository
import cl.duoc.rinconsurapp.data.SesionPreferencias
import cl.duoc.rinconsurapp.data.UsuarioRepository
import cl.duoc.rinconsurapp.model.Clasificacion
import cl.duoc.rinconsurapp.model.RangoEtario
import cl.duoc.rinconsurapp.model.RegistroObservacion
import cl.duoc.rinconsurapp.model.Rol
import cl.duoc.rinconsurapp.model.Usuario
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardAdminViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var application: Application

    @Before
    fun preparar() {
        Dispatchers.setMain(testDispatcher)
        application = mockk(relaxed = true)
        mockkConstructor(ObservacionRepository::class)
        mockkConstructor(UsuarioRepository::class)
        mockkConstructor(SesionPreferencias::class)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    private fun crearAdminActivo(id: Long = 2L): Usuario = mockk(relaxed = true) {
        every { this@mockk.id } returns id
        every { rolId } returns Rol.ID_ADMIN
        every { activo } returns true
    }

    private fun crearRegistro(
        clasificacionValor: String,
        rangoValor: String
    ): RegistroObservacion = mockk(relaxed = true) {
        every { clasificacion } returns clasificacionValor
        every { rangoEtario } returns rangoValor
    }

    @Test
    fun cargarEstadisticas_sinSesion_dejaNoAutorizado() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns SesionPreferencias.SIN_SESION

        val viewModel = DashboardAdminViewModel(application)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.autorizado)
        assertEquals(0, viewModel.uiState.value.totalRegistros)
    }

    @Test
    fun cargarEstadisticas_conRolNoAdminOInactivo_dejaNoAutorizado() = runTest {
        val observador = mockk<Usuario>(relaxed = true) {
            every { rolId } returns Rol.ID_OBSERVADOR
            every { activo } returns true
        }
        every { anyConstructed<SesionPreferencias>().leer() } returns 1L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns observador

        val viewModel = DashboardAdminViewModel(application)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.autorizado)
    }

    @Test
    fun cargarEstadisticas_sinRegistros_autorizaYDejaPorcentajeNulo() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns 2L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(2L) } returns crearAdminActivo(2L)
        coEvery { anyConstructed<ObservacionRepository>().listarTodas() } returns emptyList()

        val viewModel = DashboardAdminViewModel(application)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.autorizado)
        assertEquals(0, viewModel.uiState.value.totalRegistros)
        assertNull(viewModel.uiState.value.porcentajeTransito)
    }

    @Test
    fun cargarEstadisticas_conRegistros_calculaTotalesPorcentajeYEdades() = runTest {
        val rangoEjemplo = RangoEtario.entries.first().etiqueta
        val lista = listOf(
            crearRegistro(Clasificacion.TRANSITO.etiqueta, rangoEjemplo),
            crearRegistro(Clasificacion.TRANSITO.etiqueta, rangoEjemplo),
            crearRegistro(Clasificacion.VISITA.etiqueta, rangoEjemplo),
            crearRegistro(Clasificacion.NO_DETERMINADO.etiqueta, rangoEjemplo)
        )

        every { anyConstructed<SesionPreferencias>().leer() } returns 2L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(2L) } returns crearAdminActivo(2L)
        coEvery { anyConstructed<ObservacionRepository>().listarTodas() } returns lista

        val viewModel = DashboardAdminViewModel(application)
        advanceUntilIdle()

        val estado = viewModel.uiState.value
        assertTrue(estado.autorizado)
        assertEquals(4, estado.totalRegistros)
        assertEquals(2, estado.totalTransito)
        assertEquals(1, estado.totalVisitas)
        assertEquals(1, estado.totalNoDeterminado)
        assertEquals(50f, estado.porcentajeTransito!!, 0.01f)
        assertEquals(4, estado.registrosPorEdad[rangoEjemplo])
    }

    @Test
    fun cargarEstadisticas_conExcepcion_noCrasheaYMantieneEstadoInicial() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns 2L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(2L) } throws RuntimeException("Error de red")

        val viewModel = DashboardAdminViewModel(application)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.autorizado)
    }
}