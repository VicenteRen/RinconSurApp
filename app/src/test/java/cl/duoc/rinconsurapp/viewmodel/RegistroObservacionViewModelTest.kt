package cl.duoc.rinconsurapp.viewmodel

import android.content.Context
import cl.duoc.rinconsurapp.data.ObservacionRepository
import cl.duoc.rinconsurapp.data.SesionPreferencias
import cl.duoc.rinconsurapp.data.UsuarioRepository
import cl.duoc.rinconsurapp.model.Acceso
import cl.duoc.rinconsurapp.model.Clasificacion
import cl.duoc.rinconsurapp.model.Compania
import cl.duoc.rinconsurapp.model.RangoEtario
import cl.duoc.rinconsurapp.model.Usuario
import io.mockk.coEvery
import io.mockk.coVerify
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RegistroObservacionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun preparar() {
        Dispatchers.setMain(testDispatcher)
        mockkConstructor(ObservacionRepository::class)
        mockkConstructor(UsuarioRepository::class)
        mockkConstructor(SesionPreferencias::class)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    private fun crearAccesoMock(codigo: String, etiqueta: String): Acceso = mockk(relaxed = true) {
        every { this@mockk.codigo } returns codigo
        every { this@mockk.etiqueta } returns etiqueta
    }

    @Test
    fun cargarNombreObservador_conSesionValidaYSinSesion_cargaNombre() = runTest {
        val context = mockk<Context>(relaxed = true)
        val usuario = mockk<Usuario>(relaxed = true) {
            every { nombreCompleto } returns "Vicente Ponce"
        }
        every { anyConstructed<SesionPreferencias>().leer() } returns 5L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(5L) } returns usuario

        val viewModel = RegistroObservacionViewModel()
        viewModel.cargarNombreObservador(context)
        advanceUntilIdle()

        assertEquals("Vicente Ponce", viewModel.uiState.value.nombreObservador)

        every { anyConstructed<SesionPreferencias>().leer() } returns SesionPreferencias.SIN_SESION
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } throws RuntimeException("Error")
        viewModel.cargarNombreObservador(context)
        advanceUntilIdle()

        assertEquals("Vicente Ponce", viewModel.uiState.value.nombreObservador)
    }

    @Test
    fun cargarAccesos_mantieneSeleccionSiSigueActivaOUsaPrimero() = runTest {
        val a1 = crearAccesoMock("A1", "A1 - Norte")
        val a2 = crearAccesoMock("A2", "A2 - Sur")
        coEvery { anyConstructed<ObservacionRepository>().listarAccesosActivos() } returnsMany listOf(
            listOf(a1, a2),
            listOf(a1, a2),
            listOf(a1)
        )

        val viewModel = RegistroObservacionViewModel()
        viewModel.cargarAccesos()
        advanceUntilIdle()
        assertEquals("A1", viewModel.uiState.value.accesoDestino?.codigo)

        viewModel.onAccesoDestinoSeleccionado(a2)
        viewModel.cargarAccesos()
        advanceUntilIdle()
        assertEquals("A2", viewModel.uiState.value.accesoDestino?.codigo)

        viewModel.cargarAccesos()
        advanceUntilIdle()
        assertEquals("A1", viewModel.uiState.value.accesoDestino?.codigo)
    }

    @Test
    fun selectoresYLimpiar_actualizanYRestauranCampos() {
        val viewModel = RegistroObservacionViewModel()
        val acceso = crearAccesoMock("A1", "A1 - Norte")
        val clasificacion = Clasificacion.entries.last()
        val rango = RangoEtario.entries.last()
        val compania = Compania.entries.last()

        viewModel.onAccesoDestinoSeleccionado(acceso)
        viewModel.onClasificacionSeleccionada(clasificacion)
        viewModel.onRangoEtarioSeleccionado(rango)
        viewModel.onCompaniaSeleccionada(compania)
        viewModel.onTieneComprasCambia(true)

        val estado = viewModel.uiState.value
        assertEquals(acceso, estado.accesoDestino)
        assertEquals(clasificacion, estado.clasificacion)
        assertEquals(rango, estado.rangoEtario)
        assertEquals(compania, estado.compania)
        assertTrue(estado.tieneComprasExternas)

        viewModel.onLimpiar()
        assertFalse(viewModel.uiState.value.tieneComprasExternas)
        assertEquals(acceso, viewModel.uiState.value.accesoDestino)
    }

    @Test
    fun onRegistrar_sinNombreCargado_buscaUsuarioGuardaYLlamaOnExito() = runTest {
        val usuario = mockk<Usuario>(relaxed = true) {
            every { nombreCompleto } returns "Observador Uno"
        }
        val acceso = crearAccesoMock("A1", "A1 - Norte")
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns usuario
        coEvery { anyConstructed<ObservacionRepository>().guardarObservacion(any()) } returns mockk(relaxed = true)

        val viewModel = RegistroObservacionViewModel()
        viewModel.onAccesoDestinoSeleccionado(acceso)
        viewModel.onTieneComprasCambia(true)

        var exito = false
        var error = ""
        viewModel.onRegistrar(onExito = { exito = true }, onError = { error = it })
        advanceUntilIdle()

        assertTrue(exito)
        assertEquals("", error)
        assertTrue(viewModel.uiState.value.registroExitoso)
        assertEquals("Observador Uno", viewModel.uiState.value.nombreObservador)
        coVerify(exactly = 1) { anyConstructed<ObservacionRepository>().guardarObservacion(any()) }
    }

    @Test
    fun onRegistrar_conErrorDeRepositorio_invocaOnError() = runTest {
        val usuario = mockk<Usuario>(relaxed = true) {
            every { nombreCompleto } returns "Observador Uno"
        }
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns usuario
        coEvery { anyConstructed<ObservacionRepository>().guardarObservacion(any()) } throws Exception("Fallo al guardar")

        val viewModel = RegistroObservacionViewModel()
        var exito = false
        var error = ""
        viewModel.onRegistrar(onExito = { exito = true }, onError = { error = it })
        advanceUntilIdle()

        assertFalse(exito)
        assertEquals("Fallo al guardar", error)
        assertFalse(viewModel.uiState.value.cargando)
    }
}