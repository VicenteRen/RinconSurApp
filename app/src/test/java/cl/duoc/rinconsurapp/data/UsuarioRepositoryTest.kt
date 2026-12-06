package cl.duoc.rinconsurapp.data

import cl.duoc.rinconsurapp.data.remote.UsuarioApi
import cl.duoc.rinconsurapp.data.remote.UsuarioResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.unmockkAll
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class UsuarioRepositoryTest {

    private lateinit var usuarioApi: UsuarioApi
    private lateinit var repositorio: UsuarioRepository

    @Before
    fun preparar() {
        usuarioApi = mockk(relaxed = true)
        repositorio = UsuarioRepository(usuarioApi = usuarioApi)
    }

    @After
    fun limpiar() {
        unmockkAll()
    }

    @Test
    fun listarActivosYTodos_conRegistros_convierteListasCompletas() = runBlocking {
        val respuesta = mockk<UsuarioResponse>(relaxed = true)
        coEvery { usuarioApi.listarActivos() } returns listOf(respuesta)
        coEvery { usuarioApi.listarTodos() } returns listOf(respuesta, respuesta)

        assertEquals(1, repositorio.listarActivos().size)
        assertEquals(2, repositorio.listarTodos().size)
    }

    @Test
    fun buscarPorIdYLogin_conDatosValidos_delegaYLimpiaRut() = runBlocking {
        val respuesta = mockk<UsuarioResponse>(relaxed = true)
        coEvery { usuarioApi.buscarPorId(1L) } returns respuesta
        coEvery { usuarioApi.login(any()) } returns respuesta

        repositorio.buscarPorId(1L)
        repositorio.login("  214297353  ", "Observador123*")

        coVerify(exactly = 1) { usuarioApi.buscarPorId(1L) }
        coVerify(exactly = 1) {
            usuarioApi.login(mapOf("rut" to "214297353", "contrasena" to "Observador123*"))
        }
    }

    @Test
    fun crearUsuario_conEspacios_limpiaCamposYEnviaRequest() = runBlocking {
        val respuesta = mockk<UsuarioResponse>(relaxed = true)
        coEvery { usuarioApi.guardar(any()) } returns respuesta

        repositorio.crearUsuario(
            rut = " 214297353 ",
            nombreCompleto = " Vicente Ponce ",
            correo = " vicente@duocuc.cl ",
            telefono = " 912345678 ",
            rolId = 1L
        )

        coVerify(exactly = 1) { usuarioApi.guardar(any()) }
    }

    @Test
    fun actualizarPerfilYContrasena_conDatosValidos_enviaMapasCorrectos() = runBlocking {
        val respuesta = mockk<UsuarioResponse>(relaxed = true)
        coEvery { usuarioApi.actualizarPerfil(any(), any()) } returns respuesta
        coEvery { usuarioApi.cambiarContrasenaDesdePerfil(any(), any()) } returns respuesta

        repositorio.actualizarPerfil(1L, " Vicente ", " correo@duocuc.cl ", " 912345678 ")
        repositorio.cambiarContrasenaDesdePerfil(1L, "Actual123*", "Nueva123*")

        coVerify(exactly = 1) {
            usuarioApi.actualizarPerfil(
                1L,
                mapOf(
                    "nombreCompleto" to "Vicente",
                    "correo" to "correo@duocuc.cl",
                    "telefono" to "912345678"
                )
            )
        }
        coVerify(exactly = 1) {
            usuarioApi.cambiarContrasenaDesdePerfil(
                1L,
                mapOf("contrasenaActual" to "Actual123*", "nuevaContrasena" to "Nueva123*")
            )
        }
    }

    @Test
    fun actualizarDesdeAdminYPrimerIngreso_conDatosValidos_delegaEnApi() = runBlocking {
        val respuesta = mockk<UsuarioResponse>(relaxed = true)
        coEvery { usuarioApi.actualizarDesdeAdmin(any(), any()) } returns respuesta
        coEvery { usuarioApi.configurarPrimerIngreso(any(), any()) } returns respuesta

        repositorio.actualizarDesdeAdmin(2L, " admin@duocuc.cl ", " 987654321 ", 2L)
        repositorio.configurarPrimerIngreso(2L, "¿Mascota?", " Firulais ", "Clave123*")

        coVerify(exactly = 1) {
            usuarioApi.actualizarDesdeAdmin(
                2L,
                mapOf("correo" to "admin@duocuc.cl", "telefono" to "987654321", "rolId" to "2")
            )
        }
        coVerify(exactly = 1) {
            usuarioApi.configurarPrimerIngreso(
                2L,
                mapOf(
                    "preguntaSeguridad" to "¿Mascota?",
                    "respuestaSeguridad" to "Firulais",
                    "nuevaContrasena" to "Clave123*"
                )
            )
        }
    }

    @Test
    fun actualizarAvatar_conBytesValidos_enviaMultipart() = runBlocking {
        val respuesta = mockk<UsuarioResponse>(relaxed = true)
        coEvery { usuarioApi.actualizarAvatar(any(), any()) } returns respuesta

        repositorio.actualizarAvatar(1L, byteArrayOf(1, 2, 3))

        coVerify(exactly = 1) { usuarioApi.actualizarAvatar(1L, any()) }
    }

    @Test
    fun identidadRecuperacionYEliminacion_conDatosValidos_delegaEnApi() = runBlocking {
        repositorio.verificarIdentidad(" 214297353 ", "¿Mascota?", " Toby ")
        repositorio.recuperarContrasena(" 214297353 ", "¿Mascota?", " Toby ", "Nueva123*")
        repositorio.eliminarUsuario(5L)

        coVerify(exactly = 1) {
            usuarioApi.verificarIdentidad(
                mapOf(
                    "rut" to "214297353",
                    "preguntaSeguridad" to "¿Mascota?",
                    "respuestaSeguridad" to "Toby"
                )
            )
        }
        coVerify(exactly = 1) {
            usuarioApi.recuperarContrasena(
                mapOf(
                    "rut" to "214297353",
                    "preguntaSeguridad" to "¿Mascota?",
                    "respuestaSeguridad" to "Toby",
                    "nuevaContrasena" to "Nueva123*"
                )
            )
        }
        coVerify(exactly = 1) { usuarioApi.eliminar(5L) }
    }

    @Test
    fun listarActivos_conErrorDeRed_lanzaExcepcionDeRed() = runBlocking {
        coEvery { usuarioApi.listarActivos() } throws IOException("Sin conexion")

        try {
            repositorio.listarActivos()
            fail("Debió lanzar Exception")
        } catch (e: Exception) {
            assertTrue(e.message!!.startsWith("Error de red: IOException"))
        }
    }

    @Test
    fun listarActivos_conMensajePersonalizadoEnJson_retornaMensajeDelServidor() = runBlocking {
        mockkConstructor(JSONObject::class)
        every { anyConstructed<JSONObject>().optString("message") } returns "Correo ya registrado"
        val body = "{\"message\":\"Correo ya registrado\"}".toResponseBody("application/json".toMediaTypeOrNull())
        coEvery { usuarioApi.listarActivos() } throws HttpException(Response.error<Any>(409, body))

        try {
            repositorio.listarActivos()
            fail("Debió lanzar Exception")
        } catch (e: Exception) {
            assertEquals("Correo ya registrado", e.message)
        }
    }

    @Test
    fun listarActivos_conErroresHttpSinMensaje_traduceCodigosPorDefecto() = runBlocking {
        mockkConstructor(JSONObject::class)
        every { anyConstructed<JSONObject>().optString("message") } returns ""

        val casos = mapOf(
            401 to "RUT o contraseña incorrecta. Vuelva a intentarlo.",
            409 to "El registro ya existe en el sistema.",
            404 to "Usuario no encontrado.",
            502 to "No fue posible enviar el correo con la contraseña temporal.",
            500 to "Error del servidor (500)"
        )

        casos.forEach { (codigo, mensajeEsperado) ->
            val body = "".toResponseBody("application/json".toMediaTypeOrNull())
            coEvery { usuarioApi.listarActivos() } throws HttpException(Response.error<Any>(codigo, body))

            try {
                repositorio.listarActivos()
                fail("Debió lanzar Exception para HTTP $codigo")
            } catch (e: Exception) {
                assertEquals(mensajeEsperado, e.message)
            }
        }
    }

    @Test
    fun listarActivos_conJsonInvalidoEnErrorHttp_usaMensajePorCodigo() = runBlocking {
        mockkConstructor(JSONObject::class)
        every { anyConstructed<JSONObject>().optString("message") } throws RuntimeException("JSON invalido")
        val body = "invalido".toResponseBody("text/plain".toMediaTypeOrNull())
        coEvery { usuarioApi.listarActivos() } throws HttpException(Response.error<Any>(404, body))

        try {
            repositorio.listarActivos()
            fail("Debió lanzar Exception")
        } catch (e: Exception) {
            assertEquals("Usuario no encontrado.", e.message)
        }
    }
}