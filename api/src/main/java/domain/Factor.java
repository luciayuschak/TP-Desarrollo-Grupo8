package domain;

import java.util.ArrayList;
import java.util.List;

public class Factor {
    private Long id_factor;
    private String nombre;
    private String descripcion;

    private Competencia competencia;

    public Factor() {}
    public Factor(Long id_factor, String nombre, Competencia competencia) {
        this.id_factor = id_factor;
        this.nombre = nombre;
        this.competencia = competencia;
    }
    public Long getId_factor() { return id_factor; }
    public String getNombre() { return nombre; }
    public Competencia getCompetencia() { return competencia; }

    private List<Pregunta> preguntas = new ArrayList<>();
}
