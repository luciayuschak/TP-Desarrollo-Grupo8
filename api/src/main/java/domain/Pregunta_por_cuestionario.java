package domain;


public class Pregunta_por_cuestionario {
    private Long id_pregunta_cuestionario;
    private Integer orden_en_bloque;
    private boolean completa = false;
    private Bloque_cuestionario bloque_cuestionario;
    private Pregunta pregunta;
    private Item_respuesta respuesta_seleccionada;
    private Double ponderacion_obtenida;

    public Pregunta_por_cuestionario() {}
    public Pregunta_por_cuestionario(Bloque_cuestionario bloque, Pregunta pregunta, int orden) {
        this.bloque_cuestionario = bloque;
        this.pregunta = pregunta;
        this.orden_en_bloque = orden;
    }
    public Pregunta_por_cuestionario(Long id, Bloque_cuestionario bloque, Pregunta pregunta,
                                      int orden, boolean completa) {
        this.id_pregunta_cuestionario = id;
        this.bloque_cuestionario = bloque;
        this.pregunta = pregunta;
        this.orden_en_bloque = orden;
        this.completa = completa;
    }
    public Pregunta_por_cuestionario(Long id, Bloque_cuestionario bloque, Pregunta pregunta,
                                      int orden, boolean completa, Long idItem, Double ponderacion) {
        this(id, bloque, pregunta, orden, completa);
        if (idItem != null) this.respuesta_seleccionada = new Item_respuesta(idItem, 0, "");
        this.ponderacion_obtenida = ponderacion;
    }
    public void guardarBorrador(Item_respuesta respuesta, Double ponderacion) {
        if (completa) throw new IllegalStateException("No se permite editar un bloque completo.");
        this.respuesta_seleccionada = respuesta;
        this.ponderacion_obtenida = ponderacion;
    }
    public void responder(Item_respuesta respuesta, Double ponderacion) {
        if (completa) throw new IllegalStateException("Esta pregunta ya fue respondida.");
        this.respuesta_seleccionada = respuesta;
        this.ponderacion_obtenida = ponderacion;
        this.completa = true;
    }
    public Long getId_pregunta_cuestionario() { return id_pregunta_cuestionario; }
    public boolean isCompleta() { return completa; }
    public Item_respuesta getRespuesta_seleccionada() { return respuesta_seleccionada; }
    public Double getPonderacion_obtenida() { return ponderacion_obtenida; }
    public Integer getOrden_en_bloque() { return orden_en_bloque; }
    public Pregunta getPregunta() { return pregunta; }
    public Bloque_cuestionario getBloque_cuestionario() { return bloque_cuestionario; }
}
