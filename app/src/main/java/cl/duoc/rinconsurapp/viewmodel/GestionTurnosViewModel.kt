package cl.duoc.rinconsurapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.rinconsurapp.data.TurnoRepository
import cl.duoc.rinconsurapp.data.UsuarioRepository
import cl.duoc.rinconsurapp.data.ObservacionRepository
import cl.duoc.rinconsurapp.model.GestionTurnosUiState
import cl.duoc.rinconsurapp.model.Usuario
import cl.duoc.rinconsurapp.model.Rol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GestionTurnosViewModel : ViewModel() {

    private val repositorio = TurnoRepository()
    private val usuariosRepository = UsuarioRepository()
    private val accesosRepository = ObservacionRepository()

    private val _uiState = MutableStateFlow(GestionTurnosUiState())
    val uiState: StateFlow<GestionTurnosUiState> = _uiState.asStateFlow()

    init {
        cargarDatos()
    }

    private fun ejecutar(accion: suspend () -> Unit) {
        if (_uiState.value.cargando) return

        _uiState.update {
            it.copy(cargando = true, error = null, mensajeExito = null)
        }

        viewModelScope.launch {
            try {
                accion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = e.message ?: "Ocurrió un error inesperado")
                }
            } finally {
                _uiState.update { it.copy(cargando = false) }
            }
        }
    }

    fun cargarDatos() = ejecutar {
        val observadores = usuariosRepository.listarActivos()
            .filter { it.rolId == Rol.ID_OBSERVADOR }

        val accesos = accesosRepository.listarTodosLosAccesos()
        val turnos = repositorio.listarActivos()

        _uiState.update {
            it.copy(
                observadores = observadores,
                accesos = accesos,
                turnos = turnos
            )
        }
    }

    fun seleccionarObservador(usuario: Usuario) = ejecutar {
        _uiState.update {
            it.copy(
                observadorSeleccionado = usuario,
                turnoHoy = null,
                historial = emptyList(),
                excepciones = emptyList(),
                movimientos = emptyList(),
                accesoSeleccionado = null,
                diasSeleccionados = emptySet(),
                horaInicio = "08:00",
                horaFin = "16:00"
            )
        }

        actualizarDetalle(usuario.id)
    }

    private suspend fun actualizarDetalle(observadorId: Long) {
        val historial = repositorio.historialAsignaciones(observadorId)
        val turnoHoy = repositorio.consultarHoy(observadorId)
        val habitual = historial.firstOrNull { it.activo }

        val excepciones = historial.flatMap {
            repositorio.listarExcepciones(it.id)
        }

        val movimientos = historial.flatMap {
            repositorio.listarMovimientos(it.id)
        }.sortedByDescending { it.fechaHora }

        _uiState.update {
            it.copy(
                historial = historial,
                turnoHoy = turnoHoy,
                excepciones = excepciones,
                movimientos = movimientos,
                accesoSeleccionado = habitual?.accesoId,
                diasSeleccionados = habitual?.diasSemana
                    ?.split(",")
                    ?.mapNotNull { dia -> dia.toIntOrNull() }
                    ?.toSet() ?: emptySet(),
                horaInicio = habitual?.horaInicio?.take(5) ?: "08:00",
                horaFin = habitual?.horaFin?.take(5) ?: "16:00"
            )
        }
    }

    fun actualizarDetalle() {
        val id = _uiState.value.observadorSeleccionado?.id ?: return
        ejecutar { actualizarDetalle(id) }
    }

    fun seleccionarAcceso(id: Long) {
        _uiState.update { it.copy(accesoSeleccionado = id) }
    }

    fun seleccionarDia(dia: Int) {
        if (dia !in 1..7) return

        _uiState.update {
            val dias = if (dia in it.diasSeleccionados) {
                it.diasSeleccionados - dia
            } else {
                it.diasSeleccionados + dia
            }

            it.copy(diasSeleccionados = dias)
        }
    }

    fun cambiarHoraInicio(hora: String) {
        _uiState.update { it.copy(horaInicio = hora) }
    }

    fun cambiarHoraFin(hora: String) {
        _uiState.update { it.copy(horaFin = hora) }
    }

    private fun minutos(hora: String): Int? {
        if (!hora.matches(Regex("^\\d{2}:\\d{2}$"))) return null

        val partes = hora.split(":")
        val h = partes[0].toIntOrNull() ?: return null
        val m = partes[1].toIntOrNull() ?: return null

        if (h !in 0..23 || m !in 0..59) return null

        return h * 60 + m
    }

    private fun validarHorario(inicio: String, fin: String): String? {
        val minutosInicio = minutos(inicio)
            ?: return "Ingresa una hora de inicio válida"

        val minutosFin = minutos(fin)
            ?: return "Ingresa una hora de término válida"

        return when {
            minutosInicio < 480 || minutosFin > 1320 ->
                "El horario permitido es de 08:00 a 22:00"

            minutosFin <= minutosInicio ->
                "El término debe ser posterior al inicio"

            minutosFin - minutosInicio > 600 ->
                "El turno no puede superar 10 horas"

            else -> null
        }
    }

    private fun mostrarError(mensaje: String) {
        _uiState.update {
            it.copy(error = mensaje, mensajeExito = null)
        }
    }

    fun guardarAsignacion() {
        val estado = _uiState.value

        val observador = estado.observadorSeleccionado
            ?: return mostrarError("Debes seleccionar un observador")

        val acceso = estado.accesoSeleccionado
            ?: return mostrarError("Debes seleccionar un acceso")

        if (estado.accesos.none { it.id == acceso && it.activo }) {
            return mostrarError("El acceso seleccionado no está habilitado")
        }

        if (estado.diasSeleccionados.isEmpty()) {
            return mostrarError("Debes seleccionar al menos un día")
        }

        validarHorario(estado.horaInicio, estado.horaFin)?.let {
            return mostrarError(it)
        }

        ejecutar {
            repositorio.asignarHabitual(
                observadorId = observador.id,
                accesoId = acceso,
                diasSemana = estado.diasSeleccionados.sorted().joinToString(","),
                horaInicio = "${estado.horaInicio}:00",
                horaFin = "${estado.horaFin}:00"
            )

            _uiState.update {
                it.copy(mensajeExito = "Horario habitual guardado correctamente")
            }

            val turnos = repositorio.listarActivos()
            _uiState.update { it.copy(turnos = turnos) }

            actualizarDetalle(observador.id)
        }
    }

    fun cambiarAccesoHoy(accesoId: Long) {
        val estado = _uiState.value
        val id = estado.observadorSeleccionado?.id ?: return

        if (estado.accesos.none { it.id == accesoId && it.activo }) {
            return mostrarError("El acceso seleccionado no está habilitado")
        }

        ejecutar {
            repositorio.cambiarAccesoHoy(id, accesoId)

            _uiState.update {
                it.copy(mensajeExito = "Acceso de hoy actualizado correctamente")
            }

            actualizarDetalle(id)
        }
    }

    fun cambiarTerminoHoy(horaFin: String) {
        val estado = _uiState.value
        val id = estado.observadorSeleccionado?.id ?: return

        val inicio = estado.turnoHoy?.horaInicio?.take(5)
            ?: return mostrarError("El observador no tiene un turno asignado")

        validarHorario(inicio, horaFin)?.let {
            return mostrarError(it)
        }

        ejecutar {
            repositorio.cambiarTerminoHoy(id, "$horaFin:00")

            _uiState.update {
                it.copy(mensajeExito = "Horario de hoy actualizado correctamente")
            }

            actualizarDetalle(id)
        }
    }

    fun finalizarTurnoAhora() {
        val id = _uiState.value.observadorSeleccionado?.id ?: return

        ejecutar {
            repositorio.finalizarTurnoAhora(id)

            _uiState.update {
                it.copy(mensajeExito = "La jornada fue finalizada correctamente")
            }

            actualizarDetalle(id)
        }
    }

    fun limpiarMensajes() {
        _uiState.update {
            it.copy(error = null, mensajeExito = null)
        }
    }
}