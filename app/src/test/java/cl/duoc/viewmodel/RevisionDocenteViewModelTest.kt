package cl.duoc.viewmodel

import cl.duoc.data.entity.BitacoraEntity
import cl.duoc.data.entity.RegistroEntity
import cl.duoc.data.repository.AppRepository
import io.mockk.coEvery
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
class RevisionDocenteViewModelTest {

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
    fun `al instanciar carga los datos de la bitacora y sus registros`() = runTest(testDispatcher) {
        val bitacora = BitacoraEntity(
            id = 10L,
            titulo = "Bitácora de Ciencias",
            descripcion = "Experimentos de laboratorio",
            fecha = "15/05/2026",
            curso = "6.º básico A",
            estado = "PUBLICADA",
            docenteId = "doc-1"
        )
        val registros = listOf(
            RegistroEntity(
                id = 100L,
                bitacoraId = 10L,
                estudianteId = "est-1",
                observacion = "Reporte de experimento",
                fotoUri = null,
                fecha = "15/05/2026",
                estado = "PENDIENTE"
            )
        )

        coEvery { repository.obtenerBitacoraPorId(10L) } returns bitacora
        every { repository.obtenerRegistrosPorBitacora(10L) } returns flowOf(registros)

        val viewModel = RevisionDocenteViewModel(repository, 10L)
        advanceUntilIdle()

        assertEquals("Bitácora de Ciencias", viewModel.bitacora.value?.titulo)
        assertEquals(1, viewModel.registros.value.size)
        assertEquals("Reporte de experimento", viewModel.registros.value[0].observacion)
    }

    @Test
    fun `cuando no hay registros para la bitacora retorna lista vacia`() = runTest(testDispatcher) {
        coEvery { repository.obtenerBitacoraPorId(10L) } returns null
        every { repository.obtenerRegistrosPorBitacora(10L) } returns flowOf(emptyList())

        val viewModel = RevisionDocenteViewModel(repository, 10L)
        advanceUntilIdle()

        assertTrue(viewModel.registros.value.isEmpty())
    }

    @Test
    fun `factory crea instancia de RevisionDocenteViewModel correctamente`() {
        val factory = RevisionDocenteViewModel.Factory(repository, 10L)
        val vm = factory.create(RevisionDocenteViewModel::class.java)
        assertNotNull(vm)
    }
}
