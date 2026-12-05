package cl.duoc.data

import cl.duoc.data.dao.BitacoraDao
import cl.duoc.data.dao.RegistroDao
import cl.duoc.data.dao.UsuarioDao
import cl.duoc.data.entity.BitacoraEntity
import cl.duoc.data.entity.RegistroEntity
import cl.duoc.data.entity.UsuarioEntity
import cl.duoc.data.remote.BitacoraApiService
import cl.duoc.data.remote.BitacoraCreateRequest
import cl.duoc.data.remote.BitacoraResponse
import cl.duoc.data.remote.LoginRequest
import cl.duoc.data.remote.RegistroCreateRequest
import cl.duoc.data.remote.RegistroResponse
import cl.duoc.data.remote.RegistroUpdateRequest
import cl.duoc.data.remote.RevisionRequest
import cl.duoc.data.remote.UsuarioCreateRequest
import cl.duoc.data.remote.UsuarioResponse
import cl.duoc.data.repository.AppRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.Response

class AppRepositoryTest {

    private val usuarioDao: UsuarioDao = mockk(relaxed = true)
    private val bitacoraDao: BitacoraDao = mockk(relaxed = true)
    private val registroDao: RegistroDao = mockk(relaxed = true)
    private val apiService: BitacoraApiService = mockk(relaxed = true)

    private val repository = AppRepository(usuarioDao, bitacoraDao, registroDao, apiService)

    @Test
    fun `sincronizarDesdeServidor cuando API responde exito inserta usuarios bitacoras y registros en DAOs`() = runTest {
        val uResp = listOf(
            UsuarioResponse(
                id = "11.111.111-1",
                rut = "11.111.111-1",
                nombre = "Profe",
                correo = "p@d.cl",
                rol = "DOCENTE",
                cursoAsignado = "6.º A",
                asignaturaAsignada = "Matemáticas"
            )
        )
        val bResp = listOf(
            BitacoraResponse(
                id = 10L,
                titulo = "Bitácora 1",
                descripcion = "Desc",
                fecha = "15/05/2026",
                curso = "6.º A",
                estado = "PUBLICADA",
                docenteId = "11.111.111-1"
            )
        )
        val rResp = listOf(
            RegistroResponse(
                id = 100L,
                bitacoraId = 10L,
                estudianteId = "22.222.222-2",
                observacion = "Obs",
                fotoUri = null,
                fecha = "15/05/2026",
                estado = "PENDIENTE",
                retroalimentacionDocente = null
            )
        )

        coEvery { apiService.listarUsuarios() } returns Response.success(uResp)
        coEvery { apiService.listarBitacoras() } returns Response.success(bResp)
        coEvery { apiService.listarRegistros() } returns Response.success(rResp)

        repository.sincronizarDesdeServidor()

        coVerify { usuarioDao.insertarUsuario(any()) }
        coVerify { bitacoraDao.insertar(any()) }
        coVerify { registroDao.insertar(any()) }
    }

    @Test
    fun `sincronizarDesdeServidor cuando ocurre excepcion captura el error`() = runTest {
        coEvery { apiService.listarUsuarios() } throws RuntimeException("Error de red")

        try {
            repository.sincronizarDesdeServidor()
        } catch (e: Exception) {
            fail("No debería lanzar excepción")
        }
    }

    @Test
    fun `login cuando backend responde exito inserta usuario en DAO y sincroniza`() = runTest {
        val uResp = UsuarioResponse(
            id = "11.111.111-1",
            rut = "11.111.111-1",
            nombre = "Docente",
            correo = "docente@duoc.cl",
            rol = "DOCENTE",
            cursoAsignado = null,
            asignaturaAsignada = null
        )
        coEvery { apiService.login(any()) } returns Response.success(uResp)
        coEvery { apiService.listarUsuarios() } returns Response.success(emptyList())
        coEvery { apiService.listarBitacoras() } returns Response.success(emptyList())
        coEvery { apiService.listarRegistros() } returns Response.success(emptyList())

        val usuario = repository.login("11.111.111-1", "123456")

        assertNotNull(usuario)
        assertEquals("11.111.111-1", usuario?.rut)
        coVerify { usuarioDao.insertarUsuario(any()) }
    }

