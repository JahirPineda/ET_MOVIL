package cl.duoc.viewmodel

import cl.duoc.data.entity.RegistroEntity
import cl.duoc.data.repository.AppRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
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
class HistorialRegistrosViewModelTest {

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
    fun `al instanciar carga los registros del estudiante`() = runTest(testDispatcher) {
        val registros = listOf(
            RegistroEntity(
                id = 1L,
                bitacoraId = 10L,
                estudianteId = "est-1",
                observacion = "Registro 1",
                fotoUri = null,
                fecha = "10/05/2026",
                estado = "APROBADO"
            ),
            RegistroEntity(
                id = 2L,
                bitacoraId = 11L,
                estudianteId = "est-1",
                observacion = "Registro 2",
                fotoUri = null,
                fecha = "12/05/2026",
                estado = "PENDIENTE"
            )
        )
        every { repository.obtenerRegistrosPorEstudiante("est-1") } returns flowOf(registros)

        val viewModel = HistorialRegistrosViewModel(repository, "est-1")
        advanceUntilIdle()

        val resultado = viewModel.registros.value
        assertEquals(2, resultado.size)
        assertEquals("Registro 1", resultado[0].observacion)
        assertEquals("Registro 2", resultado[1].observacion)
    }

    @Test
    fun `cuando el estudiante no tiene registros retorna lista vacia`() = runTest(testDispatcher) {
        every { repository.obtenerRegistrosPorEstudiante("est-2") } returns flowOf(emptyList())

        val viewModel = HistorialRegistrosViewModel(repository, "est-2")
        advanceUntilIdle()

        val resultado = viewModel.registros.value
        assertTrue(resultado.isEmpty())
    }

    @Test
    fun `factory crea instancia de HistorialRegistrosViewModel correctamente`() {
        val factory = HistorialRegistrosViewModel.Factory(repository, "est-1")
        val vm = factory.create(HistorialRegistrosViewModel::class.java)
        assertNotNull(vm)
    }
}
