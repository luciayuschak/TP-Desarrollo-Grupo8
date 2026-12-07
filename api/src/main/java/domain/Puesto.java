package domain;

import java.util.ArrayList;
import java.util.List;

public class Puesto {
    private Integer codigo;
    private String nombre;
    private String descripcion;
    private boolean eliminada;

    private Empresa empresa;
    private List<Caracteristica_puesto> caracteristicas = new ArrayList<>();
    private List<Evaluacion> evaluaciones = new ArrayList<>();

    public Puesto() {}
    public Puesto(Integer codigo, String nombre, Empresa empresa) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.empresa = empresa;
    }
    public Puesto(Integer codigo, String nombre, String descripcion, Empresa empresa) {
        this(codigo, nombre, empresa);
        this.descripcion = descripcion;
    }
    public Puesto(Integer codigo, String nombre, String descripcion, Empresa empresa, boolean eliminada) {
        this(codigo, nombre, descripcion, empresa);
        this.eliminada = eliminada;
    }
    public boolean isEliminada() { return eliminada; }
    public String getDescripcion() { return descripcion; }
    public void agregarCaracteristica(Caracteristica_puesto caracteristica) { caracteristicas.add(caracteristica); }
    public List<Caracteristica_puesto> getCaracteristicas() { return List.copyOf(caracteristicas); }
    public Integer getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public Empresa getEmpresa() { return empresa; }
}
