package domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


public class Evaluacion {
    private Long id_evaluacion;
    private String nombre;
    private String descripcion;
    private LocalDateTime fecha_inicio;

    private Puesto puesto;
    private List<Candidato> candidatos = new ArrayList<>();

    public Evaluacion() {}
    public Evaluacion(Long id_evaluacion, String nombre) {
        this.id_evaluacion = id_evaluacion;
        this.nombre = nombre;
    }
    public Evaluacion(String nombre, Puesto puesto) {
        this.nombre = nombre;
        this.puesto = puesto;
    }
    public Evaluacion(Long id, String nombre, String descripcion, LocalDateTime fechaInicio) {
        this(id, nombre);
        this.descripcion = descripcion;
        this.fecha_inicio = fechaInicio;
    }
    public Evaluacion(String nombre, String descripcion, LocalDateTime fechaInicio, Puesto puesto) {
        this(nombre, puesto);
        this.descripcion = descripcion;
        this.fecha_inicio = fechaInicio;
    }
    public String getDescripcion() { return descripcion; }
    public LocalDateTime getFecha_inicio() { return fecha_inicio; }

    public LocalDateTime getFecha_fin() {
        if (candidatos.isEmpty() || id_evaluacion == null) return null;
        LocalDateTime ultima = null;
        for (Candidato candidato : candidatos) {
            var propios = candidato.getCuestionarios().stream()
                    .filter(q -> q.getEvaluacion() != null && id_evaluacion.equals(q.getEvaluacion().getId_evaluacion()))
                    .toList();
            if (propios.size() != 1) return null;
            var cuestionario = propios.getFirst();
            if (cuestionario.getEstado_cuestionario() != Enum_estado_cuestionario.COMPLETO
                    && cuestionario.getEstado_cuestionario() != Enum_estado_cuestionario.INCOMPLETO
                    && cuestionario.getEstado_cuestionario() != Enum_estado_cuestionario.SIN_CONTESTAR) return null;
            LocalDateTime fin = cuestionario.getFecha_fin();
            if (fin == null) return null;
            if (ultima == null || fin.isAfter(ultima)) ultima = fin;
        }
        return ultima;
    }

    public void setId_evaluacion(Long id) { this.id_evaluacion = id; }
    public Puesto getPuesto() { return puesto; }
    public void agregarCandidato(Candidato candidato) { candidatos.add(candidato); }
    public List<Candidato> getCandidatos() { return List.copyOf(candidatos); }

    public Long getId_evaluacion() { return id_evaluacion; }
    public String getNombre() { return nombre; }
}
