package gestores;

import dao.CompetenciaDAO;
import dao.AuditoriaDAO;
import domain.RegistroAuditoria;
import dto.ModificarPreguntaDTO;
import dto.PreguntaDetalleDTO;
import dto.AlternativaPreguntaDTO;
import java.util.Locale;
import dao.FactorDAO;
import dao.ItemRespuestaDAO;
import dao.PonderacionRespuestaDAO;
import dao.PreguntaDAO;
import dao.TipoRespuestaDAO;
import dto.BusquedaPreguntaDTO;
import dto.PreguntaListadoDTO;
import dto.AltaPreguntaDTO;
import dto.PonderacionItemDTO;
import dto.OpcionSimpleDTO;
import dto.ItemRespuestaDTO;
import dto.PreguntaCreadaDTO;
import domain.Pregunta;
import domain.Item_respuesta;
import domain.Ponderacion_respuesta;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class GestorPreguntas {
    private final PreguntaDAO preguntaDAO;

    private final CompetenciaDAO competenciaDAO;
    private final FactorDAO factorDAO;
    private final TipoRespuestaDAO tipoRespuestaDAO;
    private final ItemRespuestaDAO itemRespuestaDAO;
    private final PonderacionRespuestaDAO ponderacionDAO;
    private final AuditoriaDAO auditoriaDAO;

    public GestorPreguntas(PreguntaDAO preguntaDAO, CompetenciaDAO competenciaDAO, FactorDAO factorDAO, TipoRespuestaDAO tipoRespuestaDAO, ItemRespuestaDAO itemRespuestaDAO, PonderacionRespuestaDAO ponderacionDAO, AuditoriaDAO auditoriaDAO) {
        this.preguntaDAO = preguntaDAO;
        this.competenciaDAO = competenciaDAO;
        this.factorDAO = factorDAO;
        this.tipoRespuestaDAO = tipoRespuestaDAO;
        this.itemRespuestaDAO = itemRespuestaDAO;
        this.ponderacionDAO = ponderacionDAO;
        this.auditoriaDAO = auditoriaDAO;
    }

    public List<String> listarCompetencias() { return competenciaDAO.listarNombresConFactoresActivos(); }

    public List<String> listarFactores(String competencia) {
        return factorDAO.listarNombresActivos(limpiar(competencia));
    }

    public List<PreguntaListadoDTO> buscar(BusquedaPreguntaDTO filtros) {
        if (filtros == null) {
            throw new IllegalArgumentException("Ingrese al menos un criterio de búsqueda.");
        }
        String competencia = limpiar(filtros.competencia());
        String factor = limpiar(filtros.factor());
        String nombrePregunta = limpiar(filtros.nombrePregunta());
        if (competencia == null && factor == null && nombrePregunta == null) {
            throw new IllegalArgumentException("Ingrese al menos un criterio de búsqueda.");
        }
        if (nombrePregunta != null && nombrePregunta.length() > 40) {
            throw new IllegalArgumentException("El nombre de pregunta utilizado como filtro no puede superar 40 caracteres.");
        }
        return preguntaDAO.buscar(competencia, factor, nombrePregunta).stream()
                .map(pregunta -> new PreguntaListadoDTO(
                        pregunta.getId_pregunta(),
                        pregunta.getFactor().getCompetencia().getNombre(),
                        pregunta.getFactor().getNombre(),
                        pregunta.getPregunta(), pregunta.getNombrePregunta()))
                .toList();
    }


    public List<OpcionSimpleDTO> competenciasAlta() {
        return competenciaDAO.listarActivas().stream()
                .map(c -> new OpcionSimpleDTO(c.getId_competencia(), c.getNombre())).toList();
    }

    public List<OpcionSimpleDTO> factoresAlta(Long idCompetencia) {
        if (idCompetencia == null || idCompetencia <= 0) return List.of();
        return factorDAO.buscarPorCompetencia(idCompetencia).stream()
                .map(f -> new OpcionSimpleDTO(f.getId_factor(), f.getNombre())).toList();
    }

    public List<OpcionSimpleDTO> tiposRespuestaAlta() {
        return tipoRespuestaDAO.listar().stream()
                .map(t -> new OpcionSimpleDTO(t.getId_tipo_respuesta(), t.getNombre())).toList();
    }

    public List<ItemRespuestaDTO> itemsRespuestaAlta(Long idTipoRespuesta) {
        if (idTipoRespuesta == null || idTipoRespuesta <= 0) return List.of();
        return itemRespuestaDAO.buscarPorTipo(idTipoRespuesta).stream()
                .map(i -> new ItemRespuestaDTO(i.getId_item_respuesta(),
                        i.getOrden_visualizacion(), i.getDescripcion())).toList();
    }

    @Transactional
    public PreguntaCreadaDTO darDeAlta(AltaPreguntaDTO datos) {
        var pregunta = validarYConstruir(datos, null);
        try {
            Pregunta guardada = preguntaDAO.guardar(pregunta);
            ponderacionDAO.guardar(guardada);
            return new PreguntaCreadaDTO(guardada.getId_pregunta(), guardada.getNombrePregunta(),
                    "La pregunta " + guardada.getNombrePregunta() + " se ha creado correctamente. ¿Desea cargar otra?");
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Ya existe una pregunta con ese nombre o texto en el factor seleccionado.");
        }
    }

    public PreguntaDetalleDTO obtener(Long id) {
        return representar(buscarActiva(id));
    }

    @Transactional
    public PreguntaDetalleDTO modificar(Long id, ModificarPreguntaDTO datos) {
        if (datos == null) throw new IllegalArgumentException("Faltan los datos de la pregunta.");
        var anterior = buscarActiva(id);
        var factor = anterior.getFactor();
        var pregunta = validarYConstruir(new AltaPreguntaDTO(factor.getCompetencia().getId_competencia(),
                factor.getId_factor(), datos.nombrePregunta(), datos.pregunta(), datos.descripcion(),
                datos.idTipoRespuesta(), datos.ponderaciones()), id);
        pregunta.setId_pregunta(id);
        try {
            preguntaDAO.actualizar(pregunta);
            ponderacionDAO.eliminarPorPregunta(id);
            ponderacionDAO.guardar(pregunta);
            return representar(pregunta);
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("Ya existe una pregunta con ese nombre o texto en el factor seleccionado.");
        }
    }

    @Transactional
    public String eliminar(Long id, String usuario) {
        if (usuario == null || usuario.isBlank()) throw new IllegalArgumentException("Debe autenticarse como consultor.");
        var pregunta = buscarActiva(id);
        preguntaDAO.eliminarLogicamente(id);
        auditoriaDAO.registrar(new RegistroAuditoria(usuario, "ELIMINAR", "PREGUNTA", id));
        return "Los datos de la pregunta " + pregunta.getNombrePregunta() + " han sido eliminados del sistema.";
    }

    private Pregunta buscarActiva(Long id) {
        if (id == null || id <= 0) throw new IllegalArgumentException("Seleccione una pregunta.");
        return preguntaDAO.buscarPreguntaActivaPorId(id).orElseThrow(
                () -> new IllegalArgumentException("La pregunta no existe o fue eliminada."));
    }

    private PreguntaDetalleDTO representar(Pregunta p) {
        return new PreguntaDetalleDTO(p.getId_pregunta(), p.getFactor().getCompetencia().getNombre(),
                p.getFactor().getNombre(), p.getNombrePregunta(), p.getPregunta(), p.getDescripcion(),
                p.getTipo_respuesta().getId_tipo_respuesta(), p.getPonderacionRespuestas().stream()
                .sorted(java.util.Comparator.comparing(a -> a.getItem_respuesta().getOrden_visualizacion()))
                .map(a -> new AlternativaPreguntaDTO(a.getItem_respuesta().getId_item_respuesta(),
                        a.getItem_respuesta().getOrden_visualizacion(), a.getItem_respuesta().getDescripcion(),
                        a.getPonderacion() == null ? null : BigDecimal.valueOf(a.getPonderacion()))).toList());
    }

    private Pregunta validarYConstruir(AltaPreguntaDTO datos, Long excluir) {
        if (datos == null) throw new IllegalArgumentException("Faltan los datos de la pregunta.");
        List<String> errores = new ArrayList<>();
        if (datos.idCompetencia() == null) errores.add("Seleccione una competencia.");
        if (datos.idFactor() == null) errores.add("Seleccione un factor.");
        if (limpiar(datos.nombrePregunta()) == null) errores.add("Ingrese el nombre de pregunta.");
        if (limpiar(datos.pregunta()) == null) errores.add("Ingrese el texto de la pregunta.");
        if (datos.idTipoRespuesta() == null) errores.add("Seleccione una opción de respuesta.");
        if (datos.ponderaciones() == null || datos.ponderaciones().isEmpty()) {
            errores.add("Ingrese las ponderaciones de las alternativas.");
        }
        String nombre = literal(datos.nombrePregunta());
        String texto = literal(datos.pregunta());
        String descripcion = literal(datos.descripcion());
        if (nombre != null && nombre.length() > 40) {
            errores.add("El nombre de pregunta supera el máximo de 40 caracteres.");
        }
        if (texto != null && texto.length() > 500) {
            errores.add("El texto de la pregunta supera el máximo de 500 caracteres.");
        }
        if (descripcion != null && descripcion.length() > 400) {
            errores.add("La descripción supera el máximo de 400 caracteres.");
        }
        if (!errores.isEmpty()) throw new IllegalArgumentException(String.join(" ", errores));

        var factor = factorDAO.buscarPorId(datos.idFactor())
                .orElseThrow(() -> new IllegalArgumentException("El factor no existe o fue eliminado."));
        if (!factor.getCompetencia().getId_competencia().equals(datos.idCompetencia())) {
            throw new IllegalArgumentException("El factor no pertenece a la competencia seleccionada.");
        }
        var tipo = tipoRespuestaDAO.buscarTipoPorId(datos.idTipoRespuesta())
                .orElseThrow(() -> new IllegalArgumentException("La opción de respuesta no existe."));
        if (tipo.getItems().isEmpty()) {
            throw new IllegalArgumentException("La opción de respuesta seleccionada no tiene alternativas.");
        }


        errores = new ArrayList<>();
        if (excluir == null ? preguntaDAO.existeNombreEnFactor(datos.idFactor(), nombre)
                : preguntaDAO.existeNombreEnFactorExcepto(datos.idFactor(), nombre, excluir)) {
            errores.add("Ya existe una pregunta con ese nombre para el factor seleccionado.");
        }
        if (excluir == null ? preguntaDAO.existeTextoEnFactor(datos.idFactor(), texto)
                : preguntaDAO.existeTextoEnFactorExcepto(datos.idFactor(), texto, excluir)) {
            errores.add("Ya existe una pregunta con ese texto para el factor seleccionado.");
        }
        if (!errores.isEmpty()) throw new IllegalArgumentException(String.join(" ", errores));

        Map<Long, Item_respuesta> itemsValidos = new HashMap<>();
        tipo.getItems().forEach(item -> itemsValidos.put(item.getId_item_respuesta(), item));
        List<Ponderacion_respuesta> ponderaciones = new ArrayList<>();
        Set<Long> recibidos = new HashSet<>();
        BigDecimal suma = BigDecimal.ZERO;
        List<String> omisiones = new ArrayList<>();
        for (PonderacionItemDTO valor : datos.ponderaciones()) {
            if (valor == null || valor.idItemRespuesta() == null) {
                throw new IllegalArgumentException("Cada ponderación debe identificar una alternativa.");
            }
            Item_respuesta item = itemsValidos.get(valor.idItemRespuesta());
            if (item == null) throw new IllegalArgumentException(
                    "Se envió un ítem que no pertenece a la opción de respuesta seleccionada.");
            if (!recibidos.add(valor.idItemRespuesta())) {
                throw new IllegalArgumentException("Hay una alternativa repetida en las ponderaciones.");
            }
            if (valor.ponderacion() == null) {
                omisiones.add("Falta la ponderación para: " + item.getDescripcion());
                continue;
            }
            BigDecimal peso = valor.ponderacion();
            if (peso.signum() < 0 || peso.compareTo(BigDecimal.TEN) > 0) {
                throw new IllegalArgumentException("Las ponderaciones deben estar entre 0 y 10.");
            }
            if (peso.stripTrailingZeros().scale() > 4) throw new IllegalArgumentException("Las ponderaciones admiten hasta cuatro decimales.");
            suma = suma.add(peso);
            ponderaciones.add(new Ponderacion_respuesta(item, peso.doubleValue()));
        }
        if (recibidos.size() != itemsValidos.size()) {
            omisiones.add("Debe asignarse ponderación a todas las alternativas.");
            tipo.getItems().stream().filter(i -> !recibidos.contains(i.getId_item_respuesta()))
                    .forEach(i -> omisiones.add("Falta la ponderación para: " + i.getDescripcion()));
        }
        if (!omisiones.isEmpty()) throw new IllegalArgumentException(String.join(" ", omisiones));
        if (suma.compareTo(BigDecimal.TEN) != 0) {
            throw new IllegalArgumentException("Las ponderaciones deben sumar exactamente 10. Suma actual: "
                    + suma.stripTrailingZeros().toPlainString());
        }

        return new Pregunta(nombre, texto, descripcion, factor, tipo, ponderaciones);
    }

    private static String literal(String valor) {
        String limpio = limpiar(valor);
        return limpio == null ? null : limpio.toUpperCase(Locale.ROOT);
    }

    private static String limpiar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