    @Test
    fun `login cuando backend responde error 400 retorna null`() = runTest {
        val errorResponseBody = ResponseBody.create(null, "{\"message\":\"Credenciales incorrectas\"}")
        coEvery { apiService.login(any()) } returns Response.error(400, errorResponseBody)

        val usuario = repository.login("11.111.111-1", "badpass")

        assertNull(usuario)
    }

    @Test
    fun `login cuando ocurre fallo de red usa respaldo local de usuarioDao`() = runTest {
        val localUser = UsuarioEntity(
            id = "11.111.111-1",
            rut = "11.111.111-1",
            nombre = "Local User",
            correo = "local@duoc.cl",
            contrasena = "123456",
            rol = "DOCENTE",
            cursoAsignado = null,
            asignaturaAsignada = null
        )
        coEvery { apiService.login(any()) } throws RuntimeException("Network down")
        coEvery { usuarioDao.login("11.111.111-1", "123456") } returns localUser

        val usuario = repository.login("11.111.111-1", "123456")

        assertNotNull(usuario)
        assertEquals("Local User", usuario?.nombre)
    }

    @Test
    fun `obtenerUsuarioPorId consulta al usuarioDao`() = runTest {
        val user = UsuarioEntity("11.111.111-1", "11.111.111-1", "User", "u@d.cl", "pass", "ESTUDIANTE", null, null)
        coEvery { usuarioDao.obtenerPorId("11.111.111-1") } returns user

        val res = repository.obtenerUsuarioPorId("11.111.111-1")

        assertEquals(user, res)
    }

    @Test
    fun `obtenerTodosLosUsuarios retorna el flow de usuarioDao`() = runTest {
        val list = listOf(
            UsuarioEntity("1", "1", "U1", "u1@d.cl", "p", "ESTUDIANTE", null, null)
        )
        every { usuarioDao.obtenerTodos() } returns flowOf(list)

        val flow = repository.obtenerTodosLosUsuarios()

        flow.collect { assertEquals(1, it.size) }
    }

    @Test
    fun `insertarUsuario cuando API es exitosa inserta usuario en usuarioDao`() = runTest {
        val nuevo = UsuarioEntity("11", "11", "Juan", "j@d.cl", "123456", "ESTUDIANTE", "6.º A", null)
        val uResp = UsuarioResponse("11", "11", "Juan", "j@d.cl", "ESTUDIANTE", "6.º A", null)

        coEvery { apiService.registrarUsuario(any()) } returns Response.success(uResp)

        repository.insertarUsuario(nuevo)

        coVerify { usuarioDao.insertarUsuario(any()) }
    }

    @Test
    fun `insertarUsuario cuando API responde error lanza excepcion`() = runTest {
        val nuevo = UsuarioEntity("11", "11", "Juan", "j@d.cl", "123456", "ESTUDIANTE", "6.º A", null)
        val errorResponseBody = ResponseBody.create(null, "{\"message\":\"RUT duplicado\"}")
        coEvery { apiService.registrarUsuario(any()) } returns Response.error(400, errorResponseBody)

        try {
            repository.insertarUsuario(nuevo)
            fail("Debe lanzar excepcion")
        } catch (e: Exception) {
            assertNotNull(e.message)
        }
    }

    @Test
    fun `actualizarUsuario llama al usuarioDao`() = runTest {
        val u = UsuarioEntity("11", "11", "Juan", "j@d.cl", "123456", "ESTUDIANTE", "6.º A", null)

        repository.actualizarUsuario(u)

        coVerify { usuarioDao.actualizarUsuario(u) }
    }

    @Test
    fun `eliminarUsuario llama al usuarioDao`() = runTest {
        val u = UsuarioEntity("11", "11", "Juan", "j@d.cl", "123456", "ESTUDIANTE", "6.º A", null)

        repository.eliminarUsuario(u)

        coVerify { usuarioDao.eliminarUsuario(u) }
    }

    @Test
    fun `obtenerBitacorasPorDocente llama a bitacoraDao`() = runTest {
        every { bitacoraDao.obtenerPorDocente("doc-1") } returns flowOf(emptyList())

        repository.obtenerBitacorasPorDocente("doc-1").collect {
            assertEquals(0, it.size)
        }
    }

