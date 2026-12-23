package com.example.config

/**
 * Control de acceso exclusivo de administrador para pruebas completas de Vitrina.
 * La validación real también se exige en las reglas de Firestore mediante email verificado.
 */
object VitrinaAdmin {
    const val ADMIN_EMAIL = "cristhiangbrl@gmail.com"

    fun isAdmin(email: String?, isEmailVerified: Boolean): Boolean {
        return isEmailVerified && email.equals(ADMIN_EMAIL, ignoreCase = true)
    }
}
