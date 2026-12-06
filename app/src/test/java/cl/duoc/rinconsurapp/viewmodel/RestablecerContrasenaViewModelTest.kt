package cl.duoc.rinconsurapp.viewmodel

import android.app.Application
import cl.duoc.rinconsurapp.data.remote.RetrofitClient
import cl.duoc.rinconsurapp.data.remote.UsuarioApi
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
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
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class RestablecerContrasenaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var application: Application
    private lateinit var usuarioApi: UsuarioApi

    @Before
    fun preparar() {
        Dispatchers.setMain(testDispatcher)
        application = mockk(relaxed = true)
        usuarioApi = mockk(relaxed = true)
        mockkObject(RetrofitClient)
        every { RetrofitClient.usuarioApi } returns usuarioApi
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun onRutCambiado_conRutsValidosEInvalidos_validaModulo11() {
        val viewModel = RestablecerContrasenaViewModel(application)

        viewModel.onRutCambiado("1234567890")
        assertEquals("", viewModel.uiState.value.rut)

        viewModel.onRutCambiado("214297359")
        assertEquals("RUT inválido", viewModel.uiState.value.rutError)

        viewModel.onRutCambiado("214297353")
        assertNull(viewModel.uiState.value.rutError)

        viewModel.onRutCambiado("110000030")
        assertNull(viewModel.uiState.value.rutError)

        viewModel.onRutCambiado("11111112K")
        assertNull(viewModel.uiState.value.rutError)
    }

    @Test
    fun verificarIdentidad_conDatosIncompletos_muestraError() {
        val viewModel = RestablecerContrasenaViewModel(application)

        viewModel.verificarIdentidad()

        assertEquals("Completa los datos correctamente.", viewModel.uiState.value.errorGeneral)
        assertFalse(viewModel.uiState.value.identidadVerificada)
    }

    @Test
    fun verificarIdentidad_exitosaYConError_actualizaEstado() = runTest {
        val viewModel = RestablecerContrasenaViewModel(application)
        viewModel.onRutCambiado("214297353")
        viewModel.onPreguntaSeleccionada("¿Ciudad natal?")
        viewModel.onRespuestaCambiada("Santiago")

        viewModel.verificarIdentidad()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.identidadVerificada)
        assertFalse(viewModel.uiState.value.verificando)
        assertNull(viewModel.uiState.value.errorGeneral)

        coEvery { usuarioApi.verificarIdentidad(any()) } throws IOException("Fallo")
        viewModel.verificarIdentidad()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.identidadVerificada)
        assertEquals(
            "RUT, pregunta o respuesta incorrectos. Verifica tus datos.",
            viewModel.uiState.value.errorGeneral
        )
    }

    @Test
    fun validacionContrasenaYControlesPaso2_actualizanEstado() {
        val viewModel = RestablecerContrasenaViewModel(application)

        viewModel.onNuevaContrasenaCambiada("A".repeat(65))
        assertEquals("", viewModel.uiState.value.nuevaContrasena)

        viewModel.onNuevaContrasenaCambiada("Clave123*")
        viewModel.onConfirmarContrasenaCambiada("Otra123*")
        assertEquals("Las contraseñas no coinciden", viewModel.uiState.value.contrasenaError)
        assertFalse(viewModel.uiState.value.formularioValido)

        viewModel.onConfirmarContrasenaCambiada("Clave123*")
        assertTrue(viewModel.uiState.value.tieneLongitudValida)
        assertTrue(viewModel.uiState.value.tieneNumero)
        assertTrue(viewModel.uiState.value.tieneMayuscula)
        assertTrue(viewModel.uiState.value.tieneEspecial)
        assertNull(viewModel.uiState.value.contrasenaError)
        assertTrue(viewModel.uiState.value.formularioValido)

        viewModel.alternarVisibilidadContrasenas()
        assertTrue(viewModel.uiState.value.contrasenasVisibles)

        viewModel.volverAlPrimerPaso()
        assertFalse(viewModel.uiState.value.identidadVerificada)
        assertEquals("", viewModel.uiState.value.nuevaContrasena)
        assertFalse(viewModel.uiState.value.formularioValido)
    }

    @Test
    fun intentarRestablecerContrasena_exitosoYAlCerrarDialogo_reseteaEstado() = runTest {
        val viewModel = RestablecerContrasenaViewModel(application)

        viewModel.intentarRestablecerContrasena()
        advanceUntilIdle()
        coVerify(exactly = 0) { usuarioApi.recuperarContrasena(any()) }

        viewModel.onRutCambiado("214297353")
        viewModel.onPreguntaSeleccionada("¿Ciudad natal?")
        viewModel.onRespuestaCambiada("Santiago")
        viewModel.verificarIdentidad()
        advanceUntilIdle()

        viewModel.onNuevaContrasenaCambiada("Clave123*")
        viewModel.onConfirmarContrasenaCambiada("Clave123*")
        viewModel.intentarRestablecerContrasena()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.restablecimientoExitoso)
        assertFalse(viewModel.uiState.value.verificando)

        viewModel.onDialogoExitoCerrado()
        assertFalse(viewModel.uiState.value.restablecimientoExitoso)
        assertEquals("", viewModel.uiState.value.rut)
    }

    @Test
    fun intentarRestablecerContrasena_conError_muestraMensajeError() = runTest {
        coEvery { usuarioApi.recuperarContrasena(any()) } throws IOException("Error servidor")

        val viewModel = RestablecerContrasenaViewModel(application)
        viewModel.onRutCambiado("214297353")
        viewModel.onPreguntaSeleccionada("¿Ciudad natal?")
        viewModel.onRespuestaCambiada("Santiago")
        viewModel.verificarIdentidad()
        advanceUntilIdle()

        viewModel.onNuevaContrasenaCambiada("Clave123*")
        viewModel.onConfirmarContrasenaCambiada("Clave123*")
        viewModel.intentarRestablecerContrasena()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.restablecimientoExitoso)
        assertEquals(
            "No se pudo restablecer la contraseña. Verifica tus datos e inténtalo nuevamente.",
            viewModel.uiState.value.errorGeneral
        )
    }
}