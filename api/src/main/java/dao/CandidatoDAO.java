package dao;

import domain.Candidato;
import java.util.List;
import java.util.Map;

public interface CandidatoDAO {
    List<Candidato> buscarCandidatos(String apellido, String nombre, Integer numero);
    List<Candidato> buscarPorNumeros(List<Integer> numeros);
    List<Candidato> bloquearYBuscarCandidatos(List<Integer> numeros);
    List<Candidato> buscarConCuestionarioPendiente(List<Integer> numeros);
    Map<Integer, Integer> contarCandidatos(List<Integer> codigos);
}
