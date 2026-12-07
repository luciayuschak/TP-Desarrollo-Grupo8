package dao;

import domain.Candidato;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface CandidatoDAO {
    List<Candidato> buscarCandidatos(String apellido, String nombre, Integer numero);
    List<Candidato> buscarPorNumeros(List<Integer> numeros);
    List<Candidato> bloquearYBuscarCandidatos(List<Integer> numeros);
    List<Candidato> buscarConCuestionarioPendiente(List<Integer> numeros);
    void bloquearImportaciones();
    Optional<Candidato> buscarParaImportacion(Integer numero);
    void crear(Candidato candidato);
    void actualizar(Candidato candidato);
    void marcarEliminado(Integer numero);
    Map<Integer, Integer> contarCandidatos(List<Integer> codigos);
}
