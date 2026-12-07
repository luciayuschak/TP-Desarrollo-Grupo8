package domain;

import java.util.ArrayList;
import java.util.List;


public class Tipo_respuesta {
    private Long id_tipo_respuesta;
    private String nombre;
    private String descripcion;
    private List<Item_respuesta> items = new ArrayList<>();

    public Tipo_respuesta() {}

    public Tipo_respuesta(Long id, String nombre, List<Item_respuesta> items) {
        this(id, nombre, null, items);
    }

    public Tipo_respuesta(Long id, String nombre, String descripcion, List<Item_respuesta> items) {
        this.id_tipo_respuesta = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.items = new ArrayList<>(items);
    }

    public Long getId_tipo_respuesta() { return id_tipo_respuesta; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public List<Item_respuesta> getItems() { return List.copyOf(items); }
}
