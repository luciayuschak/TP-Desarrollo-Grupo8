package domain;


public class Ponderacion_respuesta {
    private Long id_ponderacion;
    private Double ponderacion;
    private Pregunta pregunta;
    private Item_respuesta item_respuesta;

    public Ponderacion_respuesta() {}

    public Ponderacion_respuesta(Item_respuesta item, Double ponderacion) {
        this.item_respuesta = item;
        this.ponderacion = ponderacion;
    }

    public Double getPonderacion() { return ponderacion; }
    public Item_respuesta getItem_respuesta() { return item_respuesta; }
}
