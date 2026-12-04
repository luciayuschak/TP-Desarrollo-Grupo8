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
