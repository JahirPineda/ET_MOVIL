package cl.duoc.viewmodel

import cl.duoc.data.entity.UsuarioEntity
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
class RegisterViewModelTest {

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
    fun `al cambiar rut actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = RegisterViewModel(repository)
        viewModel.onRutChanged("11.111.111-1")

        val state = viewModel.uiState.value
        assertEquals("11.111.111-1", state.rut)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar nombre actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = RegisterViewModel(repository)
        viewModel.onNombreChanged("Juan Pérez")

        val state = viewModel.uiState.value
        assertEquals("Juan Pérez", state.nombre)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar correo actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = RegisterViewModel(repository)
        viewModel.onCorreoChanged("juan@duoc.cl")

        val state = viewModel.uiState.value
        assertEquals("juan@duoc.cl", state.correo)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar contrasena actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = RegisterViewModel(repository)
        viewModel.onContrasenaChanged("123456")

        val state = viewModel.uiState.value
        assertEquals("123456", state.contrasena)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar rol actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = RegisterViewModel(repository)
        viewModel.onRolChanged("DOCENTE")

        val state = viewModel.uiState.value
        assertEquals("DOCENTE", state.rol)
    }

    @Test
    fun `al cambiar curso actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = RegisterViewModel(repository)
        viewModel.onCursoChanged("7.º básico B")

        val state = viewModel.uiState.value
        assertEquals("7.º básico B", state.cursoAsignado)
    }

    @Test
    fun `al cambiar asignatura actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = RegisterViewModel(repository)
        viewModel.onAsignaturaChanged("Historia")

        val state = viewModel.uiState.value
        assertEquals("Historia", state.asignaturaAsignada)
    }

    @Test
    fun `cuando hay campos vacios al registrar asigna mensaje de error`() = runTest(testDispatcher) {
        val viewModel = RegisterViewModel(repository)

        viewModel.registrarUsuario {}

        val state = viewModel.uiState.value
        assertEquals("Por favor complete todos los campos obligatorios", state.errorMessage)
    }

    @Test
    fun `cuando el rut ya existe en el repositorio asigna mensaje de usuario duplicado`() = runTest(testDispatcher) {
        val usuarioExistente = UsuarioEntity(
            id = "11.111.111-1",
            rut = "11.111.111-1",
            nombre = "Existente",
            correo = "ex@duoc.cl",
            contrasena = "123456",
            rol = "ESTUDIANTE",
            cursoAsignado = null,
            asignaturaAsignada = null
        )
        coEvery { repository.obtenerUsuarioPorId("11.111.111-1") } returns usuarioExistente

        val viewModel = RegisterViewModel(repository)
        viewModel.onRutChanged("11.111.111-1")
        viewModel.onNombreChanged("Nuevo Juan")
        viewModel.onCorreoChanged("juan@duoc.cl")
        viewModel.onContrasenaChanged("123456")

        viewModel.registrarUsuario {}
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Ya existe un usuario registrado con este RUT", state.errorMessage)
    }

    @Test
    fun `cuando el registro es exitoso como estudiante asigna isSuccess true`() = runTest(testDispatcher) {
        coEvery { repository.obtenerUsuarioPorId(any()) } returns null

        var fueExitoso = false
        val viewModel = RegisterViewModel(repository)
        viewModel.onRutChanged("22.222.222-2")
        viewModel.onNombreChanged("Estudiante Nuevo")
        viewModel.onCorreoChanged("estudiante@duoc.cl")
        viewModel.onContrasenaChanged("123456")
        viewModel.onRolChanged("ESTUDIANTE")

        viewModel.registrarUsuario { fueExitoso = true }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.isSuccess)
        assertEquals("¡Usuario registrado con éxito! Ya puedes iniciar sesión.", state.successMessage)
        assertTrue(fueExitoso)

        coVerify {
            repository.insertarUsuario(
                match {
                    it.id == "22.222.222-2" &&
                            it.rol == "ESTUDIANTE" &&
                            it.asignaturaAsignada == null
                }
            )
        }
    }

    @Test
    fun `cuando el registro es exitoso como docente guarda la asignatura asignada`() = runTest(testDispatcher) {
        coEvery { repository.obtenerUsuarioPorId(any()) } returns null

        val viewModel = RegisterViewModel(repository)
        viewModel.onRutChanged("33.333.333-3")
        viewModel.onNombreChanged("Docente Nuevo")
        viewModel.onCorreoChanged("docente@duoc.cl")
        viewModel.onContrasenaChanged("123456")
        viewModel.onRolChanged("DOCENTE")
        viewModel.onAsignaturaChanged("Física")

        viewModel.registrarUsuario {}
        advanceUntilIdle()

        coVerify {
            repository.insertarUsuario(
                match {
                    it.id == "33.333.333-3" &&
                            it.rol == "DOCENTE" &&
                            it.asignaturaAsignada == "Física"
                }
            )
        }
    }

    @Test
    fun `cuando ocurre una excepcion al registrar asigna mensaje de error`() = runTest(testDispatcher) {
        coEvery { repository.obtenerUsuarioPorId(any()) } returns null
        coEvery { repository.insertarUsuario(any()) } throws RuntimeException("Error en BD")

        val viewModel = RegisterViewModel(repository)
        viewModel.onRutChanged("44.444.444-4")
        viewModel.onNombreChanged("Juan Error")
        viewModel.onCorreoChanged("error@duoc.cl")
        viewModel.onContrasenaChanged("123456")

        viewModel.registrarUsuario {}
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Error al registrarse: Error en BD", state.errorMessage)
    }

    @Test
    fun `factory crea instancia de RegisterViewModel correctamente`() {
        val factory = RegisterViewModel.Factory(repository)
        val vm = factory.create(RegisterViewModel::class.java)
        assertNotNull(vm)
    }
}
