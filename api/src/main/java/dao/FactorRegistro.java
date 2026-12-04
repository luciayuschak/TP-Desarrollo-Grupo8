package dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import domain.Factor;

@Entity
@Table(name = "factor")
public class FactorRegistro {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_factor")
    private Long id;
    @Column(name = "nombre")
    private String nombre;
    @Column(name = "eliminado")
    private boolean eliminado;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_competencia", nullable = false)
    private CompetenciaRegistro competencia;
    protected FactorRegistro() {}
    public Factor dominio() { return new Factor(id, nombre, competencia.dominio()); }
}
