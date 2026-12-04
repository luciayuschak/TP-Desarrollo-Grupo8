package domain;

import java.util.ArrayList;
import java.util.List;

public class Pregunta {
    private Long id_pregunta;
    private String nombrePregunta;
    private String pregunta;
    private String descripcion;
    private boolean eliminada = false;

    private Factor factor;
    private Tipo_respuesta tipo_respuesta;
    private List<Ponderacion_respuesta> ponderacionRespuestas = new ArrayList<>();

    public Pregunta() {}
    public Pregunta(Long id_pregunta, String pregunta, Factor factor) {
        this.id_pregunta = id_pregunta;
        this.pregunta = pregunta;
        this.factor = factor;
    }
    public Pregunta(String nombrePregunta, String pregunta, String descripcion,
                    Factor factor, Tipo_respuesta tipoRespuesta,
                    List<Ponderacion_respuesta> ponderaciones) {
        this.nombrePregunta = nombrePregunta;
        this.pregunta = pregunta;
        this.descripcion = descripcion;
        this.factor = factor;
        this.tipo_respuesta = tipoRespuesta;
        this.ponderacionRespuestas = new ArrayList<>(ponderaciones);
    }

    public Pregunta(Long id, String nombre, String texto, Factor factor) {
        this.id_pregunta = id;
        this.nombrePregunta = nombre;
        this.pregunta = texto;
        this.factor = factor;
    }
    public void agregarPonderacion(Ponderacion_respuesta ponderacion) {
        ponderacionRespuestas.add(ponderacion);
    }

    public boolean esEvaluable() {
        if (tipo_respuesta == null || tipo_respuesta.getItems().isEmpty()) return false;
        var esperados = new java.util.HashSet<Long>();
        for (var item : tipo_respuesta.getItems()) esperados.add(item.getId_item_respuesta());
        var recibidos = new java.util.HashSet<Long>();
        var suma = java.math.BigDecimal.ZERO;
        for (var peso : ponderacionRespuestas) {
            var id = peso.getItem_respuesta().getId_item_respuesta();
            var valor = peso.getValorExacto();
            if (!esperados.contains(id) || !recibidos.add(id) || valor == null ||
                    valor.signum() < 0 || valor.compareTo(java.math.BigDecimal.TEN) > 0) return false;
            suma = suma.add(valor);
        }
        return recibidos.equals(esperados) && suma.compareTo(java.math.BigDecimal.TEN) == 0;
    }

    public Pregunta paraEvaluacion() {
        var pesos = ponderacionRespuestas.stream().map(p -> Ponderacion_respuesta.conValorExacto(
                p.getItem_respuesta(), p.getValorExacto().setScale(4, java.math.RoundingMode.HALF_UP))).toList();
        var copia = new Pregunta(nombrePregunta, pregunta, descripcion, factor, tipo_respuesta, pesos);
        copia.setId_pregunta(id_pregunta);
        return copia;
    }

    public boolean isEliminada() { return eliminada; }
    public Factor getFactor() { return factor; }
    public String getNombrePregunta() { return nombrePregunta; }
    public String getDescripcion() { return descripcion; }
    public Tipo_respuesta getTipo_respuesta() { return tipo_respuesta; }
    public List<Ponderacion_respuesta> getPonderacionRespuestas() {
        return List.copyOf(ponderacionRespuestas);
    }
    public void setId_pregunta(Long id) { this.id_pregunta = id; }

    public Long getId_pregunta() { return id_pregunta; }
    public String getPregunta() { return pregunta; }
}
