package dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import domain.Ponderacion_respuesta;

@Entity
@Table(name = "pregunta_item_respuesta")
@IdClass(PonderacionClave.class)
public class PonderacionRegistro {
    @Id
    @Column(name = "id_pregunta")
    private Long idPregunta;
    @Id
    @Column(name = "id_item_respuesta")
    private Long idItem;
    @Column(name = "ponderacion")
    private BigDecimal ponderacion;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_item_respuesta", insertable = false, updatable = false)
    private ItemRespuestaRegistro item;
    protected PonderacionRegistro() {}
    public Long getIdPregunta() { return idPregunta; }
    public Ponderacion_respuesta dominio() { return Ponderacion_respuesta.conValorExacto(item.dominio(), ponderacion); }
    PonderacionRegistro(Long idPregunta, Long idItem, BigDecimal ponderacion, ItemRespuestaRegistro item) {
        this.idPregunta = idPregunta;
        this.idItem = idItem;
        this.ponderacion = ponderacion;
        this.item = item;
    }
}
