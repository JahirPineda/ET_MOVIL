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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetalleRegistroDocenteViewModelTest {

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
    fun `al instanciar carga el registro por su ID`() = runTest(testDispatcher) {
        val registro = RegistroEntity(
            id = 50L,
            bitacoraId = 10L,
            estudianteId = "est-1",
            observacion = "Observación detallada",
            fotoUri = "content://foto",
            fecha = "15/05/2026",
            estado = "PENDIENTE"
        )
        coEvery { repository.obtenerRegistroPorId(50L) } returns registro

        val viewModel = DetalleRegistroDocenteViewModel(repository, 50L)
        advanceUntilIdle()

        val resultado = viewModel.registro.value
        assertNotNull(resultado)
        assertEquals(50L, resultado?.id)
        assertEquals("Observación detallada", resultado?.observacion)
    }

    @Test
    fun `al actualizar retroalimentacion llama al repositorio y recarga registro`() = runTest(testDispatcher) {
        val registroPendiente = RegistroEntity(
            id = 50L,
            bitacoraId = 10L,
            estudianteId = "est-1",
            observacion = "Observación detallada",
            fotoUri = null,
            fecha = "15/05/2026",
            estado = "PENDIENTE"
        )
        val registroRevisado = registroPendiente.copy(
            estado = "REVISADO",
            retroalimentacionDocente = "Excelente avance"
        )
        coEvery { repository.obtenerRegistroPorId(50L) } returnsMany listOf(registroPendiente, registroRevisado)

        var completado = false
        val viewModel = DetalleRegistroDocenteViewModel(repository, 50L)
        advanceUntilIdle()

        viewModel.actualizarRetroalimentacionYEstado("Excelente avance", "REVISADO") { completado = true }
        advanceUntilIdle()

        coVerify {
            repository.actualizarRetroalimentacionYEstadoRegistro(50L, "REVISADO", "Excelente avance")
        }
        assertEquals("REVISADO", viewModel.registro.value?.estado)
        assertEquals("Excelente avance", viewModel.registro.value?.retroalimentacionDocente)
        assertTrue(completado)
    }

    @Test
    fun `factory crea instancia de DetalleRegistroDocenteViewModel correctamente`() {
        val factory = DetalleRegistroDocenteViewModel.Factory(repository, 50L)
        val vm = factory.create(DetalleRegistroDocenteViewModel::class.java)
        assertNotNull(vm)
    }
}
