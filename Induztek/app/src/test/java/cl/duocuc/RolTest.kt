package cl.duocuc

import cl.duocuc.Induztek.model.Rol
import org.junit.Assert.assertEquals
import org.junit.Test

class RolTest {

    @Test
    fun normalizaNombresDeRolesConAcentos() {
        assertEquals(Rol.CODIGO_TECNICO, Rol.codigoDesdeNombre("Técnico"))
        assertEquals(Rol.CODIGO_JEFE_TECNICO, Rol.codigoDesdeNombre("Jefatura Técnica"))
        assertEquals(Rol.CODIGO_INGENIERO, Rol.codigoDesdeNombre("Ingeniería"))
        assertEquals(Rol.CODIGO_CLIENTE, Rol.codigoDesdeNombre("Cliente"))
    }

    @Test
    fun conservaCodigosDeRolYaNormalizados() {
        assertEquals(Rol.CODIGO_TECNICO, Rol.codigoDesdeNombre("TECNICO"))
        assertEquals(Rol.CODIGO_JEFE_TECNICO, Rol.codigoDesdeNombre("JEFE_TECNICO"))
    }
}
