package cl.duoc.rinconsurapp.viewmodel

import cl.duoc.rinconsurapp.data.ObservacionRepository
import cl.duoc.rinconsurapp.model.Acceso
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
class GestionAccesosViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun preparar() {
        Dispatchers.setMain(testDispatcher)
        mockkConstructor(ObservacionRepository::class)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    private fun crearAccesoMock(id: Long, codigo: String, nombre: String, activo: Boolean = true): Acceso =
        mockk(relaxed = true) {
            every { this@mockk.id } returns id
            every { this@mockk.codigo } returns codigo
            every { this@mockk.nombre } returns nombre
            every { this@mockk.activo } returns activo
        }

    @Test
    fun validar_conDatosInvalidosYValidos_retornaResultadoEsperado() {
        val viewModel = GestionAccesosViewModel()

        assertFalse(viewModel.validar())
        assertEquals("El código es obligatorio (ej: A5)", viewModel.uiState.value.errorCodigo)
        assertEquals("El nombre del acceso es obligatorio", viewModel.uiState.value.errorNombre)

        viewModel.onCodigoCambia("12")
        viewModel.onNombreCambia("Acceso Norte")
        assertFalse(viewModel.validar())
        assertNotNull(viewModel.uiState.value.errorCodigo)
        assertNull(viewModel.uiState.value.errorNombre)

        viewModel.onCodigoCambia(" a5 extra ")
        assertEquals("A5", viewModel.uiState.value.codigo)
        assertTrue(viewModel.validar())
        assertNull(viewModel.uiState.value.errorCodigo)
    }

    @Test
    fun cargarAccesos_exitosoYConError_actualizaListaOLlamaOnError() = runTest {
        val a1 = crearAccesoMock(1L, "A1", "Norte")
        coEvery { anyConstructed<ObservacionRepository>().listarTodosLosAccesos() } returns listOf(a1)

        val viewModel = GestionAccesosViewModel()
        var error = ""
        viewModel.cargarAccesos { error = it }
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.listaAccesos.size)
        assertEquals("", error)
        assertFalse(viewModel.uiState.value.cargando)

        coEvery { anyConstructed<ObservacionRepository>().listarTodosLosAccesos() } throws Exception("Error red")
        viewModel.cargarAccesos { error = it }
        advanceUntilIdle()

        assertEquals("Error red", error)
    }

    @Test
    fun crearAcceso_valido_agregaOrdenadoLimpiaFormularioYLlamaOnExito() = runTest {
        val existente = crearAccesoMock(1L, "B2", "Sur")
        val nuevo = crearAccesoMock(2L, "A1", "Norte")
        coEvery { anyConstructed<ObservacionRepository>().listarTodosLosAccesos() } returns listOf(existente)
        coEvery { anyConstructed<ObservacionRepository>().crearAcceso("A1", "Norte") } returns nuevo

        val viewModel = GestionAccesosViewModel()
        viewModel.cargarAccesos {}
        advanceUntilIdle()

        viewModel.onCodigoCambia("a1")
        viewModel.onNombreCambia("  Norte  ")

        var creado: Acceso? = null
        var error = ""
        viewModel.crearAcceso(onExito = { creado = it }, onError = { error = it })
        advanceUntilIdle()

        assertEquals(nuevo, creado)
        assertEquals("", error)
        assertEquals("", viewModel.uiState.value.codigo)
        assertEquals("", viewModel.uiState.value.nombre)
        assertEquals(listOf("A1", "B2"), viewModel.uiState.value.listaAccesos.map { it.codigo })
    }

    @Test
    fun crearAcceso_conFormularioInvalido_noLlamaRepositorio() = runTest {
        val viewModel = GestionAccesosViewModel()

        var exito = false
        viewModel.crearAcceso(onExito = { exito = true }, onError = {})
        advanceUntilIdle()

        assertFalse(exito)
        assertNotNull(viewModel.uiState.value.errorCodigo)
    }

    @Test
    fun cambiarEstado_exitoso_actualizaElementoEnLista() = runTest {
        val a1 = crearAccesoMock(1L, "A1", "Norte", activo = true)
        val a2 = crearAccesoMock(2L, "B1", "Sur", activo = true)
        val a1Inactivo = crearAccesoMock(1L, "A1", "Norte", activo = false)

        coEvery { anyConstructed<ObservacionRepository>().listarTodosLosAccesos() } returns listOf(a1, a2)
        coEvery { anyConstructed<ObservacionRepository>().cambiarEstadoAcceso(1L) } returns a1Inactivo

        val viewModel = GestionAccesosViewModel()
        viewModel.cargarAccesos {}
        advanceUntilIdle()

        var actualizado: Acceso? = null
        viewModel.cambiarEstado(a1, onExito = { actualizado = it }, onError = {})
        advanceUntilIdle()

        assertEquals(a1Inactivo, actualizado)
        assertFalse(viewModel.uiState.value.listaAccesos.first { it.id == 1L }.activo)
        assertTrue(viewModel.uiState.value.listaAccesos.first { it.id == 2L }.activo)
    }
}