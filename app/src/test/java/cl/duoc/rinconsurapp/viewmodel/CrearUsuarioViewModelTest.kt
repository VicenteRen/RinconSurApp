package cl.duoc.rinconsurapp.viewmodel

import android.app.Application
import cl.duoc.rinconsurapp.data.UsuarioRepository
import cl.duoc.rinconsurapp.model.Rol
import io.mockk.coEvery
import io.mockk.coVerify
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
class CrearUsuarioViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var application: Application

    @Before
    fun preparar() {
        Dispatchers.setMain(testDispatcher)
        application = mockk(relaxed = true)
        mockkConstructor(UsuarioRepository::class)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun inicializarRoles_cuandoEstaVacia_cargaListaYSeleccionaPrimero() {
        val viewModel = CrearUsuarioViewModel(application)
        val roles = listOf("Observador", "Administrador")

        viewModel.inicializarRoles(roles)
        viewModel.inicializarRoles(listOf("Otro"))

        assertEquals(roles, viewModel.uiState.value.listaRoles)
        assertEquals("Observador", viewModel.uiState.value.rolSeleccionado)
    }

    @Test
    fun camposFormulario_conDatosValidos_formateaYHabilitaFormulario() {
        val viewModel = CrearUsuarioViewModel(application)

        viewModel.onNombreCambiado("  vicente   ponce 123")
        viewModel.onCorreoCambiado("VICENTE@DUOCUC.CL")
        viewModel.onTelefonoCambiado("912345678")
        viewModel.onRutCambiado("214297353")
        viewModel.onRolSeleccionado("Administrador")

        val estado = viewModel.uiState.value
        assertEquals("Vicente Ponce ", estado.nombre)
        assertEquals("vicente@duocuc.cl", estado.correo)
        assertEquals("912345678", estado.telefono)
        assertEquals("214297353", estado.rut)
        assertNull(estado.correoError)
        assertNull(estado.rutError)
        assertTrue(estado.formularioValido)
    }

    @Test
    fun camposFormulario_conDatosInvalidos_muestraErroresYRechazaExcesos() {
        val viewModel = CrearUsuarioViewModel(application)

        viewModel.onCorreoCambiado("correo_invalido")
        assertEquals("Correo inválido", viewModel.uiState.value.correoError)

        viewModel.onRutCambiado("214297359")
        assertEquals("RUT inválido", viewModel.uiState.value.rutError)

        viewModel.onRutCambiado("1234567890")
        assertEquals("214297359", viewModel.uiState.value.rut)

        viewModel.onTelefonoCambiado("1234567890")
        assertEquals("", viewModel.uiState.value.telefono)
        assertFalse(viewModel.uiState.value.formularioValido)
    }

    @Test
    fun intentarCrearUsuario_exitoso_marcaCreacionExitosaYLimpiaAlCerrarDialogo() = runTest {
        coEvery {
            anyConstructed<UsuarioRepository>().crearUsuario(
                rut = "214297353",
                contrasena = any(),
                nombreCompleto = "Vicente Ponce",
                correo = "vicente@duocuc.cl",
                telefono = "912345678",
                rolId = Rol.ID_ADMIN
            )
        } returns mockk(relaxed = true)

        val viewModel = CrearUsuarioViewModel(application)
        viewModel.onNombreCambiado("Vicente Ponce")
        viewModel.onCorreoCambiado("vicente@duocuc.cl")
        viewModel.onTelefonoCambiado("912345678")
        viewModel.onRutCambiado("214297353")
        viewModel.onRolSeleccionado("Administrador")

        viewModel.intentarCrearUsuario("Administrador")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.creacionExitosa)
        assertFalse(viewModel.uiState.value.cargando)
        coVerify(exactly = 1) {
            anyConstructed<UsuarioRepository>().crearUsuario(
                rut = "214297353",
                contrasena = any(),
                nombreCompleto = "Vicente Ponce",
                correo = "vicente@duocuc.cl",
                telefono = "912345678",
                rolId = Rol.ID_ADMIN
            )
        }

        viewModel.onDialogoExitoCerrado()
        assertFalse(viewModel.uiState.value.creacionExitosa)
        assertEquals("", viewModel.uiState.value.nombre)
        assertEquals("", viewModel.uiState.value.rut)
        assertFalse(viewModel.uiState.value.formularioValido)
    }

    @Test
    fun intentarCrearUsuario_conErrorDeRepositorio_muestraErrorGeneral() = runTest {
        coEvery {
            anyConstructed<UsuarioRepository>().crearUsuario(
                rut = any(),
                contrasena = any(),
                nombreCompleto = any(),
                correo = any(),
                telefono = any(),
                rolId = any()
            )
        } throws Exception("RUT duplicado")

        val viewModel = CrearUsuarioViewModel(application)
        viewModel.onNombreCambiado("Vicente Ponce")
        viewModel.onCorreoCambiado("vicente@duocuc.cl")
        viewModel.onTelefonoCambiado("912345678")
        viewModel.onRutCambiado("214297353")
        viewModel.onRolSeleccionado("Observador")

        viewModel.intentarCrearUsuario("Administrador")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.creacionExitosa)
        assertFalse(viewModel.uiState.value.cargando)
        assertEquals("RUT duplicado", viewModel.uiState.value.errorGeneral)
    }
}