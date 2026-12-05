package cl.duoc.viewmodel

import android.app.Application
import cl.duoc.data.entity.BitacoraEntity
import cl.duoc.data.repository.AppRepository
import cl.duoc.util.NotificationHelper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.runs
import io.mockk.unmockkObject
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
class BitacoraViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: AppRepository = mockk(relaxed = true)
    private val application: Application = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        mockkObject(NotificationHelper)
        every { NotificationHelper.mostrarNotificacion(any(), any(), any()) } just runs
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkObject(NotificationHelper)
    }

    @Test
    fun `al instanciar con bitacoraId existente carga datos de la bitacora`() = runTest(testDispatcher) {
        val bitacoraExistente = BitacoraEntity(
            id = 5L,
            titulo = "Bitácora de Prueba",
            descripcion = "Descripción detallada de la bitácora",
            fecha = "15/05/2026",
            curso = "6.º básico A",
            estado = "PUBLICADA",
            docenteId = "doc-123"
        )
        coEvery { repository.obtenerBitacoraPorId(5L) } returns bitacoraExistente

        val viewModel = BitacoraViewModel(application, repository, 5L)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Bitácora de Prueba", state.titulo)
        assertEquals("Descripción detallada de la bitácora", state.descripcion)
        assertEquals("15/05/2026", state.fecha)
        assertEquals("6.º básico A", state.curso)
        assertEquals("PUBLICADA", state.estado)
    }

    @Test
    fun `al cambiar titulo actualiza el estado y limpia error`() = runTest(testDispatcher) {
        val viewModel = BitacoraViewModel(application, repository)
        viewModel.onTituloChanged("Nuevo Título")

        val state = viewModel.uiState.value
        assertEquals("Nuevo Título", state.titulo)
        assertNull(state.tituloError)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar descripcion actualiza el estado y limpia error`() = runTest(testDispatcher) {
        val viewModel = BitacoraViewModel(application, repository)
        viewModel.onDescripcionChanged("Nueva Descripción de prueba")

        val state = viewModel.uiState.value
        assertEquals("Nueva Descripción de prueba", state.descripcion)
        assertNull(state.descripcionError)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar fecha actualiza el estado y limpia error`() = runTest(testDispatcher) {
        val viewModel = BitacoraViewModel(application, repository)
        viewModel.onFechaChanged("20/06/2026")

        val state = viewModel.uiState.value
        assertEquals("20/06/2026", state.fecha)
        assertNull(state.fechaError)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar curso actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = BitacoraViewModel(application, repository)
        viewModel.onCursoChanged("7.º básico B")

        val state = viewModel.uiState.value
        assertEquals("7.º básico B", state.curso)
    }

    @Test
    fun `al cambiar estado actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = BitacoraViewModel(application, repository)
        viewModel.onEstadoChanged("CERRADA")

        val state = viewModel.uiState.value
        assertEquals("CERRADA", state.estado)
    }

    @Test
    fun `al guardar con titulo corto asigna error de titulo`() = runTest(testDispatcher) {
        val viewModel = BitacoraViewModel(application, repository)
        viewModel.onTituloChanged("Hola")
        viewModel.onDescripcionChanged("Descripción válida de prueba")
        viewModel.onFechaChanged("15/05/2026")

        viewModel.guardarBitacora("doc-123") {}

        val state = viewModel.uiState.value
        assertEquals("El título debe tener al menos 5 caracteres", state.tituloError)
    }

    @Test
    fun `al guardar con descripcion corta asigna error de descripcion`() = runTest(testDispatcher) {
        val viewModel = BitacoraViewModel(application, repository)
        viewModel.onTituloChanged("Título Válido")
        viewModel.onDescripcionChanged("Corta")
        viewModel.onFechaChanged("15/05/2026")

        viewModel.guardarBitacora("doc-123") {}

        val state = viewModel.uiState.value
        assertEquals("La descripción debe tener al menos 10 caracteres", state.descripcionError)
    }

    @Test
    fun `al guardar con fecha invalida asigna error de fecha`() = runTest(testDispatcher) {
        val viewModel = BitacoraViewModel(application, repository)
        viewModel.onTituloChanged("Título Válido")
        viewModel.onDescripcionChanged("Descripción válida de prueba")
        viewModel.onFechaChanged("2026-05-15")

        viewModel.guardarBitacora("doc-123") {}

        val state = viewModel.uiState.value
        assertEquals("Fecha inválida (formato requerido: dd/MM/yyyy)", state.fechaError)
    }

    @Test
    fun `al crear nueva bitacora exitosamente inserta en repositorio y notifica`() = runTest(testDispatcher) {
        coEvery { repository.insertarBitacora(any()) } returns 10L

        var ejecutado = false
        val viewModel = BitacoraViewModel(application, repository)
        viewModel.onTituloChanged("Título de Bitácora")
        viewModel.onDescripcionChanged("Descripción con mas de 10 caracteres")
        viewModel.onFechaChanged("15/05/2026")
        viewModel.onCursoChanged("6.º básico A")
        viewModel.onEstadoChanged("PUBLICADA")

        viewModel.guardarBitacora("doc-123") { ejecutado = true }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isSuccess)
        assertEquals("Bitácora guardada exitosamente", state.successMessage)
        assertTrue(ejecutado)

        coVerify {
            repository.insertarBitacora(
                match {
                    it.titulo == "Título de Bitácora" &&
                            it.docenteId == "doc-123"
                }
            )
        }
    }

    @Test
    fun `al editar bitacora existente exitosamente actualiza en repositorio y notifica`() = runTest(testDispatcher) {
        val bitacoraPrevio = BitacoraEntity(
            id = 5L,
            titulo = "Título Viejo",
            descripcion = "Descripción vieja de prueba",
            fecha = "15/05/2026",
            curso = "6.º básico A",
            estado = "PUBLICADA",
            docenteId = "doc-123"
        )
        coEvery { repository.obtenerBitacoraPorId(5L) } returns bitacoraPrevio

        val viewModel = BitacoraViewModel(application, repository, 5L)
        advanceUntilIdle()

        viewModel.onTituloChanged("Título Actualizado")
        viewModel.guardarBitacora("doc-123") {}
        advanceUntilIdle()

        coVerify {
            repository.actualizarBitacora(
                match {
                    it.id == 5L && it.titulo == "Título Actualizado"
                }
            )
        }
    }

    @Test
    fun `cuando ocurre excepcion al guardar muestra mensaje de error`() = runTest(testDispatcher) {
        coEvery { repository.insertarBitacora(any()) } throws RuntimeException("Error en servidor")

        val viewModel = BitacoraViewModel(application, repository)
        viewModel.onTituloChanged("Título Válido")
        viewModel.onDescripcionChanged("Descripción con mas de 10 caracteres")
        viewModel.onFechaChanged("15/05/2026")

        viewModel.guardarBitacora("doc-123") {}
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Error al guardar bitácora: Error en servidor", state.errorMessage)
    }

    @Test
    fun `factory crea instancia de BitacoraViewModel correctamente`() {
        val factory = BitacoraViewModel.Factory(application, repository, 5L)
        val vm = factory.create(BitacoraViewModel::class.java)
        assertNotNull(vm)
    }
}