    @Test
    fun `obtenerBitacorasPorEstado llama a bitacoraDao`() = runTest {
        every { bitacoraDao.obtenerPorEstado("PUBLICADA") } returns flowOf(emptyList())

        repository.obtenerBitacorasPorEstado("PUBLICADA").collect {
            assertEquals(0, it.size)
        }
    }

    @Test
    fun `obtenerTodasLasBitacoras llama a bitacoraDao`() = runTest {
        every { bitacoraDao.obtenerTodas() } returns flowOf(emptyList())

        repository.obtenerTodasLasBitacoras().collect {
            assertEquals(0, it.size)
        }
    }

    @Test
    fun `obtenerBitacoraPorId llama a bitacoraDao`() = runTest {
        val b = BitacoraEntity(10L, "T", "D", "15/05/2026", "6.º A", "PUBLICADA", "doc-1")
        coEvery { bitacoraDao.obtenerPorId(10L) } returns b

        val res = repository.obtenerBitacoraPorId(10L)

        assertEquals(b, res)
    }

    @Test
    fun `actualizarEstadoBitacora cuando bitacora existe actualiza la bitacora con nuevo estado`() = runTest {
        val b = BitacoraEntity(10L, "T", "D", "15/05/2026", "6.º A", "PUBLICADA", "doc-1")
        val bResp = BitacoraResponse(10L, "T", "D", "15/05/2026", "6.º A", "CERRADA", "doc-1")
        coEvery { bitacoraDao.obtenerPorId(10L) } returns b
        coEvery { apiService.editarBitacora(eq(10L), any()) } returns Response.success(bResp)

        repository.actualizarEstadoBitacora(10L, "CERRADA")

        coVerify { bitacoraDao.actualizar(match { it.estado == "CERRADA" }) }
    }

    @Test
    fun `actualizarEstadoBitacora cuando bitacora no existe llama a actualizarEstado en bitacoraDao`() = runTest {
        coEvery { bitacoraDao.obtenerPorId(10L) } returns null

        repository.actualizarEstadoBitacora(10L, "CERRADA")

        coVerify { bitacoraDao.actualizarEstado(10L, "CERRADA") }
    }

    @Test
    fun `insertarBitacora cuando API es exitosa inserta en bitacoraDao y retorna ID`() = runTest {
        val b = BitacoraEntity(0L, "T", "D", "15/05/2026", "6.º A", "PUBLICADA", "doc-1")
        val bResp = BitacoraResponse(55L, "T", "D", "15/05/2026", "6.º A", "PUBLICADA", "doc-1")

        coEvery { apiService.crearBitacora(any()) } returns Response.success(bResp)

        val idGenerado = repository.insertarBitacora(b)

        assertEquals(55L, idGenerado)
        coVerify { bitacoraDao.insertar(match { it.id == 55L }) }
    }

    @Test
    fun `insertarBitacora cuando API falla lanza excepcion`() = runTest {
        val b = BitacoraEntity(0L, "T", "D", "15/05/2026", "6.º A", "PUBLICADA", "doc-1")
        val errorResponseBody = ResponseBody.create(null, "{\"message\":\"Error al crear bitácora\"}")
        coEvery { apiService.crearBitacora(any()) } returns Response.error(400, errorResponseBody)

        try {
            repository.insertarBitacora(b)
            fail("Debe lanzar excepcion")
        } catch (e: Exception) {
            assertNotNull(e.message)
        }
    }

    @Test
    fun `actualizarBitacora cuando API es exitosa actualiza en bitacoraDao`() = runTest {
        val b = BitacoraEntity(10L, "T", "D", "15/05/2026", "6.º A", "PUBLICADA", "doc-1")
        val bResp = BitacoraResponse(10L, "T", "D", "15/05/2026", "6.º A", "PUBLICADA", "doc-1")

        coEvery { apiService.editarBitacora(10L, any()) } returns Response.success(bResp)

        repository.actualizarBitacora(b)

        coVerify { bitacoraDao.actualizar(b) }
    }

