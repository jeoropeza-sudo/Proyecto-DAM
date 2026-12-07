package cl.duocuc.Induztek.model

import java.text.Normalizer

data class Rol(
    val idRol: Long,
    val codigo: String,
    val nombre: String
) {
    companion object {
        const val ID_TECNICO = 1L
        const val ID_INGENIERO = 2L
        const val ID_JEFE_TECNICO = 3L
        const val ID_CLIENTE = 4L

        const val CODIGO_TECNICO = "TECNICO"
        const val CODIGO_INGENIERO = "INGENIERO"
        const val CODIGO_JEFE_TECNICO = "JEFE_TECNICO"
        const val CODIGO_CLIENTE = "CLIENTE"

        fun codigoDesdeNombre(nombre: String): String {
            val rolNormalizado = Normalizer.normalize(nombre, Normalizer.Form.NFD)
                .replace(Regex("\\p{M}+"), "")
                .uppercase()
                .replace(Regex("[\\s-]+"), "_")

            return when {
                (rolNormalizado.contains("JEFE") || rolNormalizado.contains("JEFATURA")) &&
                    rolNormalizado.contains("TECN") ->
                    CODIGO_JEFE_TECNICO
                rolNormalizado.contains("INGEN") -> CODIGO_INGENIERO
                rolNormalizado.contains("TECN") -> CODIGO_TECNICO
                rolNormalizado.contains("CLIENT") -> CODIGO_CLIENTE
                else -> rolNormalizado
            }
        }
    }

}