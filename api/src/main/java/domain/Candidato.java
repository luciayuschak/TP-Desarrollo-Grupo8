package domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;



public class Candidato {
    private Integer nro_candidato;
    private String contacto;
    private LocalDate fecha_de_nacimiento;
    private Character genero;
    private String nacionalidad;
    private String email;
    private String escolaridad;
    private boolean eliminado = false;

    private Usuario usuario;
    private List<Cuestionario> cuestionarios = new ArrayList<>();

    public Candidato() {}
    public Candidato(Integer nro_candidato, Usuario usuario) {
        this.nro_candidato = nro_candidato;
        this.usuario = usuario;
    }
    public void agregarCuestionario(Cuestionario cuestionario) { cuestionarios.add(cuestionario); }
    public List<Cuestionario> getCuestionarios() { return List.copyOf(cuestionarios); }

    public Integer getNro_candidato() { return nro_candidato; }
    public Usuario getUsuario() { return usuario; }
}
