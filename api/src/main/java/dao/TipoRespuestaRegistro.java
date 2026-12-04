package dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import domain.Item_respuesta;
import domain.Tipo_respuesta;

@Entity
@Table(name = "tipo_respuesta")
public class TipoRespuestaRegistro {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo_respuesta")
    private Long id;
    @Column(name = "nombre")
    private String nombre;
    protected TipoRespuestaRegistro() {}
    public Long getId() { return id; }

    public Tipo_respuesta dominio(java.util.List<Item_respuesta> items) { return new Tipo_respuesta(id, nombre, items); }
}
