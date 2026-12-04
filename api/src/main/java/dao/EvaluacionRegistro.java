package dao;

import domain.Evaluacion;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "evaluacion")
public class EvaluacionRegistro {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_evaluacion")
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "codigo_puesto", nullable = false)
    private PuestoRegistro puesto;
    @Column(name = "nombre")
    private String nombre;
    @ManyToMany
    @JoinTable(name = "evaluacion_candidato",
            joinColumns = @JoinColumn(name = "id_evaluacion"),
            inverseJoinColumns = @JoinColumn(name = "nro_candidato"))
    private Set<CandidatoRegistro> candidatos = new LinkedHashSet<>();

    protected EvaluacionRegistro() {}
    EvaluacionRegistro(String nombre, PuestoRegistro puesto) {
        this.nombre = nombre;
        this.puesto = puesto;
    }
    void agregarCandidato(CandidatoRegistro candidato) { candidatos.add(candidato); }
    public Long getId() { return id; }
    public Evaluacion resumen() { return new Evaluacion(id, nombre); }
}
