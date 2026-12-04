package api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

final class SesionAutenticada {
    static final String CONSULTOR = "cu01_usuario_consultor";
    static final String CUESTIONARIO = "cu26_id_cuestionario";
    static final String ACCESO = "cu26_numero_acceso";

    private SesionAutenticada() {}

    static String consultor(HttpServletRequest request) {
        HttpSession sesion = request.getSession(false);
        return sesion != null && sesion.getAttribute(CONSULTOR) instanceof String usuario ? usuario : null;
    }

    static boolean esCandidato(HttpServletRequest request) {
        HttpSession sesion = request.getSession(false);
        return sesion != null && sesion.getAttribute(CUESTIONARIO) instanceof Long
                && sesion.getAttribute(ACCESO) instanceof Integer;
    }

    static void cerrar(HttpServletRequest request) {
        HttpSession sesion = request.getSession(false);
        if (sesion != null) sesion.invalidate();
    }
}
