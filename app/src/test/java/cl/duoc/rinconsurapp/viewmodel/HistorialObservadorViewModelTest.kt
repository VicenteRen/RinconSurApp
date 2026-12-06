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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistorialObservadorViewModelTest {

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
        every { application.getString(R.string.historial_error_anular_ajena) } returns "Observacion ajena"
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

    private fun crearObservadorActivo(id: Long = 1L): Usuario = mockk(relaxed = true) {
        every { this@mockk.id } returns id
        every { rolId } returns Rol.ID_OBSERVADOR
        every { activo } returns true
        every { rut } returns "214297353"
    }

    @Test
    fun iniciarPantalla_sinSesion_dejaNoAutorizado() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns SesionPreferencias.SIN_SESION

        val viewModel = HistorialObservadorViewModel(application)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.autorizado)
    }

    @Test
    fun iniciarPantalla_conObservadorActivo_autorizaYCargaAccesos() = runTest {
        val acceso = mockk<Acceso>(relaxed = true)
        every { anyConstructed<SesionPreferencias>().leer() } returns 1L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns crearObservadorActivo(1L)
        coEvery { anyConstructed<ObservacionRepository>().listarTodosLosAccesos() } returns listOf(acceso)

        val viewModel = HistorialObservadorViewModel(application)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.autorizado)
        assertEquals(1, viewModel.uiState.value.accesos.size)
    }

    @Test
    fun iniciarPantalla_conRolDistinto_noAutoriza() = runTest {
        val admin = mockk<Usuario>(relaxed = true) {
            every { rolId } returns Rol.ID_ADMIN
            every { activo } returns true
        }
        every { anyConstructed<SesionPreferencias>().leer() } returns 2L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(2L) } returns admin

        val viewModel = HistorialObservadorViewModel(application)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.autorizado)
    }

    @Test
    fun filtros_alCambiarFechasYAccesos_actualizaEstado() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns SesionPreferencias.SIN_SESION
        val viewModel = HistorialObservadorViewModel(application)
        advanceUntilIdle()

        viewModel.onFechaHastaCambiada("01/12/2026")
        viewModel.onFechaDesdeCambiada("05/12/2026")
        assertEquals("05/12/2026", viewModel.uiState.value.fechaDesde)
        assertEquals("", viewModel.uiState.value.fechaHasta)

        viewModel.onAlternarAcceso("  ")
        assertTrue(viewModel.uiState.value.accesosSeleccionados.isEmpty())

        viewModel.onAlternarAcceso("Acceso Norte")
        assertEquals(listOf("Acceso Norte"), viewModel.uiState.value.accesosSeleccionados)

        viewModel.onAlternarAcceso("Acceso Norte")
        assertTrue(viewModel.uiState.value.accesosSeleccionados.isEmpty())

        viewModel.onAlternarAcceso("Acceso Sur")
        viewModel.onLimpiarAccesos()
        assertTrue(viewModel.uiState.value.accesosSeleccionados.isEmpty())

        viewModel.limpiarFiltros()
        assertEquals("", viewModel.uiState.value.fechaDesde)
        assertFalse(viewModel.uiState.value.busquedaHecha)
    }

    @Test
    fun buscarRegistros_conFechasInvalidas_muestraErrorCorrespondiente() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns SesionPreferencias.SIN_SESION
        val viewModel = HistorialObservadorViewModel(application)
        advanceUntilIdle()

        viewModel.buscarRegistros()
        assertEquals("Fecha obligatoria", viewModel.uiState.value.errorFiltro)

        viewModel.onFechaDesdeCambiada("99/99/2026")
        viewModel.buscarRegistros()
        assertEquals("Fecha invalida", viewModel.uiState.value.errorFiltro)

        viewModel.onFechaDesdeCambiada("01/01/2099")
        viewModel.buscarRegistros()
        assertEquals("Fecha futura", viewModel.uiState.value.errorFiltro)

        viewModel.onFechaDesdeCambiada("05/12/2026")
        viewModel.onFechaHastaCambiada("01/12/2026")
        viewModel.buscarRegistros()
        assertEquals("Rango invalido", viewModel.uiState.value.errorFiltro)
    }

    @Test
    fun buscarRegistros_conFechaValida_actualizaRegistros() = runTest {
        val registro = mockk<RegistroObservacion>(relaxed = true)
        every { anyConstructed<SesionPreferencias>().leer() } returns 1L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns crearObservadorActivo(1L)
        coEvery { anyConstructed<ObservacionRepository>().listarTodosLosAccesos() } returns emptyList()
        coEvery {
            anyConstructed<ObservacionRepository>().filtrarObservaciones(
                usuarioIds = listOf(1L),
                fechaDesde = "05/12/2026",
                fechaHasta = null,
                accesos = emptyList()
            )
        } returns listOf(registro)

        val viewModel = HistorialObservadorViewModel(application)
        advanceUntilIdle()

        viewModel.onFechaDesdeCambiada("05/12/2026")
        viewModel.buscarRegistros()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.busquedaHecha)
        assertEquals(1, viewModel.uiState.value.registros.size)
        assertNull(viewModel.uiState.value.errorFiltro)
    }

    @Test
    fun anularRegistro_conRegistroPropio_refrescaListaYRetornaExito() = runTest {
        val registro = mockk<RegistroObservacion>(relaxed = true) {
            every { id } returns 10L
            every { usuarioId } returns 1L
        }
        every { anyConstructed<SesionPreferencias>().leer() } returns 1L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns crearObservadorActivo(1L)
        coEvery { anyConstructed<ObservacionRepository>().listarTodosLosAccesos() } returns emptyList()
        coEvery { anyConstructed<ObservacionRepository>().filtrarObservaciones(any(), any(), any(), any()) } returnsMany listOf(listOf(registro), emptyList())
        coEvery { anyConstructed<ObservacionRepository>().anularObservacion(10L, "214297353", "Clave123*", "Motivo valido de prueba") } returns Unit

        val viewModel = HistorialObservadorViewModel(application)
        advanceUntilIdle()
        viewModel.onFechaDesdeCambiada("05/12/2026")
        viewModel.buscarRegistros()
        advanceUntilIdle()

        var resultadoOk = false
        var mensaje = ""
        viewModel.anularRegistro(10L, "Motivo valido de prueba", "Clave123*") { ok, msg ->
            resultadoOk = ok
            mensaje = msg
        }
        advanceUntilIdle()

        assertTrue(resultadoOk)
        assertEquals("Anulada con exito", mensaje)
        assertTrue(viewModel.uiState.value.registros.isEmpty())
    }

    @Test
    fun anularRegistro_conRegistroAjenoOInexistente_retornaError() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns 1L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns crearObservadorActivo(1L)
        coEvery { anyConstructed<ObservacionRepository>().listarTodosLosAccesos() } returns emptyList()

        val viewModel = HistorialObservadorViewModel(application)
        advanceUntilIdle()

        var resultadoOk = true
        var mensaje = ""
        viewModel.anularRegistro(999L, "Motivo valido de prueba", "Clave123*") { ok, msg ->
            resultadoOk = ok
            mensaje = msg
        }
        advanceUntilIdle()

        assertFalse(resultadoOk)
        assertEquals("Observacion ajena", mensaje)
    }

    @Test
    fun buscarRegistros_conErrorDeRepositorio_muestraMensajeError() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns 1L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns crearObservadorActivo(1L)
        coEvery { anyConstructed<ObservacionRepository>().listarTodosLosAccesos() } returns emptyList()
        coEvery { anyConstructed<ObservacionRepository>().filtrarObservaciones(any(), any(), any(), any()) } throws Exception("Fallo de red")

        val viewModel = HistorialObservadorViewModel(application)
        advanceUntilIdle()
        viewModel.onFechaDesdeCambiada("05/12/2026")
        viewModel.buscarRegistros()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.cargando)
        assertNotNull(viewModel.uiState.value.errorFiltro)
        assertEquals("Fallo de red", viewModel.uiState.value.errorFiltro)
    }
}