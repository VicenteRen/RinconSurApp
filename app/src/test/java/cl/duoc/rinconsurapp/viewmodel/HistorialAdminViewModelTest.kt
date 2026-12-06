package cl.duoc.rinconsurapp.viewmodel

import android.app.Application
import cl.duoc.rinconsurapp.R
import cl.duoc.rinconsurapp.data.ObservacionRepository
import cl.duoc.rinconsurapp.data.SesionPreferencias
import cl.duoc.rinconsurapp.data.UsuarioRepository
import cl.duoc.rinconsurapp.model.Acceso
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
class HistorialAdminViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var application: Application

    @Before
    fun preparar() {
        Dispatchers.setMain(testDispatcher)
        application = mockk(relaxed = true)
        every { application.getString(R.string.historial_error_fecha_obligatoria) } returns "Fecha obligatoria"
        every { application.getString(R.string.historial_error_fecha_invalida) } returns "Fecha invalida"
        every { application.getString(R.string.historial_error_fecha_futura) } returns "Fecha futura"
        every { application.getString(R.string.historial_error_rango_fechas) } returns "Rango invalido"
        every { application.getString(R.string.historial_error_consulta) } returns "Error consulta"
        every { application.getString(R.string.historial_error_sesion) } returns "Error sesion"
        every { application.getString(R.string.historial_error_permiso_anular) } returns "Sin permiso"
        every { application.getString(R.string.historial_anulada_exito) } returns "Anulada con exito"
        every { application.getString(R.string.historial_error_anular) } returns "Error al anular"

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
        every { rut } returns "228405566"
    }

    private fun crearObservador(id: Long = 1L): Usuario = mockk(relaxed = true) {
        every { this@mockk.id } returns id
        every { rolId } returns Rol.ID_OBSERVADOR
        every { activo } returns true
    }

    @Test
    fun iniciarPantalla_conAdminActivo_cargaAccesosYSoloObservadores() = runTest {
        val admin = crearAdminActivo(2L)
        val observador = crearObservador(1L)
        val acceso = mockk<Acceso>(relaxed = true)

        every { anyConstructed<SesionPreferencias>().leer() } returns 2L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(2L) } returns admin
        coEvery { anyConstructed<ObservacionRepository>().listarTodosLosAccesos() } returns listOf(acceso)
        coEvery { anyConstructed<UsuarioRepository>().listarTodos() } returns listOf(admin, observador)

        val viewModel = HistorialAdminViewModel(application)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.autorizado)
        assertEquals(1, viewModel.uiState.value.accesos.size)
        assertEquals(1, viewModel.uiState.value.observadores.size)
        assertEquals(1L, viewModel.uiState.value.observadores.first().id)
    }

    @Test
    fun iniciarPantalla_sinSesion_noAutoriza() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns SesionPreferencias.SIN_SESION

        val viewModel = HistorialAdminViewModel(application)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.autorizado)
    }

    @Test
    fun filtros_alModificarFechasAccesosYObservadores_actualizaEstado() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns SesionPreferencias.SIN_SESION
        val viewModel = HistorialAdminViewModel(application)
        advanceUntilIdle()

        val observador = crearObservador(5L)
        viewModel.onAlternarObservador(observador)
        assertEquals(1, viewModel.uiState.value.observadoresSeleccionados.size)

        viewModel.onAlternarObservador(observador)
        assertTrue(viewModel.uiState.value.observadoresSeleccionados.isEmpty())

        viewModel.onAlternarObservador(observador)
        viewModel.onLimpiarObservadores()
        assertTrue(viewModel.uiState.value.observadoresSeleccionados.isEmpty())

        viewModel.onAlternarAcceso("Acceso Este")
        viewModel.onLimpiarAccesos()
        assertTrue(viewModel.uiState.value.accesosSeleccionados.isEmpty())

        viewModel.onFechaHastaCambiada("01/12/2026")
        viewModel.onFechaDesdeCambiada("05/12/2026")
        assertEquals("", viewModel.uiState.value.fechaHasta)

        viewModel.limpiarFiltros()
        assertEquals("", viewModel.uiState.value.fechaDesde)
        assertFalse(viewModel.uiState.value.busquedaHecha)
    }

    @Test
    fun buscarRegistros_conObservadoresSeleccionados_consultaFiltrado() = runTest {
        val admin = crearAdminActivo(2L)
        val observador = crearObservador(5L)
        val registro = mockk<RegistroObservacion>(relaxed = true)

        every { anyConstructed<SesionPreferencias>().leer() } returns 2L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(2L) } returns admin
        coEvery { anyConstructed<ObservacionRepository>().listarTodosLosAccesos() } returns emptyList()
        coEvery { anyConstructed<UsuarioRepository>().listarTodos() } returns listOf(observador)
        coEvery {
            anyConstructed<ObservacionRepository>().filtrarObservaciones(
                usuarioIds = listOf(5L),
                fechaDesde = "05/12/2026",
                fechaHasta = null,
                accesos = emptyList()
            )
        } returns listOf(registro)

        val viewModel = HistorialAdminViewModel(application)
        advanceUntilIdle()

        viewModel.onFechaDesdeCambiada("05/12/2026")
        viewModel.onAlternarObservador(observador)
        viewModel.buscarRegistros()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.busquedaHecha)
        assertEquals(1, viewModel.uiState.value.registros.size)
        assertNull(viewModel.uiState.value.errorFiltro)
    }

    @Test
    fun anularRegistro_comoAdmin_refrescaListaYRetornaExito() = runTest {
        val admin = crearAdminActivo(2L)
        every { anyConstructed<SesionPreferencias>().leer() } returns 2L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(2L) } returns admin
        coEvery { anyConstructed<ObservacionRepository>().listarTodosLosAccesos() } returns emptyList()
        coEvery { anyConstructed<UsuarioRepository>().listarTodos() } returns emptyList()
        coEvery { anyConstructed<ObservacionRepository>().anularObservacion(10L, "228405566", "Admin123*", "Motivo valido de prueba") } returns Unit
        coEvery { anyConstructed<ObservacionRepository>().filtrarObservaciones(any(), any(), any(), any()) } returns emptyList()

        val viewModel = HistorialAdminViewModel(application)
        advanceUntilIdle()
        viewModel.onFechaDesdeCambiada("05/12/2026")

        var resultadoOk = false
        var mensaje = ""
        viewModel.anularRegistro(10L, "Motivo valido de prueba", "Admin123*") { ok, msg ->
            resultadoOk = ok
            mensaje = msg
        }
        advanceUntilIdle()

        assertTrue(resultadoOk)
        assertEquals("Anulada con exito", mensaje)
    }

    @Test
    fun anularRegistro_sinSesion_retornaError() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns SesionPreferencias.SIN_SESION
        val viewModel = HistorialAdminViewModel(application)
        advanceUntilIdle()

        var resultadoOk = true
        var mensaje = ""
        viewModel.anularRegistro(10L, "Motivo valido de prueba", "Admin123*") { ok, msg ->
            resultadoOk = ok
            mensaje = msg
        }
        advanceUntilIdle()

        assertFalse(resultadoOk)
        assertEquals("Error sesion", mensaje)
    }
}