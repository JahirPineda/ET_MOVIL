package cl.duoc.viewmodel

import cl.duoc.data.SessionManager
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
class PerfilViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: AppRepository = mockk(relaxed = true)

    private val usuarioEstudiante = UsuarioEntity(
        id = "11.111.111-1",
        rut = "11.111.111-1",
        nombre = "Estudiante Original",
        correo = "estudiante@duoc.cl",
        contrasena = "123456",
        rol = "ESTUDIANTE",
        cursoAsignado = "6.º básico A",
        asignaturaAsignada = null
    )

    private val usuarioDocente = UsuarioEntity(
        id = "22.222.222-2",
        rut = "22.222.222-2",
        nombre = "Docente Original",
        correo = "docente@duoc.cl",
        contrasena = "123456",
        rol = "DOCENTE",
        cursoAsignado = "6.º básico A",
        asignaturaAsignada = "Matemáticas"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        SessionManager.cerrarSesion()
    }

    @Test
    fun `al iniciar edicion carga los datos del usuario`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.iniciarEdicion(usuarioEstudiante)

        val state = viewModel.uiState.value
        assertTrue(state.isEditing)
        assertEquals("Estudiante Original", state.nombre)
        assertEquals("estudiante@duoc.cl", state.correo)
        assertEquals("123456", state.contrasena)
        assertEquals("6.º básico A", state.cursoAsignado)
        assertEquals("", state.asignaturaAsignada)
    }

    @Test
    fun `al cancelar edicion restaura el estado de edicion`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.iniciarEdicion(usuarioEstudiante)
        viewModel.cancelarEdicion()

        val state = viewModel.uiState.value
        assertFalse(state.isEditing)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar nombre actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.onNombreChanged("Nuevo Nombre")

        val state = viewModel.uiState.value
        assertEquals("Nuevo Nombre", state.nombre)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar correo actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.onCorreoChanged("nuevo@duoc.cl")

        val state = viewModel.uiState.value
        assertEquals("nuevo@duoc.cl", state.correo)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar contrasena actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.onContrasenaChanged("654321")

        val state = viewModel.uiState.value
        assertEquals("654321", state.contrasena)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar curso actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.onCursoChanged("8.º básico A")

        val state = viewModel.uiState.value
        assertEquals("8.º básico A", state.cursoAsignado)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar asignatura actualiza el estado`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.onAsignaturaChanged("Lenguaje")

        val state = viewModel.uiState.value
        assertEquals("Lenguaje", state.asignaturaAsignada)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al guardar cambios con nombre vacio muestra error`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.iniciarEdicion(usuarioEstudiante)
        viewModel.onNombreChanged("   ")

        viewModel.guardarCambios(usuarioEstudiante)

        val state = viewModel.uiState.value
        assertEquals("El nombre no puede estar vacío", state.errorMessage)
    }

    @Test
    fun `al guardar cambios con correo invalido muestra error`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.iniciarEdicion(usuarioEstudiante)
        viewModel.onCorreoChanged("correo_invalido")

        viewModel.guardarCambios(usuarioEstudiante)

        val state = viewModel.uiState.value
        assertEquals("Ingrese un correo electrónico válido", state.errorMessage)
    }

    @Test
    fun `al guardar cambios con contrasena corta muestra error`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.iniciarEdicion(usuarioEstudiante)
        viewModel.onContrasenaChanged("123")

        viewModel.guardarCambios(usuarioEstudiante)

        val state = viewModel.uiState.value
        assertEquals("La contraseña debe tener al menos 6 caracteres", state.errorMessage)
    }

    @Test
    fun `al guardar cambios exitosamente actualiza repositorio y session manager`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.iniciarEdicion(usuarioEstudiante)
        viewModel.onNombreChanged("Estudiante Modificado")

        viewModel.guardarCambios(usuarioEstudiante)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isEditing)
        assertEquals("¡Información de perfil actualizada con éxito!", state.successMessage)

        coVerify {
            repository.actualizarUsuario(
                match {
                    it.nombre == "Estudiante Modificado" && it.id == usuarioEstudiante.id
                }
            )
        }
        assertEquals("Estudiante Modificado", SessionManager.usuarioActual.value?.nombre)
    }

    @Test
    fun `al guardar cambios como docente actualiza la asignatura`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.iniciarEdicion(usuarioDocente)
        viewModel.onAsignaturaChanged("Ciencias")

        viewModel.guardarCambios(usuarioDocente)
        advanceUntilIdle()

        coVerify {
            repository.actualizarUsuario(
                match {
                    it.asignaturaAsignada == "Ciencias" && it.id == usuarioDocente.id
                }
            )
        }
    }

    @Test
    fun `cuando ocurre excepcion al guardar muestra mensaje de error`() = runTest(testDispatcher) {
        coEvery { repository.actualizarUsuario(any()) } throws RuntimeException("Error en base de datos")

        val viewModel = PerfilViewModel(repository)
        viewModel.iniciarEdicion(usuarioEstudiante)

        viewModel.guardarCambios(usuarioEstudiante)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Error al actualizar perfil: Error en base de datos", state.errorMessage)
    }

    @Test
    fun `limpiarMensajeExito limpia el mensaje`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.iniciarEdicion(usuarioEstudiante)
        viewModel.guardarCambios(usuarioEstudiante)
        advanceUntilIdle()

        viewModel.limpiarMensajeExito()

        val state = viewModel.uiState.value
        assertNull(state.successMessage)
    }

    @Test
    fun `al iniciar edicion con usuario nulo no cambia estado`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.iniciarEdicion(null)

        val state = viewModel.uiState.value
        assertFalse(state.isEditing)
    }

    @Test
    fun `al guardar cambios con usuario nulo no realiza ninguna accion`() = runTest(testDispatcher) {
        val viewModel = PerfilViewModel(repository)
        viewModel.guardarCambios(null)

        val state = viewModel.uiState.value
        assertFalse(state.isEditing)
    }

    @Test
    fun `factory crea instancia de PerfilViewModel correctamente`() {
        val factory = PerfilViewModel.Factory(repository)
        val vm = factory.create(PerfilViewModel::class.java)
        assertNotNull(vm)
    }
}
