package cl.duoc.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cl.duoc.data.entity.BitacoraEntity
import cl.duoc.data.repository.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BitacorasListViewModel(
    private val repository: AppRepository,
    private val rolUsuario: String? = null,
    private val cursoAsignado: String? = null
) : ViewModel() {

    private val _bitacoras = MutableStateFlow<List<BitacoraEntity>>(emptyList())
    val bitacoras: StateFlow<List<BitacoraEntity>> = _bitacoras.asStateFlow()

    init {
        cargarBitacoras()
    }

    private fun cargarBitacoras() {
        viewModelScope.launch {
            try {
                repository.sincronizarDesdeServidor()
            } catch (_: Exception) {
                // Si falla la conexión de red, la app mantendrá los datos locales de Room
            }
        }

        viewModelScope.launch {
            repository.obtenerTodasLasBitacoras().collect { lista ->
                val esEstudiante = rolUsuario?.trim().equals("ESTUDIANTE", ignoreCase = true)
                val cursoNorm = cursoAsignado?.trim()

                _bitacoras.value = if (esEstudiante && !cursoNorm.isNullOrBlank()) {
                    lista.filter { bitacora ->
                        bitacora.curso.trim().equals(cursoNorm, ignoreCase = true)
                    }
                } else {
                    lista
                }
            }
        }
    }

    class Factory(
        private val repository: AppRepository,
        private val rolUsuario: String? = null,
        private val cursoAsignado: String? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BitacorasListViewModel(repository, rolUsuario, cursoAsignado) as T
        }
    }
}