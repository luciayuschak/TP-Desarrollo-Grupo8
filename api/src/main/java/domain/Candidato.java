package domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;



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
    public Candidato(Integer nro_candidato, Usuario usuario, LocalDate fechaDeNacimiento,
                     Character genero, String nacionalidad, String email, String escolaridad,
                     boolean eliminado) {
        this(nro_candidato, usuario);
        this.fecha_de_nacimiento = fechaDeNacimiento;
        this.genero = genero;
        this.nacionalidad = nacionalidad;
        this.email = email;
        this.escolaridad = escolaridad;
        this.eliminado = eliminado;
    }

    public Candidato(Integer nro, Usuario usuario, LocalDate fecha, Character genero, String nacionalidad,
                     String email, String escolaridad, boolean eliminado, String contacto) {
        this(nro, usuario, fecha, genero, nacionalidad, email, escolaridad, eliminado);
        this.contacto = contacto;
    }

    public String getContacto() { return contacto; }
    public LocalDate getFecha_de_nacimiento() { return fecha_de_nacimiento; }
    public Character getGenero() { return genero; }
    public String getNacionalidad() { return nacionalidad; }
    public String getEmail() { return email; }
    public String getEscolaridad() { return escolaridad; }
    public boolean isEliminado() { return eliminado; }

    public boolean mismosDatos(Candidato otro) {
        return Objects.equals(nro_candidato, otro.nro_candidato)
                && eliminado == otro.eliminado
                && Objects.equals(usuario.getNombre(), otro.usuario.getNombre())
                && Objects.equals(usuario.getApellido(), otro.usuario.getApellido())
                && Objects.equals(usuario.getDocumento(), otro.usuario.getDocumento())
                && usuario.getTipo_documento() == otro.usuario.getTipo_documento()
                && Objects.equals(fecha_de_nacimiento, otro.fecha_de_nacimiento)
                && Objects.equals(genero, otro.genero)
                && Objects.equals(nacionalidad, otro.nacionalidad)
                && Objects.equals(email, otro.email)
                && Objects.equals(escolaridad, otro.escolaridad);
    }

    public void agregarCuestionario(Cuestionario cuestionario) { cuestionarios.add(cuestionario); }
    public List<Cuestionario> getCuestionarios() { return List.copyOf(cuestionarios); }

    public Integer getNro_candidato() { return nro_candidato; }
    public Usuario getUsuario() { return usuario; }
}
