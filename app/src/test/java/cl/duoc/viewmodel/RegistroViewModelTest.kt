package cl.duoc.viewmodel

import cl.duoc.data.entity.RegistroEntity
import cl.duoc.data.repository.AppRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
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
class RegistroViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: AppRepository = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `al instanciar con registroId carga datos del registro previo`() = runTest(testDispatcher) {
        val registroPrevio = RegistroEntity(
            id = 3L,
            bitacoraId = 10L,
            estudianteId = "est-1",
            observacion = "Observación realizada previamente",
            fotoUri = "content://foto123",
            fecha = "12/04/2026",
            estado = "PENDIENTE"
        )
        coEvery { repository.obtenerRegistroPorId(3L) } returns registroPrevio

        val viewModel = RegistroViewModel(repository, 3L)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("12/04/2026", state.fecha)
        assertEquals("Observación realizada previamente", state.observacion)
        assertEquals("content://foto123", state.fotoUri)
        assertFalse(state.esRevisado)
    }

    @Test
    fun `al cambiar fecha actualiza estado cuando no esta revisado`() = runTest(testDispatcher) {
        val viewModel = RegistroViewModel(repository)
        viewModel.onFechaChanged("18/05/2026")

        val state = viewModel.uiState.value
        assertEquals("18/05/2026", state.fecha)
        assertNull(state.fechaError)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar observacion actualiza estado cuando no esta revisado`() = runTest(testDispatcher) {
        val viewModel = RegistroViewModel(repository)
        viewModel.onObservacionChanged("Observación válida de más de 10 caracteres")

        val state = viewModel.uiState.value
        assertEquals("Observación válida de más de 10 caracteres", state.observacion)
        assertNull(state.observacionError)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar fotoUri actualiza estado cuando no esta revisado`() = runTest(testDispatcher) {
        val viewModel = RegistroViewModel(repository)
        viewModel.onFotoUriChanged("content://foto_nueva")

        val state = viewModel.uiState.value
        assertEquals("content://foto_nueva", state.fotoUri)
    }

    @Test
    fun `no permite modificar campos si el registro esta revisado`() = runTest(testDispatcher) {
        val registroRevisado = RegistroEntity(
            id = 3L,
            bitacoraId = 10L,
            estudianteId = "est-1",
            observacion = "Original",
            fotoUri = null,
            fecha = "12/04/2026",
            estado = "REVISADO"
        )
        coEvery { repository.obtenerRegistroPorId(3L) } returns registroRevisado

        val viewModel = RegistroViewModel(repository, 3L)
        advanceUntilIdle()

        viewModel.onFechaChanged("20/05/2026")
        viewModel.onObservacionChanged("Intento modificar")
        viewModel.onFotoUriChanged("content://foto_intento")

        val state = viewModel.uiState.value
        assertEquals("12/04/2026", state.fecha)
        assertEquals("Original", state.observacion)
        assertNull(state.fotoUri)
    }

    @Test
    fun `al guardar con registro revisado asigna error de bloqueo`() = runTest(testDispatcher) {
        val registroRevisado = RegistroEntity(
            id = 3L,
            bitacoraId = 10L,
            estudianteId = "est-1",
            observacion = "Original",
            fotoUri = null,
            fecha = "12/04/2026",
            estado = "REVISADO"
        )
        coEvery { repository.obtenerRegistroPorId(3L) } returns registroRevisado

        val viewModel = RegistroViewModel(repository, 3L)
        advanceUntilIdle()

        viewModel.guardarOActualizarRegistro(10L, "est-1") {}

        val state = viewModel.uiState.value
        assertEquals(
            "Este registro ya ha sido marcado como 'REVISADO' por el docente y no puede ser modificado.",
            state.errorMessage
        )
    }

    @Test
    fun `al guardar con fecha invalida asigna error de fecha`() = runTest(testDispatcher) {
        val viewModel = RegistroViewModel(repository)
        viewModel.onFechaChanged("2026-05-18")
        viewModel.onObservacionChanged("Observación válida de más de 10 caracteres")

        viewModel.guardarOActualizarRegistro(10L, "est-1") {}

        val state = viewModel.uiState.value
        assertEquals("Fecha inválida (formato requerido: dd/MM/yyyy)", state.fechaError)
    }

    @Test
    fun `al guardar con observacion corta asigna error de observacion`() = runTest(testDispatcher) {
        val viewModel = RegistroViewModel(repository)
        viewModel.onFechaChanged("18/05/2026")
        viewModel.onObservacionChanged("Corta")

        viewModel.guardarOActualizarRegistro(10L, "est-1") {}

        val state = viewModel.uiState.value
        assertEquals("La observación debe tener al menos 10 caracteres", state.observacionError)
    }

    @Test
    fun `al crear nuevo registro exitosamente inserta en repositorio`() = runTest(testDispatcher) {
        coEvery { repository.insertarRegistro(any()) } returns 1L

        var completado = false
        val viewModel = RegistroViewModel(repository)
        viewModel.onFechaChanged("18/05/2026")
        viewModel.onObservacionChanged("Observación del estudiante sobre el experimento")

        viewModel.guardarOActualizarRegistro(10L, "est-1") { completado = true }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isSuccess)
        assertEquals("¡Registro enviado con éxito!", state.successMessage)
        assertTrue(completado)

        coVerify {
            repository.insertarRegistro(
                match {
                    it.bitacoraId == 10L &&
                            it.estudianteId == "est-1" &&
                            it.estado == "PENDIENTE"
                }
            )
        }
    }

    @Test
    fun `al editar registro existente exitosamente actualiza en repositorio`() = runTest(testDispatcher) {
        val registroPrevio = RegistroEntity(
            id = 5L,
            bitacoraId = 10L,
            estudianteId = "est-1",
            observacion = "Observación previa larga",
            fotoUri = null,
            fecha = "18/05/2026",
            estado = "PENDIENTE"
        )
        coEvery { repository.obtenerRegistroPorId(5L) } returns registroPrevio

        val viewModel = RegistroViewModel(repository, 5L)
        advanceUntilIdle()

        viewModel.onObservacionChanged("Observación editada de nuevo con más detalle")
        viewModel.guardarOActualizarRegistro(10L, "est-1") {}
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isSuccess)
        assertEquals("¡Registro actualizado con éxito!", state.successMessage)

        coVerify {
            repository.actualizarRegistro(
                match {
                    it.id == 5L && it.observacion == "Observación editada de nuevo con más detalle"
                }
            )
        }
    }

    @Test
    fun `cuando ocurre excepcion al guardar muestra mensaje de error`() = runTest(testDispatcher) {
        coEvery { repository.insertarRegistro(any()) } throws RuntimeException("Error en base de datos")

        val viewModel = RegistroViewModel(repository)
        viewModel.onFechaChanged("18/05/2026")
        viewModel.onObservacionChanged("Observación válida de más de 10 caracteres")

        viewModel.guardarOActualizarRegistro(10L, "est-1") {}
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Error al guardar registro: Error en base de datos", state.errorMessage)
    }

    @Test
    fun `factory crea instancia de RegistroViewModel correctamente`() {
        val factory = RegistroViewModel.Factory(repository, 5L)
        val vm = factory.create(RegistroViewModel::class.java)
        assertNotNull(vm)
    }
}
