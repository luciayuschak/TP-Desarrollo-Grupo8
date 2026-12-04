package dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import domain.Caracteristica_puesto;
import java.math.BigDecimal;

@Entity
@Table(name = "caracteristica_puesto")
@IdClass(CaracteristicaClave.class)
public class CaracteristicaRegistro {
    @Id
    @Column(name = "codigo_puesto")
    private Integer codigoPuesto;
    @Id
    @Column(name = "id_competencia")
    private Long idCompetencia;
    @Column(name = "ponderacion_competencia", precision = 10, scale = 2)
    private BigDecimal ponderacion;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_competencia", insertable = false, updatable = false)
    private CompetenciaRegistro competencia;
    protected CaracteristicaRegistro() {}
    public Caracteristica_puesto dominio() { return new Caracteristica_puesto(competencia.dominio(), ponderacion.doubleValue()); }
}
