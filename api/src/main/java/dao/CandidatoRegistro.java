package dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import domain.Candidato;

@Entity
@Table(name = "candidato")
public class CandidatoRegistro {
    @Id
    @Column(name = "nro_candidato")
    private Integer id;
    @Column(name = "eliminado")
    private boolean eliminado;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private UsuarioRegistro usuario;
    protected CandidatoRegistro() {}
    public Candidato dominio() { return new Candidato(id, usuario.dominio()); }
}
