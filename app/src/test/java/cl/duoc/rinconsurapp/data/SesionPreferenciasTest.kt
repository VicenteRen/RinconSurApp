package cl.duoc.rinconsurapp.data

import android.content.Context
import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class SesionPreferenciasTest {

    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor
    private lateinit var sesion: SesionPreferencias

    @Before
    fun preparar() {
        context = mockk()
        prefs = mockk(relaxed = true)
        editor = mockk(relaxed = true)
        every { context.getSharedPreferences("sesion_rinconsur", Context.MODE_PRIVATE) } returns prefs
        every { prefs.edit() } returns editor
        sesion = SesionPreferencias(context)
    }

    @Test
    fun guardar_conIdValido_almacenaIdYDesactivaSesionExtendida() {
        sesion.guardar(7L)

        verify(exactly = 1) { editor.putLong("id_usuario", 7L) }
        verify(exactly = 1) { editor.putBoolean("sesion_extendida", false) }
        verify(exactly = 1) { editor.apply() }
    }

    @Test
    fun leer_cuandoExisteIdGuardado_retornaIdCorrecto() {
        every { prefs.getLong("id_usuario", SesionPreferencias.SIN_SESION) } returns 4L

        val resultado = sesion.leer()

        assertEquals(4L, resultado)
    }

    @Test
    fun leer_sinSesionGuardada_retornaSinSesion() {
        every { prefs.getLong("id_usuario", SesionPreferencias.SIN_SESION) } returns SesionPreferencias.SIN_SESION

        val resultado = sesion.leer()

        assertEquals(SesionPreferencias.SIN_SESION, resultado)
    }

    @Test
    fun borrar_alCerrarSesion_eliminaClaveDeUsuario() {
        sesion.borrar()

        verify(exactly = 1) { editor.remove("id_usuario") }
        verify(exactly = 1) { editor.apply() }
    }
}