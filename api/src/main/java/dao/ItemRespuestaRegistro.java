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
import domain.Item_respuesta;

@Entity
@Table(name = "item_respuesta")
public class ItemRespuestaRegistro {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_item_respuesta")
    private Long id;
    @Column(name = "orden")
    private Integer orden;
    @Column(name = "descripcion")
    private String descripcion;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_tipo_respuesta", nullable = false)
    private TipoRespuestaRegistro tipo;
    public Long getIdTipo() { return tipo.getId(); }
    protected ItemRespuestaRegistro() {}
    public Item_respuesta dominio() { return new Item_respuesta(id, orden, descripcion); }
}
