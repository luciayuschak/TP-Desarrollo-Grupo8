package domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Cuestionario {
    private Long id;
    private EstadoCuestionario estado;
    private LocalDateTime fecha_activacion;
    private LocalDateTime fecha_inicio;
    private LocalDateTime fecha_fin;
    private LocalDateTime fecha_ultimo_ingreso;
    private int tiempo_max_segundos;
    private int cantidad_accesos_max;
    private int cantidad_accesos;



    private String hash_clave_ingreso;

    private Candidato candidato;


    private Evaluacion evaluacion;
    private List<Bloque_cuestionario> bloques = new ArrayList<>();
    private List<Resultado_por_competencia> resultados = new ArrayList<>();

    public Cuestionario() {}
    public Cuestionario(Evaluacion evaluacion, Candidato candidato, String hashClave) {
        this.evaluacion = evaluacion;
        this.candidato = candidato;
        this.hash_clave_ingreso = hashClave;
        this.estado = new EstadoActivo();
        this.fecha_activacion = LocalDateTime.now();
    }
    public void agregarBloque(Bloque_cuestionario bloque) { bloques.add(bloque); }
    public List<Bloque_cuestionario> getBloques() { return List.copyOf(bloques); }
    public String getHash_clave_ingreso() { return hash_clave_ingreso; }
    public LocalDateTime getFecha_activacion() { return fecha_activacion; }
    public Cuestionario(Long id, Enum_estado_cuestionario estado, LocalDateTime fechaInicio,
                        LocalDateTime fechaFin, LocalDateTime ultimoIngreso, int cantidadAccesos) {
        this.id = id;
        this.estado = estado == null ? null : EstadoCuestionario.desde(estado);
        this.fecha_inicio = fechaInicio;
        this.fecha_fin = fechaFin;
        this.fecha_ultimo_ingreso = ultimoIngreso;
        this.cantidad_accesos = cantidadAccesos;
    }
    public Cuestionario(Long id) { this.id = id; }
    public Evaluacion getEvaluacion() { return evaluacion; }
    public Candidato getCandidato() { return candidato; }
    public void asociar(Evaluacion evaluacion, Candidato candidato) {
        this.evaluacion = evaluacion;
        this.candidato = candidato;
    }



    public Cuestionario(Long id, Enum_estado_cuestionario estado, LocalDateTime activacion,
            LocalDateTime inicio, LocalDateTime fin, LocalDateTime ultimoIngreso,
            int accesos, int maxAccesos, int maxActivoSegundos, int maxEnProcesoSegundos,
            String hashClave, Evaluacion evaluacion, Candidato candidato) {
        this(id, estado, inicio, fin, ultimoIngreso, accesos);
        this.fecha_activacion = activacion;
        this.cantidad_accesos_max = maxAccesos;
        this.tiempo_max_segundos = maxEnProcesoSegundos;
        this.tiempo_max_activo_segundos = maxActivoSegundos;
        this.hash_clave_ingreso = hashClave;
        asociar(evaluacion, candidato);
    }

    private int tiempo_max_activo_segundos;

    public int getTiempo_max_segundos() { return tiempo_max_segundos; }
    public int getTiempo_max_activo_segundos() { return tiempo_max_activo_segundos; }
    public int getCantidad_accesos_max() { return cantidad_accesos_max; }

    private EstadoCuestionario estadoActual() {
        if (estado == null) throw new IllegalStateException("El cuestionario no tiene estado asignado.");
        return estado;
    }

    public boolean admiteAccesos() { return estadoActual().admiteAccesos(); }
    public boolean puedeIniciar() { return estadoActual().puedeIniciar(); }
    public boolean puedeResponder() { return estadoActual().puedeResponder(); }

    public boolean verificarVencimiento(LocalDateTime fecha) {
        return estadoActual().verificarVencimiento(this, fecha);
    }

    public Long tiempoRestante(LocalDateTime fecha) {
        return estadoActual().tiempoRestante(this, fecha);
    }

    public void registrarAcceso(LocalDateTime fecha) {
        estadoActual().registrarAcceso(this, fecha);
    }

    public void iniciar(LocalDateTime fecha) {
        estadoActual().iniciar(this, fecha);
    }

    public void cerrar(Enum_estado_cuestionario destino, LocalDateTime fecha) {
        if (destino != Enum_estado_cuestionario.INCOMPLETO &&
                destino != Enum_estado_cuestionario.SIN_CONTESTAR &&
                destino != Enum_estado_cuestionario.COMPLETO)
            throw new IllegalArgumentException("Estado de cierre inválido.");
        estadoActual().cerrar(this, destino, fecha);
    }

    void anotarAcceso(LocalDateTime fecha) {
        cantidad_accesos++;
        fecha_ultimo_ingreso = fecha;
    }

    void marcarInicio(LocalDateTime fecha) {
        fecha_inicio = fecha;
        estado = new EstadoEnProceso();
    }

    void marcarCierre(EstadoCuestionario destino, LocalDateTime fecha) {
        estado = destino;
        fecha_fin = fecha;
    }

    public Long getId() { return id; }
    public Enum_estado_cuestionario getEstado_cuestionario() { return estado == null ? null : estado.codigo(); }
    public LocalDateTime getFecha_inicio() { return fecha_inicio; }
    public LocalDateTime getFecha_fin() { return fecha_fin; }
    public LocalDateTime getFecha_ultimo_ingreso() { return fecha_ultimo_ingreso; }
    public int getCantidad_accesos() { return cantidad_accesos; }
}
