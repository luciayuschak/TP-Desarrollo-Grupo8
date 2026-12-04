package domain;


public class Item_respuesta {
    private Long id_item_respuesta;
    private Integer orden_visualizacion;
    private String descripcion;

    public Item_respuesta() {}

    public Item_respuesta(Long id, Integer orden, String descripcion) {
        this.id_item_respuesta = id;
        this.orden_visualizacion = orden;
        this.descripcion = descripcion;
    }

    public Long getId_item_respuesta() { return id_item_respuesta; }
    public Integer getOrden_visualizacion() { return orden_visualizacion; }
    public String getDescripcion() { return descripcion; }
}
