package dao;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import domain.Resultado_por_competencia;
import java.math.BigDecimal;

@Entity
@Table(name = "resultado_por_competencia")
public class ResultadoCompetenciaRegistro {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resultado_competencia")
    private Long id;
    @Column(name = "id_cuestionario")
    private Long idCuestionario;
    @Column(name = "id_competencia")
    private Long idCompetencia;
    @Column(name = "puntaje_obtenido", precision = 10, scale = 2)
    private BigDecimal puntaje;

    protected ResultadoCompetenciaRegistro() {}
    ResultadoCompetenciaRegistro(Resultado_por_competencia resultado) {
        idCuestionario = resultado.getCuestionario().getId();
        idCompetencia = resultado.getCompetencia().getId_competencia();
        puntaje = BigDecimal.valueOf(resultado.getPuntaje_obtenido());
    }
}
