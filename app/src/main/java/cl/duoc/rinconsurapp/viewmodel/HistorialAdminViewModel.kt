package cl.duoc.rinconsurapp.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.rinconsurapp.R
import cl.duoc.rinconsurapp.data.ObservacionRepository
import cl.duoc.rinconsurapp.data.SesionPreferencias
import cl.duoc.rinconsurapp.data.UsuarioRepository
import cl.duoc.rinconsurapp.model.Acceso
import cl.duoc.rinconsurapp.model.RegistroObservacion
import cl.duoc.rinconsurapp.model.Rol
import cl.duoc.rinconsurapp.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class HistorialAdminUiState(
    val autorizado: Boolean = false,
    val registros: List<RegistroObservacion> = emptyList(),
    val accesos: List<Acceso> = emptyList(),
    val observadores: List<Usuario> = emptyList(),
    val fechaSeleccionada: String = "",
    val accesoSeleccionado: String = "",
    val observadorSeleccionado: Usuario? = null,
    val cargando: Boolean = false,
    val busquedaHecha: Boolean = false,
    val errorFiltro: String? = null
)

class HistorialAdminViewModel(application: Application) :
    AndroidViewModel(application) {

    private val repositorio = ObservacionRepository()
    private val usuarioRepositorio = UsuarioRepository()
    private val sesion = SesionPreferencias(application)

    private val _uiState = MutableStateFlow(HistorialAdminUiState())
    val uiState: StateFlow<HistorialAdminUiState> =
        _uiState.asStateFlow()

    init {
        iniciarPantalla()
    }

    fun iniciarPantalla() {
        viewModelScope.launch {
            try {
                val idUsuario = sesion.leer()

                if (idUsuario == SesionPreferencias.SIN_SESION) {
                    _uiState.value = HistorialAdminUiState()
                    return@launch
                }

                val usuario = usuarioRepositorio.buscarPorId(idUsuario)

                if (usuario.rolId != Rol.ID_ADMIN || !usuario.activo) {
                    _uiState.value = HistorialAdminUiState()
                    return@launch
                }

                val listaAccesos = try {
                    repositorio.listarAccesosActivos()
                } catch (e: Exception) {
                    Log.e("HistorialAdmin", "Error al cargar accesos", e)
                    emptyList()
                }

                val listaObservadores = try {
                    usuarioRepositorio.listarActivos()
                        .filter { it.rolId == Rol.ID_OBSERVADOR }
                } catch (e: Exception) {
                    Log.e("HistorialAdmin", "Error al cargar observadores", e)
                    emptyList()
                }

                _uiState.update {
                    it.copy(
                        autorizado = true,
                        accesos = listaAccesos,
                        observadores = listaObservadores
                    )
                }

            } catch (e: Exception) {
                Log.e("HistorialAdmin", "Error al verificar acceso", e)
            }
        }
    }

    fun onFechaCambiada(fecha: String) {
        _uiState.update {
            it.copy(
                fechaSeleccionada = fecha.trim(),
                errorFiltro = null
            )
        }
    }

    fun onAccesoCambiado(acceso: String) {
        _uiState.update {
            it.copy(
                accesoSeleccionado = acceso.trim(),
                errorFiltro = null
            )
        }
    }

    fun onObservadorCambiado(observador: Usuario?) {
        _uiState.update {
            it.copy(
                observadorSeleccionado = observador,
                errorFiltro = null
            )
        }
    }

    fun limpiarFiltros() {
        _uiState.update {
            it.copy(
                registros = emptyList(),
                fechaSeleccionada = "",
                accesoSeleccionado = "",
                observadorSeleccionado = null,
                busquedaHecha = false,
                errorFiltro = null
            )
        }
    }

    fun buscarRegistros() {
        val estadoActual = _uiState.value
        val errorFecha = validarFecha(estadoActual.fechaSeleccionada)

        if (errorFecha != null) {
            _uiState.update { it.copy(errorFiltro = errorFecha) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, errorFiltro = null) }
            try {
                val idUsuario = sesion.leer()

                if (idUsuario == SesionPreferencias.SIN_SESION) {
                    _uiState.value = HistorialAdminUiState()
                    return@launch
                }

                val usuario = usuarioRepositorio.buscarPorId(idUsuario)

                if (usuario.rolId != Rol.ID_ADMIN || !usuario.activo) {
                    _uiState.value = HistorialAdminUiState()
                    return@launch
                }

                val resultado = repositorio.filtrarObservaciones(
                    usuarioId = estadoActual.observadorSeleccionado?.id,
                    fecha = estadoActual.fechaSeleccionada,
                    acceso = estadoActual.accesoSeleccionado.ifBlank { null }
                )

                _uiState.update {
                    it.copy(
                        autorizado = true,
                        registros = resultado,
                        cargando = false,
                        busquedaHecha = true,
                        errorFiltro = null
                    )
                }

            } catch (e: Exception) {
                Log.e("HistorialAdmin", "Error al consultar registros", e)
                _uiState.update {
                    it.copy(
                        cargando = false,
                        errorFiltro = e.message ?: texto(R.string.historial_error_consulta)
                    )
                }
            }
        }
    }

    fun anularRegistro(
        idRegistro: Long,
        motivo: String,
        contrasena: String,
        onResultado: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val idUsuario = sesion.leer()

                if (idUsuario == SesionPreferencias.SIN_SESION) {
                    onResultado(false, texto(R.string.historial_error_sesion))
                    return@launch
                }

                val usuario = usuarioRepositorio.buscarPorId(idUsuario)

                if (usuario.rolId != Rol.ID_ADMIN || !usuario.activo) {
                    onResultado(false, texto(R.string.historial_error_permiso_anular))
                    return@launch
                }

                val estadoActual = _uiState.value

                repositorio.anularObservacion(
                    id = idRegistro,
                    rut = usuario.rut,
                    contrasena = contrasena,
                    motivo = motivo
                )

                val actualizados = repositorio.filtrarObservaciones(
                    usuarioId = estadoActual.observadorSeleccionado?.id,
                    fecha = estadoActual.fechaSeleccionada,
                    acceso = estadoActual.accesoSeleccionado.ifBlank { null }
                )

                _uiState.update {
                    it.copy(registros = actualizados)
                }

                onResultado(true, texto(R.string.historial_anulada_exito))

            } catch (e: Exception) {
                Log.e("HistorialAdmin", "Error al anular", e)

                onResultado(
                    false,
                    e.message ?: texto(R.string.historial_error_anular)
                )
            }
        }
    }

    private fun validarFecha(fecha: String): String? {
        if (fecha.isBlank()) {
            return texto(R.string.historial_error_fecha_obligatoria)
        }

        val formato = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply {
            isLenient = false
        }

        val fechaIngresada = try {
            formato.parse(fecha)
        } catch (e: Exception) {
            null
        } ?: return texto(R.string.historial_error_fecha_invalida)

        val limiteHoy = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.time

        if (fechaIngresada.after(limiteHoy)) {
            return texto(R.string.historial_error_fecha_futura)
        }

        return null
    }

    private fun texto(resId: Int): String =
        getApplication<Application>().getString(resId)
}