    @Test
    fun `actualizarBitacora cuando API falla lanza excepcion`() = runTest {
        val b = BitacoraEntity(10L, "T", "D", "15/05/2026", "6.º A", "PUBLICADA", "doc-1")
        val errorResponseBody = ResponseBody.create(null, "{\"message\":\"Bitácora no encontrada\"}")
        coEvery { apiService.editarBitacora(10L, any()) } returns Response.error(404, errorResponseBody)

        try {
            repository.actualizarBitacora(b)
            fail("Debe lanzar excepcion")
        } catch (e: Exception) {
            assertNotNull(e.message)
        }
    }

    @Test
    fun `eliminarBitacora cuando API es exitosa elimina de bitacoraDao`() = runTest {
        val b = BitacoraEntity(10L, "T", "D", "15/05/2026", "6.º A", "PUBLICADA", "doc-1")
        coEvery { apiService.eliminarBitacora(10L, "doc-1") } returns Response.success(Unit)

        repository.eliminarBitacora(b)

        coVerify { bitacoraDao.eliminar(b) }
    }

    @Test
    fun `eliminarBitacora cuando API falla lanza excepcion`() = runTest {
        val b = BitacoraEntity(10L, "T", "D", "15/05/2026", "6.º A", "PUBLICADA", "doc-1")
        val errorResponseBody = ResponseBody.create(null, "{\"message\":\"No autorizado\"}")
        coEvery { apiService.eliminarBitacora(10L, "doc-1") } returns Response.error(403, errorResponseBody)

        try {
            repository.eliminarBitacora(b)
            fail("Debe lanzar excepcion")
        } catch (e: Exception) {
            assertNotNull(e.message)
        }
    }

    @Test
    fun `obtenerRegistrosPorEstudianteYBitacora llama a registroDao`() = runTest {
        every { registroDao.obtenerPorEstudianteYBitacora(10L, "est-1") } returns flowOf(emptyList())

        repository.obtenerRegistrosPorEstudianteYBitacora(10L, "est-1").collect {
            assertEquals(0, it.size)
        }
    }

    @Test
    fun `obtenerRegistrosPorBitacora llama a registroDao`() = runTest {
        every { registroDao.obtenerPorBitacora(10L) } returns flowOf(emptyList())

        repository.obtenerRegistrosPorBitacora(10L).collect {
            assertEquals(0, it.size)
        }
    }

    @Test
    fun `obtenerRegistrosPorEstudiante llama a registroDao`() = runTest {
        every { registroDao.obtenerPorEstudiante("est-1") } returns flowOf(emptyList())

        repository.obtenerRegistrosPorEstudiante("est-1").collect {
            assertEquals(0, it.size)
        }
    }

    @Test
    fun `obtenerTodosLosRegistros llama a registroDao`() = runTest {
        every { registroDao.obtenerTodos() } returns flowOf(emptyList())

        repository.obtenerTodosLosRegistros().collect {
            assertEquals(0, it.size)
        }
    }

    @Test
    fun `obtenerRegistroPorId llama a registroDao`() = runTest {
        val r = RegistroEntity(100L, 10L, "est-1", "Obs", null, "15/05/2026", "PENDIENTE")
        coEvery { registroDao.obtenerPorId(100L) } returns r

        val res = repository.obtenerRegistroPorId(100L)

        assertEquals(r, res)
    }

    @Test
    fun `insertarRegistro cuando API es exitosa inserta en registroDao y retorna ID`() = runTest {
        val r = RegistroEntity(0L, 10L, "est-1", "Obs", null, "15/05/2026", "PENDIENTE")
        val rResp = RegistroResponse(200L, 10L, "est-1", "Nombre", "Obs", null, "15/05/2026", "PENDIENTE", null)
        coEvery { apiService.crearRegistro(any()) } returns Response.success(rResp)

        val id = repository.insertarRegistro(r)

        assertEquals(200L, id)
        coVerify { registroDao.insertar(match { it.id == 200L }) }
    }

    @Test
    fun `insertarRegistro cuando API falla lanza excepcion`() = runTest {
        val r = RegistroEntity(0L, 10L, "est-1", "Obs", null, "15/05/2026", "PENDIENTE")
        val errorResponseBody = ResponseBody.create(null, "{\"message\":\"Bitácora cerrada\"}")
        coEvery { apiService.crearRegistro(any()) } returns Response.error(400, errorResponseBody)

        try {
            repository.insertarRegistro(r)
            fail("Debe lanzar excepcion")
        } catch (e: Exception) {
            assertNotNull(e.message)
        }
    }

