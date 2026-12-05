package cl.duoc.viewmodel

import cl.duoc.data.entity.BitacoraEntity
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BitacoraDetailViewModelTest {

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
    fun `al instanciar carga la bitacora por su ID`() = runTest(testDispatcher) {
        val bitacora = BitacoraEntity(
            id = 10L,
            titulo = "Bitácora Detalle",
            descripcion = "Descripción completa",
            fecha = "10/10/2026",
            curso = "8.º básico A",
            estado = "PUBLICADA",
            docenteId = "doc-10"
        )
        coEvery { repository.obtenerBitacoraPorId(10L) } returns bitacora

        val viewModel = BitacoraDetailViewModel(repository, 10L)
        advanceUntilIdle()

        val resultado = viewModel.bitacora.value
        assertNotNull(resultado)
        assertEquals("Bitácora Detalle", resultado?.titulo)
        assertEquals("PUBLICADA", resultado?.estado)
    }

    @Test
    fun `al actualizar estado llama al repositorio y recarga la bitacora`() = runTest(testDispatcher) {
        val bitacoraAbierta = BitacoraEntity(
            id = 10L,
            titulo = "Bitácora Detalle",
            descripcion = "Descripción completa",
            fecha = "10/10/2026",
            curso = "8.º básico A",
            estado = "PUBLICADA",
            docenteId = "doc-10"
        )
        val bitacoraCerrada = bitacoraAbierta.copy(estado = "CERRADA")

        coEvery { repository.obtenerBitacoraPorId(10L) } returnsMany listOf(bitacoraAbierta, bitacoraCerrada)

        var completado = false
        val viewModel = BitacoraDetailViewModel(repository, 10L)
        advanceUntilIdle()

        viewModel.actualizarEstado("CERRADA") { completado = true }
        advanceUntilIdle()

        coVerify { repository.actualizarEstadoBitacora(10L, "CERRADA") }
        assertEquals("CERRADA", viewModel.bitacora.value?.estado)
        org.junit.Assert.assertTrue(completado)
    }

    @Test
    fun `factory crea instancia de BitacoraDetailViewModel correctamente`() {
        val factory = BitacoraDetailViewModel.Factory(repository, 10L)
        val vm = factory.create(BitacoraDetailViewModel::class.java)
        assertNotNull(vm)
    }
}
