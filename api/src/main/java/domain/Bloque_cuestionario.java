package domain;

import java.util.ArrayList;
import java.util.List;

public class Bloque_cuestionario {
    private Long id_bloque;
    private Integer numero_de_bloque;
    private Integer cantidad_de_preguntas;
    private boolean completo = false;

    private Cuestionario cuestionario;
    private List<Pregunta_por_cuestionario> preguntas = new ArrayList<>();

    public Bloque_cuestionario() {}
    public Bloque_cuestionario(Cuestionario cuestionario, int numero) {
        this.cuestionario = cuestionario;
        this.numero_de_bloque = numero;
        this.cantidad_de_preguntas = 0;
    }
    public void agregarPregunta(Pregunta pregunta) {
        preguntas.add(new Pregunta_por_cuestionario(this, pregunta, preguntas.size() + 1));
        cantidad_de_preguntas = preguntas.size();
    }
    public Bloque_cuestionario(Long id, int numero, int cantidad, boolean completo) {
        this.id_bloque = id;
        this.numero_de_bloque = numero;
        this.cantidad_de_preguntas = cantidad;
        this.completo = completo;
    }
    public void agregarPreguntaPersistida(Pregunta_por_cuestionario pregunta) { preguntas.add(pregunta); }
    public void marcarCompleto() {
        if (completo || preguntas.isEmpty() || preguntas.stream().anyMatch(p -> !p.isCompleta()))
            throw new IllegalStateException("El bloque no está listo para completarse.");
        completo = true;
    }
    public Long getId_bloque() { return id_bloque; }
    public boolean isCompleto() { return completo; }
    public Integer getNumero_de_bloque() { return numero_de_bloque; }
    public Integer getCantidad_de_preguntas() { return cantidad_de_preguntas; }
    public List<Pregunta_por_cuestionario> getPreguntas() { return List.copyOf(preguntas); }
}
