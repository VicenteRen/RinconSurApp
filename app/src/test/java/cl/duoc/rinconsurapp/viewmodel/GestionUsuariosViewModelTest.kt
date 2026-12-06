package cl.duoc.rinconsurapp.viewmodel

import cl.duoc.rinconsurapp.data.UsuarioRepository
import cl.duoc.rinconsurapp.model.Rol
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GestionUsuariosViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun preparar() {
        Dispatchers.setMain(testDispatcher)
        mockkConstructor(UsuarioRepository::class)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    private fun crearUsuario(
        id: Long,
        rolId: Long,
        rolNombre: String,
        correo: String = "test@duocuc.cl",
        telefono: String = "912345678"
    ): Usuario = mockk(relaxed = true) {
        every { this@mockk.id } returns id
        every { this@mockk.rolId } returns rolId
        every { this@mockk.rolNombre } returns rolNombre
        every { this@mockk.correo } returns correo
        every { this@mockk.telefono } returns telefono
    }

    @Test
    fun cargarUsuarios_exitoso_actualizaListaUsuarios() = runTest {
        val u1 = crearUsuario(1L, Rol.ID_OBSERVADOR, "Observador")
        val u2 = crearUsuario(2L, Rol.ID_ADMIN, "Administrador")
        coEvery { anyConstructed<UsuarioRepository>().listarActivos() } returns listOf(u1, u2)

        val viewModel = GestionUsuariosViewModel()
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.listaUsuarios.size)
        assertNull(viewModel.uiState.value.errorGlobal)
    }

    @Test
    fun cargarUsuarios_conError_muestraErrorGlobalYLimpia() = runTest {
        coEvery { anyConstructed<UsuarioRepository>().listarActivos() } throws Exception("Sin conexion")

        val viewModel = GestionUsuariosViewModel()
        advanceUntilIdle()

        assertEquals("Sin conexion", viewModel.uiState.value.errorGlobal)

        viewModel.limpiarErrorGlobal()
        assertNull(viewModel.uiState.value.errorGlobal)
    }

    @Test
    fun confirmarEliminacion_conUnicoAdmin_deniegaOperacion() = runTest {
        val admin = crearUsuario(2L, Rol.ID_ADMIN, "Administrador")
        coEvery { anyConstructed<UsuarioRepository>().listarActivos() } returns listOf(admin)

        val viewModel = GestionUsuariosViewModel()
        advanceUntilIdle()

        viewModel.confirmarEliminacion(admin)

        assertFalse(viewModel.uiState.value.mostrarDialogoEliminar)
        assertNotNull(viewModel.uiState.value.errorGlobal)
    }

    @Test
    fun eliminarUsuario_observador_eliminaYRecargaLista() = runTest {
        val obs = crearUsuario(1L, Rol.ID_OBSERVADOR, "Observador")
        val admin = crearUsuario(2L, Rol.ID_ADMIN, "Administrador")
        coEvery { anyConstructed<UsuarioRepository>().listarActivos() } returnsMany listOf(listOf(obs, admin), listOf(admin))
        coEvery { anyConstructed<UsuarioRepository>().eliminarUsuario(1L) } returns Unit

        val viewModel = GestionUsuariosViewModel()
        advanceUntilIdle()

        viewModel.confirmarEliminacion(obs)
        assertTrue(viewModel.uiState.value.mostrarDialogoEliminar)

        viewModel.eliminarUsuario()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.mostrarDialogoEliminar)
        assertEquals(1, viewModel.uiState.value.listaUsuarios.size)
        coVerify(exactly = 1) { anyConstructed<UsuarioRepository>().eliminarUsuario(1L) }
    }

    @Test
    fun guardarEdicion_conValidacionesFallidas_muestraErrores() = runTest {
        val admin = crearUsuario(2L, Rol.ID_ADMIN, "Administrador")
        coEvery { anyConstructed<UsuarioRepository>().listarActivos() } returns listOf(admin)

        val viewModel = GestionUsuariosViewModel()
        advanceUntilIdle()

        viewModel.abrirDialogoEditar(admin)
        viewModel.onEditCorreoCambiado("invalido")
        viewModel.guardarEdicion()
        assertEquals("Correo inválido", viewModel.uiState.value.editError)

        viewModel.onEditCorreoCambiado("nuevo@duocuc.cl")
        viewModel.onEditTelefonoCambiado("1234")
        viewModel.guardarEdicion()
        assertEquals("El teléfono debe tener 9 dígitos", viewModel.uiState.value.editError)

        viewModel.onEditTelefonoCambiado("987654321")
        viewModel.onEditRolSeleccionado("Observador")
        viewModel.guardarEdicion()
        assertEquals("No está permitido cambiar el rol de un Administrador.", viewModel.uiState.value.editError)
    }

    @Test
    fun guardarEdicion_exitoso_actualizaYCierraDialogo() = runTest {
        val obs = crearUsuario(1L, Rol.ID_OBSERVADOR, "Observador")
        coEvery { anyConstructed<UsuarioRepository>().listarActivos() } returns listOf(obs)
        coEvery {
            anyConstructed<UsuarioRepository>().actualizarDesdeAdmin(1L, "nuevo@duocuc.cl", "987654321", Rol.ID_ADMIN)
        } returns mockk(relaxed = true)

        val viewModel = GestionUsuariosViewModel()
        advanceUntilIdle()

        viewModel.abrirDialogoEditar(obs)
        viewModel.onEditCorreoCambiado("NUEVO@DUOCUC.CL")
        viewModel.onEditTelefonoCambiado("987654321")
        viewModel.onEditRolSeleccionado("Administrador")
        viewModel.guardarEdicion()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.mostrarDialogoEditar)
        coVerify(exactly = 1) {
            anyConstructed<UsuarioRepository>().actualizarDesdeAdmin(1L, "nuevo@duocuc.cl", "987654321", Rol.ID_ADMIN)
        }
    }
}