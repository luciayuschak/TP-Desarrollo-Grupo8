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
import domain.Ponderacion_respuesta;
import domain.Pregunta;
import domain.Tipo_respuesta;

@Entity
@Table(name = "pregunta")
public class PreguntaRegistro {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pregunta")
    private Long id;
    @Column(name = "nombre_pregunta")
    private String nombre;
    @Column(name = "pregunta")
    private String texto;
    @Column(name = "descripcion")
    private String descripcion;
    @Column(name = "eliminada")
    private boolean eliminada;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_factor", nullable = false)
    private FactorRegistro factor;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_tipo_respuesta", nullable = false)
    private TipoRespuestaRegistro tipo;
    public Long getId() { return id; }
    public Pregunta resumen() { return new Pregunta(id, texto, factor.dominio()); }
    public Long getIdTipo() { return tipo.getId(); }
    protected PreguntaRegistro() {}
    PreguntaRegistro(Pregunta pregunta, FactorRegistro factor, TipoRespuestaRegistro tipo) {
        this.nombre = pregunta.getNombrePregunta();
        this.texto = pregunta.getPregunta();
        this.descripcion = pregunta.getDescripcion();
        this.eliminada = pregunta.isEliminada();
        this.factor = factor;
        this.tipo = tipo;
    }

    public Pregunta dominio(Tipo_respuesta tipo, java.util.List<Ponderacion_respuesta> pesos) {
        Pregunta pregunta = new Pregunta(nombre, texto, descripcion, factor.dominio(), tipo, pesos);
        pregunta.setId_pregunta(id);
        return pregunta;
    }
}
