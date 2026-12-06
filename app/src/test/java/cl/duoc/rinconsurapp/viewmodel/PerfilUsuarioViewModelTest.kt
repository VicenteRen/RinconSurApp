package cl.duoc.rinconsurapp.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import cl.duoc.rinconsurapp.data.ConvertidorImagen
import cl.duoc.rinconsurapp.data.SesionPreferencias
import cl.duoc.rinconsurapp.data.UsuarioRepository
import cl.duoc.rinconsurapp.model.Usuario
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkObject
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
class PerfilUsuarioViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var application: Application

    @Before
    fun preparar() {
        Dispatchers.setMain(testDispatcher)
        application = mockk(relaxed = true)
        mockkConstructor(UsuarioRepository::class)
        mockkConstructor(SesionPreferencias::class)
        mockkObject(ConvertidorImagen)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    private fun crearUsuario(
        nombre: String = "Vicente Ponce",
        correo: String = "vicente@duocuc.cl",
        telefono: String = "912345678",
        avatar: String? = "http://localhost/avatar.jpg"
    ): Usuario = mockk(relaxed = true) {
        every { id } returns 1L
        every { nombreCompleto } returns nombre
        every { rut } returns "214297353"
        every { rolNombre } returns "Observador"
        every { this@mockk.correo } returns correo
        every { this@mockk.telefono } returns telefono
        every { avatarUrl } returns avatar
    }

    @Test
    fun cargarUsuarioDeSesion_exitoso_rellenaUiState() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns 1L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns crearUsuario()

        val viewModel = PerfilUsuarioViewModel(application)
        advanceUntilIdle()

        val estado = viewModel.uiState.value
        assertEquals("Vicente Ponce", estado.nombreCompleto)
        assertEquals("vicente@duocuc.cl", estado.correoContacto)
        assertEquals("912345678", estado.telefonoContacto)
        assertTrue(estado.esValido)
    }

    @Test
    fun validacionesDeCampos_conDatosInvalidosYValidos_actualizanErrores() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns 1L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns crearUsuario()

        val viewModel = PerfilUsuarioViewModel(application)
        advanceUntilIdle()

        viewModel.alCambiarNombre(" ")
        assertEquals("El nombre es obligatorio.", viewModel.uiState.value.errorNombre)
        assertFalse(viewModel.uiState.value.esValido)

        viewModel.alCambiarNombre("A")
        assertEquals("Ingresa un nombre válido de 2 a 100 letras y espacios.", viewModel.uiState.value.errorNombre)

        viewModel.alCambiarNombre("Juan Perez")
        assertNull(viewModel.uiState.value.errorNombre)

        viewModel.alCambiarTelefono("12345")
        assertEquals("El teléfono debe tener 9 dígitos (ej: 912345678)", viewModel.uiState.value.errorTelefono)

        viewModel.alCambiarTelefono("987654321")
        assertNull(viewModel.uiState.value.errorTelefono)

        viewModel.alCambiarCorreo("")
        assertEquals("El correo es obligatorio", viewModel.uiState.value.errorCorreo)

        viewModel.alCambiarCorreo("mal_formato")
        assertEquals("Formato de correo inválido", viewModel.uiState.value.errorCorreo)

        viewModel.alCambiarCorreo("nuevo@duocuc.cl")
        assertNull(viewModel.uiState.value.errorCorreo)
        assertTrue(viewModel.uiState.value.esValido)
    }

    @Test
    fun guardarCambios_exitoso_detectaCambioYActualizaMensaje() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns 1L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns crearUsuario()
        coEvery {
            anyConstructed<UsuarioRepository>().actualizarPerfil(1L, "Juan Perez", "vicente@duocuc.cl", "912345678")
        } returns crearUsuario(nombre = "Juan Perez")

        val viewModel = PerfilUsuarioViewModel(application)
        advanceUntilIdle()

        viewModel.alCambiarNombre("juan perez")
        var nombreCallback = ""
        viewModel.guardarCambios { nombreCallback = it }
        advanceUntilIdle()

        assertEquals("Juan Perez", nombreCallback)
        assertTrue(viewModel.uiState.value.informacionModificadaExitosamente)
        assertEquals("Nombre actualizado a Juan Perez.", viewModel.uiState.value.mensajeActualizacion)

        viewModel.limpiarMensajeActualizacion()
        assertNull(viewModel.uiState.value.mensajeActualizacion)
    }

    @Test
    fun guardarCambios_conErroresDeServidor_asignaErrorAlCampoCorrespondiente() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns 1L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns crearUsuario()
        coEvery {
            anyConstructed<UsuarioRepository>().actualizarPerfil(any(), any(), any(), any())
        } throws Exception("El teléfono ya existe")

        val viewModel = PerfilUsuarioViewModel(application)
        advanceUntilIdle()

        viewModel.guardarCambios()
        advanceUntilIdle()

        assertEquals("El teléfono ya existe", viewModel.uiState.value.errorTelefono)
        assertFalse(viewModel.uiState.value.informacionModificadaExitosamente)
    }

    @Test
    fun cambiarAvatar_desdeCamaraYGaleria_actualizaAvatarUrl() = runTest {
        val bitmap = mockk<Bitmap>(relaxed = true)
        val uri = mockk<Uri>(relaxed = true)
        val bytes = byteArrayOf(1, 2, 3)

        every { anyConstructed<SesionPreferencias>().leer() } returns 1L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns crearUsuario()
        every { ConvertidorImagen.aBytes(bitmap) } returns bytes
        every { ConvertidorImagen.desdeUri(any(), uri) } returns bitmap
        coEvery { anyConstructed<UsuarioRepository>().actualizarAvatar(1L, bytes) } returns crearUsuario(avatar = "http://nuevo.jpg")

        val viewModel = PerfilUsuarioViewModel(application)
        advanceUntilIdle()

        viewModel.cambiarAvatarDesdeCamara(bitmap)
        advanceUntilIdle()
        assertEquals("http://nuevo.jpg", viewModel.uiState.value.avatarUrl)

        viewModel.cambiarAvatarDesdeGaleria(uri)
        advanceUntilIdle()
        coVerify(exactly = 2) { anyConstructed<UsuarioRepository>().actualizarAvatar(1L, bytes) }
    }

    @Test
    fun cambiarContrasena_conValidacionesYExito_retornaResultadoEsperado() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns 1L
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns crearUsuario()
        coEvery {
            anyConstructed<UsuarioRepository>().cambiarContrasenaDesdePerfil(1L, "Actual123*", "Nueva123*")
        } returns crearUsuario()

        val viewModel = PerfilUsuarioViewModel(application)
        advanceUntilIdle()

        var ok = true
        var msg = ""
        viewModel.cambiarContrasena("", "Nueva123*") { r, m -> ok = r; msg = m }
        assertFalse(ok)
        assertEquals("Ingresa tu contraseña actual.", msg)

        viewModel.cambiarContrasena("Actual123*", "debil") { r, m -> ok = r; msg = m }
        assertFalse(ok)

        viewModel.cambiarContrasena("Actual123*", "Nueva123*") { r, m -> ok = r; msg = m }
        advanceUntilIdle()
        assertTrue(ok)
        assertEquals("Contraseña actualizada correctamente.", msg)
    }

    @Test
    fun cerrarSesion_borraPreferenciasYMarcaExito() = runTest {
        every { anyConstructed<SesionPreferencias>().leer() } returns 1L
        every { anyConstructed<SesionPreferencias>().borrar() } returns Unit
        coEvery { anyConstructed<UsuarioRepository>().buscarPorId(1L) } returns crearUsuario()

        val viewModel = PerfilUsuarioViewModel(application)
        advanceUntilIdle()

        viewModel.cerrarSesion()

        verify(exactly = 1) { anyConstructed<SesionPreferencias>().borrar() }
        assertTrue(viewModel.uiState.value.cerrarSesionExitoso)
    }
}