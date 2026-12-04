package dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import domain.Competencia;

@Entity
@Table(name = "competencia")
public class CompetenciaRegistro {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_competencia")
    private Long id;
    @Column(name = "nombre")
    private String nombre;
    @Column(name = "eliminada")
    private boolean eliminada;
    protected CompetenciaRegistro() {}
    public Competencia dominio() { return new Competencia(id, nombre) {}; }
}
