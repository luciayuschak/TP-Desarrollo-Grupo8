package domain;


public class Ponderacion_respuesta {
    private Long id_ponderacion;
    private java.math.BigDecimal ponderacion;
    private Pregunta pregunta;
    private Item_respuesta item_respuesta;

    public Ponderacion_respuesta() {}

    public Ponderacion_respuesta(Item_respuesta item, Double ponderacion) {
        this.item_respuesta = item;
        this.ponderacion = ponderacion == null ? null : java.math.BigDecimal.valueOf(ponderacion);
    }

    public static Ponderacion_respuesta conValorExacto(Item_respuesta item, java.math.BigDecimal valor) {
        var respuesta = new Ponderacion_respuesta();
        respuesta.item_respuesta = item;
        respuesta.ponderacion = valor;
        return respuesta;
    }

    public java.math.BigDecimal getValorExacto() { return ponderacion; }
    public Double getPonderacion() { return ponderacion == null ? null : ponderacion.doubleValue(); }
    public Item_respuesta getItem_respuesta() { return item_respuesta; }
}
