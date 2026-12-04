package domain;

import java.util.ArrayList;
import java.util.List;

public class Puesto {
    private Integer codigo;
    private String nombre;
    private String descripcion;

    private Empresa empresa;
    private List<Caracteristica_puesto> caracteristicas = new ArrayList<>();
    private List<Evaluacion> evaluaciones = new ArrayList<>();

    public Puesto() {}
    public Puesto(Integer codigo, String nombre, Empresa empresa) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.empresa = empresa;
    }
    public Integer getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public Empresa getEmpresa() { return empresa; }
}
