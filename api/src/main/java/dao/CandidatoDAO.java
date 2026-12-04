package dao;

import domain.Candidato;
import java.util.List;
import java.util.Map;

public interface CandidatoDAO {
    List<Candidato> buscarCandidatos(String apellido, String nombre, Integer numero);
    List<Candidato> buscarPorNumeros(List<Integer> numeros);
    List<Candidato> bloquearYBuscarCandidatos(List<Integer> numeros);
    List<Candidato> buscarConCuestionarioEnEstados(List<Integer> numeros, List<domain.Enum_estado_cuestionario> estados);
    Map<Integer, Integer> contarCandidatos(List<Integer> codigos);
}
