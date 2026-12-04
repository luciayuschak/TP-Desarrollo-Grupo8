package domain;

import java.util.ArrayList;
import java.util.List;


public class Evaluacion {
    private Long id_evaluacion;
    private String nombre;

    private Puesto puesto;
    private List<Candidato> candidatos = new ArrayList<>();

    public Evaluacion() {}
    public Evaluacion(Long id_evaluacion, String nombre) {
        this.id_evaluacion = id_evaluacion;
        this.nombre = nombre;
    }
    public Evaluacion(String nombre, Puesto puesto) {
        this.nombre = nombre;
        this.puesto = puesto;
    }
    public void setId_evaluacion(Long id) { this.id_evaluacion = id; }
    public Puesto getPuesto() { return puesto; }
    public void agregarCandidato(Candidato candidato) { candidatos.add(candidato); }
    public List<Candidato> getCandidatos() { return List.copyOf(candidatos); }

    public Long getId_evaluacion() { return id_evaluacion; }
    public String getNombre() { return nombre; }
}