    @Test
    fun `actualizarRegistro cuando API es exitosa actualiza en registroDao`() = runTest {
        val r = RegistroEntity(200L, 10L, "est-1", "Obs editada", null, "15/05/2026", "PENDIENTE")
        val rResp = RegistroResponse(200L, 10L, "est-1", "Nombre", "Obs editada", null, "15/05/2026", "PENDIENTE", null)
        coEvery { apiService.editarRegistroEstudiante(200L, any()) } returns Response.success(rResp)

        repository.actualizarRegistro(r)

        coVerify { registroDao.actualizar(r) }
    }

    @Test
    fun `actualizarRegistro cuando API falla lanza excepcion`() = runTest {
        val r = RegistroEntity(200L, 10L, "est-1", "Obs editada", null, "15/05/2026", "PENDIENTE")
        val errorResponseBody = ResponseBody.create(null, "{\"message\":\"No se puede editar\"}")
        coEvery { apiService.editarRegistroEstudiante(200L, any()) } returns Response.error(400, errorResponseBody)

        try {
            repository.actualizarRegistro(r)
            fail("Debe lanzar excepcion")
        } catch (e: Exception) {
            assertNotNull(e.message)
        }
    }

    @Test
    fun `actualizarRetroalimentacionYEstadoRegistro cuando API es exitosa actualiza en registroDao`() = runTest {
        val r = RegistroEntity(200L, 10L, "est-1", "Obs", null, "15/05/2026", "PENDIENTE")
        val b = BitacoraEntity(10L, "T", "D", "15/05/2026", "6.º A", "PUBLICADA", "doc-1")
        val rResp = RegistroResponse(200L, 10L, "est-1", "Nombre", "Obs", null, "15/05/2026", "REVISADO", "Bien")

        coEvery { registroDao.obtenerPorId(200L) } returns r
        coEvery { bitacoraDao.obtenerPorId(10L) } returns b
        coEvery { apiService.revisarRegistro(200L, any()) } returns Response.success(rResp)

        repository.actualizarRetroalimentacionYEstadoRegistro(200L, "REVISADO", "Bien")

        coVerify { registroDao.actualizarRetroalimentacionYEstado(200L, "REVISADO", "Bien") }
    }

    @Test
    fun `actualizarRetroalimentacionYEstadoRegistro cuando API falla lanza excepcion`() = runTest {
        val r = RegistroEntity(200L, 10L, "est-1", "Obs", null, "15/05/2026", "PENDIENTE")
        val errorResponseBody = ResponseBody.create(null, "{\"message\":\"Error en revision\"}")
        coEvery { registroDao.obtenerPorId(200L) } returns r
        coEvery { bitacoraDao.obtenerPorId(10L) } returns null
        coEvery { apiService.revisarRegistro(200L, any()) } returns Response.error(400, errorResponseBody)

        try {
            repository.actualizarRetroalimentacionYEstadoRegistro(200L, "REVISADO", "Bien")
            fail("Debe lanzar excepcion")
        } catch (e: Exception) {
            assertNotNull(e.message)
        }
    }

    @Test
    fun `eliminarRegistro cuando API es exitosa elimina de registroDao`() = runTest {
        val r = RegistroEntity(200L, 10L, "est-1", "Obs", null, "15/05/2026", "PENDIENTE")
        coEvery { apiService.eliminarRegistro(200L, "est-1") } returns Response.success(Unit)

        repository.eliminarRegistro(r)

        coVerify { registroDao.eliminar(r) }
    }

    @Test
    fun `eliminarRegistro cuando API falla lanza excepcion`() = runTest {
        val r = RegistroEntity(200L, 10L, "est-1", "Obs", null, "15/05/2026", "PENDIENTE")
        val errorResponseBody = ResponseBody.create(null, "{\"message\":\"Error al eliminar\"}")
        coEvery { apiService.eliminarRegistro(200L, "est-1") } returns Response.error(400, errorResponseBody)

        try {
            repository.eliminarRegistro(r)
            fail("Debe lanzar excepcion")
        } catch (e: Exception) {
            assertNotNull(e.message)
        }
    }
}
