package domain;

import java.util.ArrayList;
import java.util.List;

public class Empresa {
    private Long id_empresa;
    private String nombre;
    private String nro_contacto;
    private String email;

    private List<Puesto> puestos = new ArrayList<>();

    public Empresa() {}
    public Empresa(Long id_empresa, String nombre) {
        this.id_empresa = id_empresa;
        this.nombre = nombre;
    }
    public Empresa(Long id, String nombre, String contacto, String email) {
        this(id, nombre);
        this.nro_contacto = contacto;
        this.email = email;
    }
    public String getNro_contacto() { return nro_contacto; }
    public String getEmail() { return email; }
    public Long getId_empresa() { return id_empresa; }
    public String getNombre() { return nombre; }
}
