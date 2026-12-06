package cl.duoc.rinconsurapp.viewmodel

import android.app.Application
import cl.duoc.rinconsurapp.data.SesionPreferencias
import cl.duoc.rinconsurapp.data.UsuarioRepository
import cl.duoc.rinconsurapp.model.Usuario
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.unmockkAll
import io.mockk.verify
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
class InicioSesionViewModelTest {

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
    fun onRutCambiado_conRutInvalido_muestraErrorYDeshabilitaFormulario() {
        val viewModel = InicioSesionViewModel(application)

        viewModel.onRutCambiado("214297359")
        viewModel.onContrasenaCambiada("Observador123*")

        assertFalse(viewModel.uiState.value.esValido)
        assertEquals("RUT ingresado inválido (ej: 123456789)", viewModel.uiState.value.rutError)
        assertNull(viewModel.uiState.value.contrasenaError)
    }

    @Test
    fun validacionesCampos_conRutsValidosDv0YK_habilitaFormularioYRechazaExcesos() {
        val viewModel = InicioSesionViewModel(application)

        viewModel.onRutCambiado("1234567890")
        assertEquals("", viewModel.uiState.value.rut)
        viewModel.onRutCambiado("1234@56")
        assertEquals("", viewModel.uiState.value.rut)

        viewModel.onRutCambiado("110000030")
        assertNull(viewModel.uiState.value.rutError)

        viewModel.onRutCambiado("11111112K")
        assertNull(viewModel.uiState.value.rutError)

        viewModel.onContrasenaCambiada("A".repeat(65))
        assertEquals("", viewModel.uiState.value.contrasena)

        viewModel.onContrasenaCambiada("")
        assertEquals("Contraseña obligatoria", viewModel.uiState.value.contrasenaError)

        viewModel.onContrasenaCambiada("12345")
        assertEquals("Ingrese mínimo 6 caracteres", viewModel.uiState.value.contrasenaError)

        viewModel.onContrasenaCambiada("Observador123*")
        assertNull(viewModel.uiState.value.contrasenaError)
        assertTrue(viewModel.uiState.value.esValido)
    }

    @Test
    fun alternarVisibilidadContrasena_cambiaEstadoCorrectamente() {
        val viewModel = InicioSesionViewModel(application)

        assertFalse(viewModel.uiState.value.contrasenaVisible)
        viewModel.alternarVisibilidadContrasena()
        assertTrue(viewModel.uiState.value.contrasenaVisible)
    }

    @Test
    fun iniciarSesion_conCredencialesValidas_guardaSesionYAutentica() = runTest {
        val usuario = mockk<Usuario>(relaxed = true) {
            every { id } returns 3L
        }
        coEvery { anyConstructed<UsuarioRepository>().login("214297353", "Observador123*") } returns usuario
        every { anyConstructed<SesionPreferencias>().guardar(3L) } returns Unit

        val viewModel = InicioSesionViewModel(application)
        viewModel.onRutCambiado("214297353")
        viewModel.onContrasenaCambiada("Observador123*")

        viewModel.iniciarSesion()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.autenticado)
        assertNull(viewModel.uiState.value.errorGeneral)
        verify(exactly = 1) { anyConstructed<SesionPreferencias>().guardar(3L) }
    }

    @Test
    fun iniciarSesion_conErrorDeRepositorio_muestraErrorGeneral() = runTest {
        coEvery { anyConstructed<UsuarioRepository>().login(any(), any()) } throws Exception("Credenciales incorrectas")

        val viewModel = InicioSesionViewModel(application)
        viewModel.onRutCambiado("214297353")
        viewModel.onContrasenaCambiada("ClaveMala123")

        viewModel.iniciarSesion()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.autenticado)
        assertEquals("Credenciales incorrectas", viewModel.uiState.value.errorGeneral)
    }
}