package cl.duoc.rinconsurapp.viewmodel

import android.app.Application
import cl.duoc.rinconsurapp.data.SesionPreferencias
import cl.duoc.rinconsurapp.data.UsuarioRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrimerIngresoViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var application: Application

    @Before
    fun preparar() {
        Dispatchers.setMain(testDispatcher)
        application = mockk(relaxed = true)
        mockkConstructor(UsuarioRepository::class)
        mockkConstructor(SesionPreferencias::class)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun inicializarPreguntas_cuandoEstaVacia_cargaListaYSeleccionaPrimera() {
        val viewModel = PrimerIngresoViewModel(application)
        val preguntas = listOf("¿Ciudad natal?", "¿Nombre de mascota?")

        viewModel.inicializarPreguntas(preguntas)
        viewModel.inicializarPreguntas(listOf("Otra pregunta"))

        assertEquals(preguntas, viewModel.uiState.value.listaPreguntas)
        assertEquals("¿Ciudad natal?", viewModel.uiState.value.preguntaSeleccionada)
    }

    @Test
    fun paso1_conRespuestaCortaYValida_actualizaErrorYValidez() {
        val viewModel = PrimerIngresoViewModel(application)

        viewModel.onPreguntaSeleccionada("¿Ciudad natal?")
        viewModel.onRespuestaCambiada("A")

        assertEquals("La respuesta es demasiado corta", viewModel.uiState.value.respuestaError)
        assertFalse(viewModel.uiState.value.paso1Valido)

        viewModel.onRespuestaCambiada("Santiago")

        assertNull(viewModel.uiState.value.respuestaError)
        assertTrue(viewModel.uiState.value.paso1Valido)
    }

    @Test
    fun paso2_conContrasenaSeguraYConfirmacion_validaCorrectamente() {
        val viewModel = PrimerIngresoViewModel(application)

        viewModel.onContrasenaCambiada("A".repeat(65))
        assertEquals("", viewModel.uiState.value.contrasena)

        viewModel.onContrasenaCambiada("Clave123*")
        viewModel.onConfirmarContrasenaCambiada("Otra123*")

        assertEquals("Las contraseñas no coinciden", viewModel.uiState.value.contrasenaError)
        assertFalse(viewModel.uiState.value.paso2Valido)

        viewModel.onConfirmarContrasenaCambiada("Clave123*")

        assertTrue(viewModel.uiState.value.tieneLongitudValida)
        assertTrue(viewModel.uiState.value.tieneNumero)
        assertTrue(viewModel.uiState.value.tieneMayuscula)
        assertTrue(viewModel.uiState.value.tieneEspecial)
        assertNull(viewModel.uiState.value.contrasenaError)
        assertTrue(viewModel.uiState.value.paso2Valido)
    }

    @Test
    fun alternarVisibilidadYLimpiarFormulario_actualizaEstado() {
        val viewModel = PrimerIngresoViewModel(application)

        viewModel.inicializarPreguntas(listOf("¿Ciudad natal?"))
        viewModel.onRespuestaCambiada("Valparaiso")
        viewModel.alternarVisibilidadContrasenas()

        assertTrue(viewModel.uiState.value.contrasenasVisibles)

        viewModel.limpiarFormulario()

        assertEquals("", viewModel.uiState.value.respuestaSeguridad)
        assertEquals("¿Ciudad natal?", viewModel.uiState.value.preguntaSeleccionada)
        assertFalse(viewModel.uiState.value.contrasenasVisibles)
    }

    @Test
    fun finalizarPrimerIngreso_conDatosValidos_guardaYLlamaOnCompletado() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns 5L
        coEvery {
            anyConstructed<UsuarioRepository>().configurarPrimerIngreso(
                id = 5L,
                preguntaSeguridad = "¿Ciudad natal?",
                respuestaSeguridad = "Santiago",
                nuevaContrasena = "Clave123*"
            )
        } returns mockk(relaxed = true)

        val viewModel = PrimerIngresoViewModel(application)
        viewModel.inicializarPreguntas(listOf("¿Ciudad natal?"))
        viewModel.onRespuestaCambiada("Santiago")
        viewModel.onContrasenaCambiada("Clave123*")
        viewModel.onConfirmarContrasenaCambiada("Clave123*")

        var completado = false
        viewModel.finalizarPrimerIngreso { completado = true }
        advanceUntilIdle()

        assertTrue(completado)
        assertEquals("", viewModel.uiState.value.contrasena)
        coVerify(exactly = 1) {
            anyConstructed<UsuarioRepository>().configurarPrimerIngreso(5L, "¿Ciudad natal?", "Santiago", "Clave123*")
        }
    }

    @Test
    fun finalizarPrimerIngreso_sinSesionOInvalido_noLlamaRepositorio() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns SesionPreferencias.SIN_SESION

        val viewModel = PrimerIngresoViewModel(application)
        var completado = false
        viewModel.finalizarPrimerIngreso { completado = true }
        advanceUntilIdle()

        assertFalse(completado)
        coVerify(exactly = 0) {
            anyConstructed<UsuarioRepository>().configurarPrimerIngreso(any(), any(), any(), any())
        }
    }

    @Test
    fun finalizarPrimerIngreso_conErrorDeRepositorio_muestraErrorGeneral() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns 5L
        coEvery {
            anyConstructed<UsuarioRepository>().configurarPrimerIngreso(any(), any(), any(), any())
        } throws Exception("Fallo al guardar")

        val viewModel = PrimerIngresoViewModel(application)
        viewModel.inicializarPreguntas(listOf("¿Ciudad natal?"))
        viewModel.onRespuestaCambiada("Santiago")
        viewModel.onContrasenaCambiada("Clave123*")
        viewModel.onConfirmarContrasenaCambiada("Clave123*")

        var completado = false
        viewModel.finalizarPrimerIngreso { completado = true }
        advanceUntilIdle()

        assertFalse(completado)
        assertFalse(viewModel.uiState.value.cargando)
        assertEquals("Fallo al guardar", viewModel.uiState.value.errorGeneral)
    }
}