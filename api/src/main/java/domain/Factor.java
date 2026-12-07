package domain;

import java.util.ArrayList;
import java.util.List;

public class Factor {
    private Long id_factor;
    private String nombre;
    private String descripcion;
    private Integer nro_orden;
    private Competencia competencia;
    private List<Pregunta> preguntas = new ArrayList<>();

    public Factor() {}
    public Factor(Long id_factor, String nombre, Competencia competencia) {
        this.id_factor = id_factor;
        this.nombre = nombre;
        this.competencia = competencia;
    }
    public Factor(Long id_factor, String nombre, String descripcion, Competencia competencia, Integer nro_orden) {
        this(id_factor, nombre, competencia);
        this.descripcion = descripcion;
        this.nro_orden = nro_orden;
    }
    public Long getId_factor() { return id_factor; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public Integer getNro_orden() { return nro_orden; }
    public Competencia getCompetencia() { return competencia; }
}
