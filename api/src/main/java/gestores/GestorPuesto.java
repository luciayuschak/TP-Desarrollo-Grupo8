package gestores;

import dao.CaracteristicaPuestoDAO;
import dao.CompetenciaDAO;
import dao.EmpresaDAO;
import dao.PuestoDAO;
import domain.Caracteristica_puesto;
import domain.Competencia;
import domain.Puesto;
import dto.AltaPuestoDTO;
import dto.OpcionSimpleDTO;
import dto.OpcionesPuestoDTO;
import dto.PuestoDTO;
import dto.PuestoOpcionDTO;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestorPuesto {
    private final PuestoDAO puestos;
    private final EmpresaDAO empresas;
    private final CompetenciaDAO competencias;
    private final CaracteristicaPuestoDAO caracteristicas;

    public GestorPuesto(PuestoDAO puestos, EmpresaDAO empresas, CompetenciaDAO competencias,
                        CaracteristicaPuestoDAO caracteristicas) {
        this.puestos = puestos;
        this.empresas = empresas;
        this.competencias = competencias;
        this.caracteristicas = caracteristicas;
    }

    @Transactional(readOnly = true)
    public OpcionesPuestoDTO listarOpciones() {
        return new OpcionesPuestoDTO(empresas.listar().stream()
                .map(e -> new OpcionSimpleDTO(e.getId_empresa(), e.getNombre())).toList(),
                competencias.listarActivas().stream()
                .map(c -> new OpcionSimpleDTO(c.getId_competencia(), c.getNombre())).toList());
    }

    @Transactional(readOnly = true)
    public List<PuestoOpcionDTO> listarPuestos() {
        return puestos.listarOpciones().stream().map(p -> new PuestoOpcionDTO(p.getCodigo(), p.getNombre(), p.getEmpresa().getNombre())).toList();
    }

    @Transactional
    public PuestoDTO darDeAlta(AltaPuestoDTO datos) {
        if (datos == null) throw new IllegalArgumentException("Completá los datos del puesto.");
        validar(datos);
        String nombre = normalizar(datos.nombre());
        String descripcion = normalizar(datos.descripcion());
        var duplicados = new ArrayList<String>();
        if (puestos.existeCodigo(datos.codigo())) duplicados.add("El código ya existe.");
        if (puestos.existeNombre(nombre)) duplicados.add("El nombre del puesto ya existe.");
        if (!duplicados.isEmpty()) throw new IllegalStateException(String.join("\n", duplicados));
        var empresa = empresas.buscarPorId(datos.idEmpresa()).orElseThrow(
                () -> new IllegalArgumentException("La empresa seleccionada no existe."));
        var disponibles = competencias.listarActivas().stream().collect(Collectors.toMap(
                Competencia::getId_competencia, Function.identity()));
        var puesto = new Puesto(datos.codigo(), nombre, descripcion, empresa);
        for (var item : datos.caracteristicas()) {
            var competencia = disponibles.get(item.idCompetencia());
            if (competencia == null)
                throw new IllegalArgumentException("La competencia " + item.idCompetencia() + " no existe o está eliminada.");
            puesto.agregarCaracteristica(new Caracteristica_puesto(competencia, item.ponderacion().doubleValue()));
        }
        puestos.guardar(puesto);
        for (var caracteristica : puesto.getCaracteristicas()) caracteristicas.guardar(puesto.getCodigo(), caracteristica);
        return representar(puesto, puesto.getCaracteristicas());
    }

    private static void validar(AltaPuestoDTO datos) {
        var errores = new ArrayList<String>();
        if (datos.codigo() == null) errores.add("Ingresar código.");
        else if (datos.codigo() <= 0) errores.add("El código debe ser un entero positivo.");
        if (vacio(datos.nombre())) errores.add("Ingresar nombre del puesto.");
        else if (normalizar(datos.nombre()).length() > 150) errores.add("El nombre admite hasta 150 caracteres.");
        if (vacio(datos.descripcion())) errores.add("Ingresar descripción.");
        else if (normalizar(datos.descripcion()).length() > 2000) errores.add("La descripción admite hasta 2000 caracteres.");
        if (datos.idEmpresa() == null || datos.idEmpresa() <= 0) errores.add("Seleccionar empresa.");
        if (datos.caracteristicas() == null || datos.caracteristicas().isEmpty()) errores.add("Agregar al menos una competencia.");
        else {
            var ids = new HashSet<Long>();
            for (int i = 0; i < datos.caracteristicas().size(); i++) {
                var item = datos.caracteristicas().get(i);
                String fila = "Característica " + (i + 1) + ": ";
                if (item == null || item.idCompetencia() == null || item.idCompetencia() <= 0)
                    errores.add(fila + "seleccionar competencia.");
                else if (!ids.add(item.idCompetencia())) errores.add(fila + "la competencia está repetida.");
                BigDecimal peso = item == null ? null : item.ponderacion();
                if (peso == null) errores.add(fila + "ingresar ponderación.");
                else if (peso.signum() < 0 || peso.compareTo(BigDecimal.TEN) > 0
                        || peso.stripTrailingZeros().scale() > 2)
                    errores.add(fila + "la ponderación debe estar entre 0 y 10, con hasta dos decimales.");
            }
        }
        if (!errores.isEmpty()) throw new IllegalArgumentException(String.join("\n", errores));
    }

    private static boolean vacio(String dato) { return dato == null || dato.isBlank(); }
    private static String normalizar(String dato) { return dato.strip().toUpperCase(Locale.ROOT); }

    private static PuestoDTO representar(Puesto p, List<Caracteristica_puesto> items) {
        return new PuestoDTO(p.getCodigo(), p.getNombre(), p.getDescripcion(), p.getEmpresa().getId_empresa(),
                p.getEmpresa().getNombre(), items.stream().map(c -> new PuestoDTO.CaracteristicaDTO(
                        c.getCompetencia().getId_competencia(), c.getCompetencia().getNombre(),
                        c.getPonderacion_competencia())).toList());
    }
}
