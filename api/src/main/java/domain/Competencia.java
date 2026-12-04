package domain;

import java.util.ArrayList;
import java.util.List;

public abstract class Competencia {
    private Long id_competencia;
    private String nombre;
    private String descripcion;


    protected Competencia() {}

    public Competencia(Long id_competencia, String nombre) {
        this.id_competencia = id_competencia;
        this.nombre = nombre;
    }
    public Long getId_competencia() { return id_competencia; }
    public String getNombre() { return nombre; }

    private List<Factor> factores = new ArrayList<>();
}
