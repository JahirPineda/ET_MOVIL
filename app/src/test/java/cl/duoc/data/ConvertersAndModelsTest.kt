package cl.duoc.data

import cl.duoc.data.entity.UsuarioEntity
import cl.duoc.data.remote.BitacoraCreateRequest
import cl.duoc.data.remote.BitacoraResponse
import cl.duoc.data.remote.LoginRequest
import cl.duoc.data.remote.RegistroCreateRequest
import cl.duoc.data.remote.RegistroResponse
import cl.duoc.data.remote.RegistroUpdateRequest
import cl.duoc.data.remote.RevisionRequest
import cl.duoc.data.remote.UsuarioCreateRequest
import cl.duoc.data.remote.UsuarioResponse
import cl.duoc.model.Bitacora
import cl.duoc.model.EstudianteSeguimiento
import cl.duoc.model.Recordatorio
import cl.duoc.model.Registro
import cl.duoc.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConvertersAndModelsTest {

    private val converters = Converters()

    // ==========================================
    // Tests de Converters
    // ==========================================

    @Test
    fun `Converters fromStringList convierte lista de texto a JSON`() {
        val lista = listOf("Elemento 1", "Elemento 2")
        val json = converters.fromStringList(lista)
        assertTrue(json.contains("Elemento 1"))
        assertTrue(json.contains("Elemento 2"))
    }

    @Test
    fun `Converters fromStringList con lista nula retorna JSON vacio`() {
        val json = converters.fromStringList(null)
        assertEquals("[]", json)
    }

    @Test
    fun `Converters toStringList convierte JSON a lista de texto`() {
        val json = "[\"Valor 1\",\"Valor 2\"]"
        val lista = converters.toStringList(json)
        assertEquals(2, lista.size)
        assertEquals("Valor 1", lista[0])
        assertEquals("Valor 2", lista[1])
    }

    @Test
    fun `Converters toStringList con JSON nulo o en blanco retorna lista vacia`() {
        assertTrue(converters.toStringList(null).isEmpty())
        assertTrue(converters.toStringList("").isEmpty())
        assertTrue(converters.toStringList("   ").isEmpty())
    }

    // ==========================================
    // Tests de SessionManager
    // ==========================================

    @Test
    fun `SessionManager iniciarSesion actualiza el usuario actual`() {
        val usuario = UsuarioEntity(
            id = "11.111.111-1",
            rut = "11.111.111-1",
            nombre = "Juan",
            correo = "j@d.cl",
            contrasena = "123456",
            rol = "ESTUDIANTE",
            cursoAsignado = null,
            asignaturaAsignada = null
        )
        SessionManager.iniciarSesion(usuario)
        assertEquals(usuario, SessionManager.usuarioActual.value)
    }

    @Test
    fun `SessionManager cerrarSesion deja el usuario actual en nulo`() {
        val usuario = UsuarioEntity("1", "1", "U", "u@d.cl", "p", "ESTUDIANTE", null, null)
        SessionManager.iniciarSesion(usuario)
        SessionManager.cerrarSesion()
        assertNull(SessionManager.usuarioActual.value)
    }

    // ==========================================
    // Tests de Screen (Rutas de Navegación)
    // ==========================================

    @Test
    fun `Screen Login tiene ruta login`() {
        assertEquals("login", Screen.Login.route)
    }

    @Test
    fun `Screen Register tiene ruta register`() {
        assertEquals("register", Screen.Register.route)
    }

    @Test
    fun `Screen DocenteDashboard y EstudianteDashboard tienen rutas correctas`() {
        assertEquals("docente_dashboard", Screen.DocenteDashboard.route)
        assertEquals("estudiante_dashboard", Screen.EstudianteDashboard.route)
    }

    @Test
    fun `Screen ListaBitacoras createRoute genera la ruta esperada`() {
        assertEquals("lista_bitacoras/DOCENTE", Screen.ListaBitacoras.createRoute("DOCENTE"))
    }

    @Test
    fun `Screen CrearBitacora createRoute genera rutas con y sin ID`() {
        assertEquals("crear_bitacora", Screen.CrearBitacora.createRoute(null))
        assertEquals("crear_bitacora?bitacoraId=10", Screen.CrearBitacora.createRoute(10L))
    }

    @Test
    fun `Screen DetalleBitacora createRoute genera la ruta con ID y rol`() {
        assertEquals("detalle_bitacora/5/DOCENTE", Screen.DetalleBitacora.createRoute("5", "DOCENTE"))
    }

    @Test
    fun `Screen Registro createRoute genera rutas con y sin registroId`() {
        assertEquals("registro/10", Screen.Registro.createRoute(10L, null))
        assertEquals("registro/10?registroId=5", Screen.Registro.createRoute(10L, 5L))
    }

    @Test
    fun `Screen RevisionDocente y DetalleRegistroDocente createRoute generan rutas correctas`() {
        assertEquals("revision_docente/10", Screen.RevisionDocente.createRoute("10"))
        assertEquals("detalle_registro_docente/50", Screen.DetalleRegistroDocente.createRoute("50"))
    }

    @Test
    fun `Screen Perfil createRoute genera la ruta con rol`() {
        assertEquals("perfil/ESTUDIANTE", Screen.Perfil.createRoute("ESTUDIANTE"))
    }

    @Test
    fun `Screen HistorialRegistros Seguimiento HistorialBitacoras Recordatorios tienen rutas correctas`() {
        assertEquals("historial_registros", Screen.HistorialRegistros.route)
        assertEquals("seguimiento", Screen.Seguimiento.route)
        assertEquals("historial_bitacoras", Screen.HistorialBitacoras.route)
        assertEquals("recordatorios", Screen.Recordatorios.route)
    }

    // ==========================================
    // Tests de Models.kt
    // ==========================================

    @Test
    fun `Bitacora model inicializa valores por defecto correctamente`() {
        val b = Bitacora(
            id = "b-1",
            titulo = "Título",
            asignatura = "Matemáticas",
            curso = "6.º A",
            mes = "Mayo"
        )
        assertEquals("2026", b.anio)
        assertEquals("Publicada", b.estado)
        assertEquals("María González", b.docente)
        assertTrue(b.preguntasOrientadoras.isEmpty())
    }

    @Test
    fun `Registro model inicializa valores por defecto correctamente`() {
        val r = Registro(
            id = "r-1",
            bitacoraId = "b-1",
            bitacoraTitulo = "Título",
            estudiante = "Juan",
            curso = "6.º A",
            asignatura = "Matemáticas",
            fecha = "15/05/2026",
            contenidos = "Contenido",
            actividades = "Actividades",
            aprendizajes = "Aprendizajes",
            dificultades = "Ninguna"
        )
        assertEquals("Pendiente", r.estado)
        assertEquals("", r.comentarioDocente)
        assertTrue(r.evidencias.isEmpty())
    }

    @Test
    fun `EstudianteSeguimiento model almacena datos correctamente`() {
        val es = EstudianteSeguimiento("Juan", "6.º A", 3, true)
        assertEquals("Juan", es.nombre)
        assertEquals("6.º A", es.curso)
        assertEquals(3, es.registros)
        assertTrue(es.participo)
    }

    @Test
    fun `Recordatorio model almacena datos correctamente`() {
        val rec = Recordatorio("1", "Tarea", "15/05/2026", "Pendiente entregas", false)
        assertEquals("1", rec.id)
        assertEquals("Tarea", rec.titulo)
        assertFalse(rec.completado)
    }

    // ==========================================
    // Tests de ApiModels.kt
    // ==========================================

    @Test
    fun `ApiModels LoginRequest y UsuarioCreateRequest instancian correctamente`() {
        val loginReq = LoginRequest("11.111.111-1", "123456")
        assertEquals("11.111.111-1", loginReq.rut)
        assertEquals("123456", loginReq.contrasena)

        val createReq = UsuarioCreateRequest("11", "Juan", "j@d.cl", "123", "ESTUDIANTE", "6.º A", null)
        assertEquals("11", createReq.rut)
        assertEquals("ESTUDIANTE", createReq.rol)
    }

    @Test
    fun `ApiModels UsuarioResponse y BitacoraCreateRequest instancian correctamente`() {
        val uResp = UsuarioResponse("11", "11", "Juan", "j@d.cl", "ESTUDIANTE", "6.º A", null, "token123")
        assertEquals("token123", uResp.token)

        val bCreate = BitacoraCreateRequest("T", "D", "15/05/2026", "6.º A", "PUBLICADA", "doc-1")
        assertEquals("PUBLICADA", bCreate.estado)
    }

    @Test
    fun `ApiModels BitacoraResponse y RegistroCreateRequest instancian correctamente`() {
        val bResp = BitacoraResponse(1L, "T", "D", "15/05/2026", "6.º A", "PUBLICADA", "doc-1", "Profe")
        assertEquals("Profe", bResp.docenteNombre)

        val rCreate = RegistroCreateRequest(1L, "est-1", "Obs", "foto", "15/05/2026")
        assertEquals("foto", rCreate.fotoUri)
    }

    @Test
    fun `ApiModels RegistroUpdateRequest RevisionRequest y RegistroResponse instancian correctamente`() {
        val rUpdate = RegistroUpdateRequest("est-1", "Obs", null)
        assertNull(rUpdate.fotoUri)

        val rev = RevisionRequest("doc-1", "REVISADO", "Excelente")
        assertEquals("REVISADO", rev.estado)

        val rResp = RegistroResponse(1L, 10L, "est-1", "Estudiante", "Obs", null, "15/05/2026", "REVISADO", "Excelente")
        assertNotNull(rResp)
        assertEquals("Excelente", rResp.retroalimentacionDocente)
    }
}
