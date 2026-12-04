package domain;

public class Resultado_por_competencia {
    private Long id_resultado_competencia;
    private Double puntaje_obtenido;

    private Competencia competencia;

    private Cuestionario cuestionario;
    public Resultado_por_competencia() {}
    public Resultado_por_competencia(Cuestionario cuestionario, Competencia competencia, Double puntaje_obtenido) {
        this.cuestionario = cuestionario;
        this.competencia = competencia;
        this.puntaje_obtenido = puntaje_obtenido;
    }
    public Cuestionario getCuestionario() { return cuestionario; }
    public Competencia getCompetencia() { return competencia; }
    public Double getPuntaje_obtenido() { return puntaje_obtenido; }


}
