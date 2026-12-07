package api;

import domain.Cuestionario;
import domain.Enum_estado_cuestionario;
import dto.EstadoCuestionarioDTO;
import gestores.GestorAutenticacion;
import gestores.GestorCuestionario;
import gestores.GestorPuesto;
import dao.DirectorioConsultores;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AutenticacionControladorTest {
    private MockMvc mvc;
    private DirectorioConsultores ldap;
    private GestorCuestionario cuestionarios;
    private GestorPuesto puestos;

    @RestController
    static class OperacionConsultor {
        @GetMapping("/api/prueba-consultor")
        String consultar() { return "ok"; }
    }

    @BeforeEach
    void preparar() {
        ldap = mock(DirectorioConsultores.class);
        cuestionarios = mock(GestorCuestionario.class);
        puestos = mock(GestorPuesto.class);
        mvc = MockMvcBuilders.standaloneSetup(new AutenticacionControlador(new GestorAutenticacion(ldap)),
                        new CuestionarioControlador(cuestionarios), new OperacionConsultor(), new PuestoControlador(puestos))
                .addInterceptors(new AutorizacionInterceptor()).build();
    }

    @Test
    void sinAutenticacionNoPuedeConsultar() throws Exception {
        mvc.perform(get("/api/prueba-consultor")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/puestos").contentType("application/json").content("{}")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/cuestionario/actual")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/autenticacion/sesion")).andExpect(status().isUnauthorized());
    }

    @Test
    void consultorAccedeAlMenuPeroNoAlCuestionarioYPuedeSalir() throws Exception {
        when(ldap.autenticar("CONSULTOR", "Demo2026!")).thenReturn(true);
        var respuesta = mvc.perform(post("/api/autenticacion/consultor").contentType("application/json")
                .content("{\"usuario\":\"consultor\",\"contrasena\":\"Demo2026!\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.perfil").value("CONSULTOR")).andReturn();
        var sesion = (MockHttpSession) respuesta.getRequest().getSession(false);
        assertNotNull(sesion);
        mvc.perform(get("/api/prueba-consultor").session(sesion)).andExpect(status().isOk());
        when(puestos.listarPuestos()).thenReturn(java.util.List.of());
        mvc.perform(get("/api/puestos").session(sesion)).andExpect(status().isOk());
        mvc.perform(get("/api/autenticacion/sesion").session(sesion)).andExpect(jsonPath("$.usuario").value("CONSULTOR"));
        mvc.perform(get("/api/cuestionario/actual").session(sesion)).andExpect(status().isForbidden());
        mvc.perform(post("/api/autenticacion/salir").session(sesion)).andExpect(status().isNoContent());
        assertTrue(sesion.isInvalid());
        mvc.perform(get("/api/prueba-consultor")).andExpect(status().isUnauthorized());
    }

    @Test
    void credencialesInvalidasNoCreanSesion() throws Exception {
        var resultado = mvc.perform(post("/api/autenticacion/consultor").contentType("application/json")
                .content("{\"usuario\":\"CONSULTOR\",\"contrasena\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").value("El usuario o la contraseña no son válidos"))
                .andReturn();
        assertNull(resultado.getRequest().getSession(false));
    }

    @Test
    void candidatoSoloAccedeASuCuestionarioSinVolverAAutenticar() throws Exception {
        var q = mock(Cuestionario.class);
        when(q.getId()).thenReturn(1L);
        when(q.getEstado_cuestionario()).thenReturn(Enum_estado_cuestionario.ACTIVO);
        when(q.getCantidad_accesos()).thenReturn(1);
        var estado = new EstadoCuestionarioDTO("ACTIVO", "Puesto", "Empresa", "Instrucciones", 1, 5,
                300L, null, "", "Nombre", "Apellido", "DNI", "40260026", 600, null);
        when(cuestionarios.autenticar(any())).thenReturn(q);
        when(cuestionarios.representar(q)).thenReturn(estado);
        when(cuestionarios.ver(1L, 1)).thenReturn(estado);
        var respuesta = mvc.perform(post("/api/cuestionario/autenticar").contentType("application/json")
                        .content("{\"tipoDocumento\":\"DNI\",\"documento\":\"40260026\",\"clave\":\"PRUEBA12\"}"))
                .andExpect(status().isOk()).andReturn();
        var sesion = (MockHttpSession) respuesta.getRequest().getSession(false);
        assertNotNull(sesion);
        mvc.perform(get("/api/autenticacion/sesion").session(sesion)).andExpect(jsonPath("$.perfil").value("CANDIDATO"));
        mvc.perform(get("/api/prueba-consultor").session(sesion)).andExpect(status().isForbidden());
        mvc.perform(post("/api/puestos").session(sesion).contentType("application/json").content("{}")).andExpect(status().isForbidden());
        verifyNoInteractions(puestos);
        mvc.perform(get("/api/cuestionario/actual").session(sesion)).andExpect(status().isOk());
        verify(cuestionarios, times(1)).autenticar(any());
        verify(cuestionarios).ver(1L, 1);
    }

    @Test
    void cuestionarioVencidoNoCreaSesionYConservaMensajeCu26() throws Exception {
        var q = mock(Cuestionario.class);
        when(q.getEstado_cuestionario()).thenReturn(Enum_estado_cuestionario.SIN_CONTESTAR);
        var estado = new EstadoCuestionarioDTO("SIN_CONTESTAR", "Puesto", "Empresa", "", 0, 5,
                null, null, "Venció el plazo para iniciar el cuestionario.", "Nombre", "Apellido", "DNI", "40260026", 600, null);
        when(cuestionarios.autenticar(any())).thenReturn(q);
        when(cuestionarios.representar(q)).thenReturn(estado);
        var respuesta = mvc.perform(post("/api/cuestionario/autenticar").contentType("application/json")
                        .content("{\"tipoDocumento\":\"DNI\",\"documento\":\"40260026\",\"clave\":\"PRUEBA12\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("SIN_CONTESTAR")).andReturn();
        assertNull(respuesta.getRequest().getSession(false));
    }

    @Test
    void rechazaOrigenAjeno() throws Exception {
        mvc.perform(post("/api/autenticacion/consultor").header("Origin", "https://otro.example")
                .contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(ldap);
    }
}
