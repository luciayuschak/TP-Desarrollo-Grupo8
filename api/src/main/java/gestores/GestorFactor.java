package gestores;

import dao.CompetenciaDAO;
import dao.FactorDAO;
import domain.Factor;
import dto.AltaFactorDTO;
import dto.FactorDTO;
import dto.OpcionSimpleDTO;
import dto.OrdenesFactorDTO;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestorFactor extends PlantillaAlta<AltaFactorDTO, FactorDTO> {
    private static final Pattern DIACRITICOS = Pattern.compile("\\p{M}+");
    private final FactorDAO factores;
    private final CompetenciaDAO competencias;

    public GestorFactor(FactorDAO factores, CompetenciaDAO competencias) {
        this.factores = factores;
        this.competencias = competencias;
    }

    @Transactional(readOnly = true)
    public List<FactorDTO> buscar(String competencia, String nombre) {
        String criterioCompetencia = normalizarBusqueda(competencia);
        String criterioNombre = normalizarBusqueda(nombre);
        return factores.listarActivos().stream()
                .filter(f -> normalizarBusqueda(f.getCompetencia().getNombre()).contains(criterioCompetencia)
                        && normalizarBusqueda(f.getNombre()).contains(criterioNombre))
                .sorted(Comparator.comparing((Factor f) -> normalizarBusqueda(f.getNombre())).thenComparing(Factor::getId_factor))
                .map(GestorFactor::representar).toList();
    }

    @Transactional(readOnly = true)
    public List<OpcionSimpleDTO> listarCompetencias() {
        return competencias.listarActivas().stream()
                .map(c -> new OpcionSimpleDTO(c.getId_competencia(), c.getNombre())).toList();
    }

    @Transactional(readOnly = true)
    public OrdenesFactorDTO listarOrdenes(Long idCompetencia) {
        if (idCompetencia == null || competencias.buscarActivaPorId(idCompetencia).isEmpty())
            throw new IllegalArgumentException("Seleccionar una competencia existente.");
        var ocupados = factores.listarOrdenesOcupados(idCompetencia);
        var conjunto = new HashSet<>(ocupados);
        var disponibles = new TreeSet<Integer>();
        for (int i = 1; i <= ocupados.size() + 1; i++) {
            if (!conjunto.contains(i)) disponibles.add(i);
        }
        int ultimo = ocupados.stream().mapToInt(Integer::intValue).max().orElse(0);
        if (ultimo < Integer.MAX_VALUE) disponibles.add(ultimo + 1);
        return new OrdenesFactorDTO(List.copyOf(disponibles), List.copyOf(ocupados));
    }

    @Transactional
    public FactorDTO darDeAlta(AltaFactorDTO datos) { return ejecutarAlta(datos); }

    @Override
    protected void validar(AltaFactorDTO datos, List<String> errores) {
        if (datos == null) datos = new AltaFactorDTO(null, null, null, null, null);
        if (datos.codigo() == null) errores.add("Ingresar código.");
        else if (datos.codigo() <= 0 || datos.codigo() > 9007199254740991L) errores.add("El código debe ser un entero positivo válido.");
        if (vacio(datos.nombre())) errores.add("Ingresar nombre del factor.");
        else if (normalizar(datos.nombre()).length() > 150) errores.add("El nombre admite hasta 150 caracteres.");
        if (vacio(datos.descripcion())) errores.add("Ingresar descripción.");
        if (datos.idCompetencia() == null) errores.add("Seleccionar competencia.");
        else if (competencias.buscarActivaPorId(datos.idCompetencia()).isEmpty()) errores.add("Seleccionar una competencia existente.");
        if (datos.nroOrden() == null) errores.add("Seleccionar número de orden.");
        else if (datos.nroOrden() <= 0) errores.add("El número de orden debe ser positivo.");
    }

    @Override
    protected void verificarDuplicados(AltaFactorDTO datos, List<String> duplicados) {
        if (factores.existeCodigo(datos.codigo())) duplicados.add("El código ya existe.");
        if (factores.existeNombre(normalizar(datos.nombre()))) duplicados.add("El nombre del factor ya existe.");
        if (factores.existeOrden(datos.idCompetencia(), datos.nroOrden())) duplicados.add("El número de orden ya existe para la competencia seleccionada.");
    }

    @Override
    protected FactorDTO registrar(AltaFactorDTO datos) {
        var competencia = competencias.buscarActivaPorId(datos.idCompetencia())
                .orElseThrow(() -> new IllegalArgumentException("Seleccionar una competencia existente."));
        var factor = new Factor(datos.codigo(), normalizar(datos.nombre()), normalizar(datos.descripcion()), competencia, datos.nroOrden());
        factores.guardar(factor);
        return representar(factor);
    }

    private static String normalizarBusqueda(String texto) {
        return vacio(texto) ? "" : DIACRITICOS.matcher(Normalizer.normalize(normalizar(texto), Normalizer.Form.NFD)).replaceAll("");
    }

    private static FactorDTO representar(Factor f) {
        return new FactorDTO(f.getId_factor(), f.getNombre(), f.getDescripcion(),
                f.getCompetencia().getId_competencia(), f.getCompetencia().getNombre(), f.getNro_orden());
    }
}
