package cl.duoc.rinconsurapp.data

import cl.duoc.rinconsurapp.data.remote.AccesoApi
import cl.duoc.rinconsurapp.data.remote.AccesoResponse
import cl.duoc.rinconsurapp.data.remote.ObservacionApi
import cl.duoc.rinconsurapp.data.remote.RegistroObservacionResponse
import cl.duoc.rinconsurapp.model.RegistroObservacion
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class ObservacionRepositoryTest {

    private lateinit var observacionApi: ObservacionApi
    private lateinit var accesoApi: AccesoApi
    private lateinit var repositorio: ObservacionRepository

    @Before
    fun preparar() {
        observacionApi = mockk()
        accesoApi = mockk()
        repositorio = ObservacionRepository(observacionApi, accesoApi)
    }

    @Test
    fun guardarObservacion_conDatosValidos_enviaRequestYRetornaModelo() = runBlocking {
        val registro = mockk<RegistroObservacion>(relaxed = true)
        val respuesta = mockk<RegistroObservacionResponse>(relaxed = true)
        coEvery { observacionApi.guardar(any()) } returns respuesta

        repositorio.guardarObservacion(registro)

        coVerify(exactly = 1) { observacionApi.guardar(any()) }
    }

    @Test
    fun listarTodas_conRegistros_retornaListaMapeada() = runBlocking {
        val respuesta = mockk<RegistroObservacionResponse>(relaxed = true)
        coEvery { observacionApi.listarTodos() } returns listOf(respuesta, respuesta)

        val lista = repositorio.listarTodas()

        assertEquals(2, lista.size)
    }

    @Test
    fun listarPorUsuario_conIdValido_consultaPorId() = runBlocking {
        val respuesta = mockk<RegistroObservacionResponse>(relaxed = true)
        coEvery { observacionApi.listarPorUsuario(5L) } returns listOf(respuesta)

        val lista = repositorio.listarPorUsuario(5L)

        assertEquals(1, lista.size)
        coVerify { observacionApi.listarPorUsuario(5L) }
    }

    @Test
    fun filtrarObservaciones_conDuplicadosYEspacios_limpiaParametros() = runBlocking {
        val respuesta = mockk<RegistroObservacionResponse>(relaxed = true)
        coEvery {
            observacionApi.filtrar(
                usuarioIds = listOf(1L, 2L),
                fechaDesde = "05/12/2026",
                fechaHasta = null,
                accesos = listOf("Acceso Norte")
            )
        } returns listOf(respuesta)

        val lista = repositorio.filtrarObservaciones(
            usuarioIds = listOf(1L, 1L, 2L),
            fechaDesde = " 05/12/2026 ",
            fechaHasta = "   ",
            accesos = listOf(" Acceso Norte ", "", "Acceso Norte")
        )

        assertEquals(1, lista.size)
    }

    @Test
    fun filtrarObservaciones_sinParametros_enviaNulos() = runBlocking {
        coEvery { observacionApi.filtrar(null, null, null, null) } returns emptyList()

        val lista = repositorio.filtrarObservaciones()

        assertTrue(lista.isEmpty())
    }

    @Test
    fun anularObservacion_conDatosValidos_llamaALaApi() = runBlocking {
        coEvery { observacionApi.anular(10L, any()) } returns Unit

        repositorio.anularObservacion(
            id = 10L,
            rut = " 228405566 ",
            contrasena = "Admin123*",
            motivo = "Registro duplicado por error"
        )

        coVerify(exactly = 1) { observacionApi.anular(10L, any()) }
    }

    @Test
    fun anularObservacion_conMotivoCorto_lanzaExcepcion() = runBlocking {
        try {
            repositorio.anularObservacion(1L, "228405566", "Admin123*", "Corto")
            fail("Debió lanzar IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertEquals("El motivo debe tener entre 10 y 255 caracteres.", e.message)
        }
    }

    @Test
    fun anularObservacion_conMotivoSinLetras_lanzaExcepcion() = runBlocking {
        try {
            repositorio.anularObservacion(1L, "228405566", "Admin123*", "123456789012")
            fail("Debió lanzar IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertEquals("El motivo debe contener letras.", e.message)
        }
    }

    @Test
    fun anularObservacion_conCaracteresDeControl_lanzaExcepcion() = runBlocking {
        try {
            repositorio.anularObservacion(1L, "228405566", "Admin123*", "Motivo valido\u0000con control")
            fail("Debió lanzar IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertEquals("El motivo contiene caracteres no permitidos.", e.message)
        }
    }

    @Test
    fun anularObservacion_conContrasenaVacia_lanzaExcepcion() = runBlocking {
        try {
            repositorio.anularObservacion(1L, "228405566", "   ", "Motivo valido de anulacion")
            fail("Debió lanzar IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertEquals("Debes ingresar tu contraseña actual.", e.message)
        }
    }

    @Test
    fun operacionesAcceso_delegaCorrectamenteEnAccesoApi() = runBlocking {
        val accesoResp = mockk<AccesoResponse>(relaxed = true)
        coEvery { accesoApi.listarActivos() } returns listOf(accesoResp)
        coEvery { accesoApi.listarTodos() } returns listOf(accesoResp, accesoResp)
        coEvery { accesoApi.guardar(any()) } returns accesoResp
        coEvery { accesoApi.cambiarEstado(3L) } returns accesoResp

        assertEquals(1, repositorio.listarAccesosActivos().size)
        assertEquals(2, repositorio.listarTodosLosAccesos().size)
        repositorio.crearAcceso("A1", "Principal")
        repositorio.cambiarEstadoAcceso(3L)

        coVerify { accesoApi.guardar(any()) }
        coVerify { accesoApi.cambiarEstado(3L) }
    }

    @Test
    fun listarTodas_conErrorDeRed_lanzaExcepcionDeRed() = runBlocking {
        coEvery { observacionApi.listarTodos() } throws IOException("Sin conexion")

        try {
            repositorio.listarTodas()
            fail("Debió lanzar Exception")
        } catch (e: Exception) {
            assertTrue(e.message!!.startsWith("Error de red: IOException"))
        }
    }

    @Test
    fun listarTodas_conErroresHttp_traduceMensajesPorDefecto() = runBlocking {
        val casos = mapOf(
            400 to "Verifica los datos ingresados.",
            401 to "Debes iniciar sesión nuevamente.",
            403 to "Contraseña incorrecta o no tienes permisos para anular.",
            404 to "La observación no fue encontrada.",
            409 to "Esta observación ya fue anulada.",
            500 to "No se pudo completar la operación. Inténtalo nuevamente."
        )

        casos.forEach { (codigo, mensajeEsperado) ->
            val body = "".toResponseBody("application/json".toMediaTypeOrNull())
            val httpEx = HttpException(Response.error<Any>(codigo, body))
            coEvery { observacionApi.listarTodos() } throws httpEx

            try {
                repositorio.listarTodas()
                fail("Debió lanzar Exception para HTTP $codigo")
            } catch (e: Exception) {
                assertEquals(mensajeEsperado, e.message)
            }
        }
    }
}