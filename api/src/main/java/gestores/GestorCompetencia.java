package gestores;

import dao.CompetenciaDAO;
import domain.Competencia;
import dto.AltaCompetenciaDTO;
import dto.CompetenciaDTO;
import java.text.Normalizer;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestorCompetencia extends PlantillaAlta<AltaCompetenciaDTO, CompetenciaDTO> {
    private static final Pattern DIACRITICOS = Pattern.compile("\\p{M}+");
    private final CompetenciaDAO competencias;

    public GestorCompetencia(CompetenciaDAO competencias) { this.competencias = competencias; }

    @Transactional(readOnly = true)
    public List<CompetenciaDTO> buscar(String nombre) {
        String criterio = vacio(nombre) ? "" : normalizarBusqueda(nombre);
        return competencias.listarActivas().stream()
                .filter(c -> normalizarBusqueda(c.getNombre()).contains(criterio)
                        || String.valueOf(c.getId_competencia()).contains(criterio))
                .map(GestorCompetencia::representar).toList();
    }

    private static String normalizarBusqueda(String texto) {
        return DIACRITICOS.matcher(Normalizer.normalize(normalizar(texto), Normalizer.Form.NFD)).replaceAll("");
    }

    @Transactional
    public CompetenciaDTO darDeAlta(AltaCompetenciaDTO datos) { return ejecutarAlta(datos); }

    @Override
    protected void validar(AltaCompetenciaDTO datos, List<String> errores) {
        if (datos == null) datos = new AltaCompetenciaDTO(null, null, null);
        if (datos.codigo() == null) errores.add("Ingresar código.");
        else if (datos.codigo() <= 0 || datos.codigo() > 9007199254740991L) errores.add("El código debe ser un entero positivo válido.");
        if (vacio(datos.nombre())) errores.add("Ingresar nombre de la competencia.");
        else if (normalizar(datos.nombre()).length() > 150) errores.add("El nombre admite hasta 150 caracteres.");
        if (vacio(datos.descripcion())) errores.add("Ingresar descripción.");
    }

    @Override
    protected void verificarDuplicados(AltaCompetenciaDTO datos, List<String> duplicados) {
        if (competencias.existeCodigoCompetencia(datos.codigo())) duplicados.add("El código ya existe.");
        if (competencias.existeNombreCompetencia(normalizar(datos.nombre()))) duplicados.add("El nombre de la competencia ya existe.");
    }

    @Override
    protected CompetenciaDTO registrar(AltaCompetenciaDTO datos) {
        var competencia = new Competencia(datos.codigo(), normalizar(datos.nombre()), normalizar(datos.descripcion()));
        competencias.guardarCompetencia(competencia);
        return representar(competencia);
    }

    private static CompetenciaDTO representar(Competencia c) {
        return new CompetenciaDTO(c.getId_competencia(), c.getNombre(), c.getDescripcion());
    }
}
