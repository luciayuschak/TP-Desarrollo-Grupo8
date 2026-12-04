package dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import domain.Empresa;

@Entity
@Table(name = "empresa")
public class EmpresaRegistro {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_empresa")
    private Long id;
    @Column(name = "nombre")
    private String nombre;
    protected EmpresaRegistro() {}
    public Empresa dominio() { return new Empresa(id, nombre); }
}
