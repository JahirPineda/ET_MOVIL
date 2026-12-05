package cl.duoc.viewmodel

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import cl.duoc.data.entity.UsuarioEntity
import cl.duoc.data.repository.AppRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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
class LoginViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: AppRepository = mockk(relaxed = true)
    private val application: Application = mockk(relaxed = true)
    private val sharedPreferences: SharedPreferences = mockk(relaxed = true)
    private val editor: SharedPreferences.Editor = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { application.getSharedPreferences("bitacora_prefs", Context.MODE_PRIVATE) } returns sharedPreferences
        every { sharedPreferences.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.putBoolean(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `al cambiar rut actualiza el estado y limpia errores`() = runTest(testDispatcher) {
        val viewModel = LoginViewModel(application, repository)

        viewModel.onRutChanged("11.111.111-1")

        val state = viewModel.uiState.value
        assertEquals("11.111.111-1", state.rut)
        assertNull(state.rutError)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar contrasena actualiza el estado y limpia errores`() = runTest(testDispatcher) {
        val viewModel = LoginViewModel(application, repository)

        viewModel.onContrasenaChanged("123456")

        val state = viewModel.uiState.value
        assertEquals("123456", state.contrasena)
        assertNull(state.contrasenaError)
        assertNull(state.errorMessage)
    }

    @Test
    fun `al cambiar recordarUsuario actualiza la casilla`() = runTest(testDispatcher) {
        val viewModel = LoginViewModel(application, repository)

        viewModel.onRecordarUsuarioChanged(true)

        val state = viewModel.uiState.value
        assertTrue(state.recordarUsuario)
    }

    @Test
    fun `cuando los campos estan vacios al hacer login asigna errores`() = runTest(testDispatcher) {
        val viewModel = LoginViewModel(application, repository)

        viewModel.login {}

        val state = viewModel.uiState.value
        assertEquals("El RUT o correo es obligatorio", state.rutError)
        assertEquals("La contraseña es obligatoria", state.contrasenaError)
    }

    @Test
    fun `cuando el rut o correo es invalido asigna error de formato`() = runTest(testDispatcher) {
        val viewModel = LoginViewModel(application, repository)
        viewModel.onRutChanged("ab")
        viewModel.onContrasenaChanged("123456")

        viewModel.login {}

        val state = viewModel.uiState.value
        assertEquals("Ingrese un RUT o correo electrónico válido", state.rutError)
    }

    @Test
    fun `cuando la contrasena es corta asigna error de contrasena`() = runTest(testDispatcher) {
        val viewModel = LoginViewModel(application, repository)
        viewModel.onRutChanged("11.111.111-1")
        viewModel.onContrasenaChanged("12345")

        viewModel.login {}

        val state = viewModel.uiState.value
        assertEquals("La contraseña debe tener al menos 6 caracteres", state.contrasenaError)
    }

    @Test
    fun `cuando las credenciales son correctas actualiza estado a exitoso y navega`() = runTest(testDispatcher) {
        val usuario = UsuarioEntity(
            id = "11.111.111-1",
            rut = "11.111.111-1",
            nombre = "Docente Prueba",
            correo = "docente@duoc.cl",
            contrasena = "123456",
            rol = "DOCENTE",
            cursoAsignado = null,
            asignaturaAsignada = null
        )
        coEvery { repository.login("11.111.111-1", "123456") } returns usuario

        var navegacionRol: String? = null
        val viewModel = LoginViewModel(application, repository)
        viewModel.onRutChanged("11.111.111-1")
        viewModel.onContrasenaChanged("123456")

        viewModel.login { rol -> navegacionRol = rol }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(usuario, state.usuarioLogueado)
        assertEquals("DOCENTE", navegacionRol)
    }

    @Test
    fun `cuando las credenciales son activas guarda rut en SharedPreferences`() = runTest(testDispatcher) {
        val usuario = UsuarioEntity(
            id = "11.111.111-1",
            rut = "11.111.111-1",
            nombre = "Docente",
            correo = "docente@duoc.cl",
            contrasena = "123456",
            rol = "DOCENTE",
            cursoAsignado = "6.º básico A",
            asignaturaAsignada = "Matemáticas"
        )
        coEvery { repository.login("11.111.111-1", "123456") } returns usuario

        val viewModel = LoginViewModel(application, repository)
        viewModel.onRutChanged("11.111.111-1")
        viewModel.onContrasenaChanged("123456")
        viewModel.onRecordarUsuarioChanged(true)

        viewModel.login {}
        advanceUntilIdle()

        verify { editor.putString("saved_rut", "11.111.111-1") }
        verify { editor.putBoolean("remember_user", true) }
    }

    @Test
    fun `cuando el usuario desactiva recordarUsuario borra rut de SharedPreferences`() = runTest(testDispatcher) {
        val usuario = UsuarioEntity(
            id = "11.111.111-1",
            rut = "11.111.111-1",
            nombre = "Docente",
            correo = "docente@duoc.cl",
            contrasena = "123456",
            rol = "DOCENTE",
            cursoAsignado = null,
            asignaturaAsignada = null
        )
        coEvery { repository.login("11.111.111-1", "123456") } returns usuario

        val viewModel = LoginViewModel(application, repository)
        viewModel.onRutChanged("11.111.111-1")
        viewModel.onContrasenaChanged("123456")
        viewModel.onRecordarUsuarioChanged(false)

        viewModel.login {}
        advanceUntilIdle()

        verify { editor.remove("saved_rut") }
        verify { editor.putBoolean("remember_user", false) }
    }

    @Test
    fun `cuando las credenciales son incorrectas muestra mensaje de error`() = runTest(testDispatcher) {
        coEvery { repository.login("11.111.111-1", "123456") } returns null

        val viewModel = LoginViewModel(application, repository)
        viewModel.onRutChanged("11.111.111-1")
        viewModel.onContrasenaChanged("123456")

        viewModel.login {}
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Credenciales incorrectas o usuario no encontrado", state.errorMessage)
    }

    @Test
    fun `cuando ocurre una excepcion en login captura y muestra el error`() = runTest(testDispatcher) {
        coEvery { repository.login(any(), any()) } throws RuntimeException("Error de conexion")

        val viewModel = LoginViewModel(application, repository)
        viewModel.onRutChanged("11.111.111-1")
        viewModel.onContrasenaChanged("123456")

        viewModel.login {}
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Error al iniciar sesión: Error de conexion", state.errorMessage)
    }

    @Test
    fun `al iniciar recupera rut guardado si recordarUsuario estaba activo`() = runTest(testDispatcher) {
        every { sharedPreferences.getString("saved_rut", "") } returns "22.222.222-2"
        every { sharedPreferences.getBoolean("remember_user", false) } returns true

        val viewModel = LoginViewModel(application, repository)

        val state = viewModel.uiState.value
        assertEquals("22.222.222-2", state.rut)
        assertTrue(state.recordarUsuario)
    }

    @Test
    fun `factory crea instancia de LoginViewModel correctamente`() {
        val factory = LoginViewModel.Factory(application, repository)
        val vm = factory.create(LoginViewModel::class.java)
        assertNotNull(vm)
    }
}
