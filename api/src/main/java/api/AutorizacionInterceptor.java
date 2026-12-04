package api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import org.springframework.web.servlet.HandlerInterceptor;

public class AutorizacionInterceptor implements HandlerInterceptor {
    private static final Set<String> PUBLICAS = Set.of(
            "/api/autenticacion/consultor", "/api/autenticacion/sesion", "/api/autenticacion/salir",
            "/api/cuestionario/autenticar");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        response.setHeader("Cache-Control", "no-store");
        String metodo = request.getMethod();
        if ("OPTIONS".equals(metodo)) return true;
        String origen = request.getHeader("Origin");
        if (!Set.of("GET", "HEAD").contains(metodo) && origen != null && !"http://localhost:3000".equals(origen))
            return denegar(response, 403, "Origen no autorizado.");
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        if (PUBLICAS.contains(ruta)) return true;
        if (ruta.startsWith("/api/cuestionario/")) {
            if (SesionAutenticada.esCandidato(request)) return true;
            if (SesionAutenticada.consultor(request) != null) return denegar(response, 403, "Acceso reservado al candidato.");
            return denegar(response, 401, "Debés autenticarte para completar tu cuestionario.");
        }
        if (SesionAutenticada.consultor(request) != null) return true;
        if (SesionAutenticada.esCandidato(request)) return denegar(response, 403, "Acceso reservado al consultor.");
        return denegar(response, 401, "Debés autenticarte como consultor.");
    }

    private boolean denegar(HttpServletResponse response, int codigo, String mensaje) throws IOException {
        response.setStatus(codigo);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"error\":\"" + mensaje + "\"}");
        return false;
    }
}
