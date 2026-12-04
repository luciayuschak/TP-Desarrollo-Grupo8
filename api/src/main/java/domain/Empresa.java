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
    public String getNombre() { return nombre; }
}
