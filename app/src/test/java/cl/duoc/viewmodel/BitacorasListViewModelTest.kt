package cl.duoc.viewmodel

import cl.duoc.data.entity.BitacoraEntity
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
class BitacorasListViewModelTest {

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
    fun `al instanciar carga la lista de bitacoras desde el repositorio`() = runTest(testDispatcher) {
        val lista = listOf(
            BitacoraEntity(
                id = 1L,
                titulo = "Bitácora 1",
                descripcion = "Desc 1",
                fecha = "15/05/2026",
                curso = "6.º básico A",
                estado = "PUBLICADA",
                docenteId = "doc-1"
            ),
            BitacoraEntity(
                id = 2L,
                titulo = "Bitácora 2",
                descripcion = "Desc 2",
                fecha = "16/05/2026",
                curso = "6.º básico B",
                estado = "PUBLICADA",
                docenteId = "doc-1"
            )
        )
        every { repository.obtenerTodasLasBitacoras() } returns flowOf(lista)

        val viewModel = BitacorasListViewModel(repository)
        advanceUntilIdle()

        val bitacoras = viewModel.bitacoras.value
        assertEquals(2, bitacoras.size)
        assertEquals("Bitácora 1", bitacoras[0].titulo)
        assertEquals("Bitácora 2", bitacoras[1].titulo)
    }

    @Test
    fun `cuando la lista de bitacoras esta vacia retorna lista vacia`() = runTest(testDispatcher) {
        every { repository.obtenerTodasLasBitacoras() } returns flowOf(emptyList())

        val viewModel = BitacorasListViewModel(repository)
        advanceUntilIdle()

        val bitacoras = viewModel.bitacoras.value
        assertTrue(bitacoras.isEmpty())
    }

    @Test
    fun `factory crea instancia de BitacorasListViewModel correctamente`() {
        val factory = BitacorasListViewModel.Factory(repository, "ESTUDIANTE", "7.º básico A")
        val vm = factory.create(BitacorasListViewModel::class.java)
        assertNotNull(vm)
    }

    @Test
    fun `cuando el usuario es ESTUDIANTE solo carga las bitacoras de su curso asignado`() = runTest(testDispatcher) {
        val lista = listOf(
            BitacoraEntity(
                id = 1L,
                titulo = "Bitácora 5to",
                descripcion = "Desc 1",
                fecha = "15/05/2026",
                curso = "5.º básico A",
                estado = "PUBLICADA",
                docenteId = "doc-1"
            ),
            BitacoraEntity(
                id = 2L,
                titulo = "Bitácora 7mo",
                descripcion = "Desc 2",
                fecha = "16/05/2026",
                curso = "7.º básico A",
                estado = "PUBLICADA",
                docenteId = "doc-1"
            )
        )
        every { repository.obtenerTodasLasBitacoras() } returns flowOf(lista)

        val viewModel = BitacorasListViewModel(repository, rolUsuario = "ESTUDIANTE", cursoAsignado = "7.º básico A")
        advanceUntilIdle()

        val bitacoras = viewModel.bitacoras.value
        assertEquals(1, bitacoras.size)
        assertEquals("Bitácora 7mo", bitacoras[0].titulo)
        assertEquals("7.º básico A", bitacoras[0].curso)
    }

    @Test
    fun `cuando el usuario es DOCENTE carga todas las bitacoras sin filtrar por curso`() = runTest(testDispatcher) {
        val lista = listOf(
            BitacoraEntity(
                id = 1L,
                titulo = "Bitácora 5to",
                descripcion = "Desc 1",
                fecha = "15/05/2026",
                curso = "5.º básico A",
                estado = "PUBLICADA",
                docenteId = "doc-1"
            ),
            BitacoraEntity(
                id = 2L,
                titulo = "Bitácora 7mo",
                descripcion = "Desc 2",
                fecha = "16/05/2026",
                curso = "7.º básico A",
                estado = "PUBLICADA",
                docenteId = "doc-1"
            )
        )
        every { repository.obtenerTodasLasBitacoras() } returns flowOf(lista)

        val viewModel = BitacorasListViewModel(repository, rolUsuario = "DOCENTE", cursoAsignado = "7.º básico A")
        advanceUntilIdle()

        val bitacoras = viewModel.bitacoras.value
        assertEquals(2, bitacoras.size)
    }
}
