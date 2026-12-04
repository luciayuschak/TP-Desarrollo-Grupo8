package dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import domain.Puesto;

@Entity
@Table(name = "puesto")
public class PuestoRegistro {
    @Id
    @Column(name = "codigo")
    private Integer id;
    @Column(name = "nombre")
    private String nombre;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_empresa", nullable = false)
    private EmpresaRegistro empresa;
    protected PuestoRegistro() {}
    public Puesto dominio() { return new Puesto(id, nombre, empresa.dominio()); }
}
