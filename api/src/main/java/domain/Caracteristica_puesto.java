package domain;

public class Caracteristica_puesto {
    private Long id_caracteristica;
    private Double ponderacion_competencia;

    private Puesto puesto;
    private Competencia competencia;
    public Caracteristica_puesto() {}
    public Caracteristica_puesto(Competencia competencia, Double ponderacion_competencia) {
        this.competencia = competencia;
        this.ponderacion_competencia = ponderacion_competencia;
    }
    public Competencia getCompetencia() { return competencia; }
    public Double getPonderacion_competencia() { return ponderacion_competencia; }


}
