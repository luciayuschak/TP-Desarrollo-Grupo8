package gestores;

import dao.BloqueCuestionarioDAO;
import dao.CandidatoDAO;
import dao.CaracteristicaPuestoDAO;
import dao.CuestionarioDAO;
import dao.EvaluacionDAO;
import dao.PreguntaDAO;
import dao.PreguntaPorCuestionarioDAO;
import dao.PuestoDAO;
import domain.Bloque_cuestionario;
import domain.Candidato;
import domain.Cuestionario;
import domain.Evaluacion;
import domain.Pregunta;
import domain.Puesto;
import dto.CandidatoEvaluacionDTO;
import dto.CompetenciaEvaluacionDTO;
import dto.PreparacionEvaluacionDTO;
import dto.PuestoEvaluacionDTO;
import dto.PuestoOpcionDTO;
import dto.ResultadoEvaluacionDTO;
import dto.SolicitudEvaluacionDTO;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestorEvaluacion {
    private static final String ALFANUMERICO = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final String LETRAS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String DIGITOS = "0123456789";
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final int ITERACIONES_CLAVE = 160_000;

    private final EvaluacionDAO evaluaciones;
    private final PuestoDAO puestos;
    private final CandidatoDAO candidatoDAO;
    private final CaracteristicaPuestoDAO caracteristicaDAO;
    private final PreguntaDAO preguntaDAO;
    private final CuestionarioDAO cuestionarioDAO;
    private final BloqueCuestionarioDAO bloqueDAO;
    private final PreguntaPorCuestionarioDAO preguntaCuestionarioDAO;
    private final int preguntasPorBloque;
    private final int maximoActivo;
    private final int maximoProceso;
    private final int maximoAccesos;

    public GestorEvaluacion(EvaluacionDAO evaluaciones, PuestoDAO puestos, CandidatoDAO candidatoDAO, CaracteristicaPuestoDAO caracteristicaDAO, PreguntaDAO preguntaDAO, CuestionarioDAO cuestionarioDAO, BloqueCuestionarioDAO bloqueDAO, PreguntaPorCuestionarioDAO preguntaCuestionarioDAO,
                            @Value("${cuestionario.preguntas-por-bloque:5}") int preguntasPorBloque,
                            @Value("${cuestionario.tiempo-activo-segundos:604800}") int maximoActivo,
                            @Value("${cuestionario.tiempo-en-proceso-segundos:7200}") int maximoProceso,
                            @Value("${cuestionario.accesos-maximos:5}") int maximoAccesos) {
        if (preguntasPorBloque < 1) throw new IllegalArgumentException("El tamaño del bloque debe ser positivo.");
        this.evaluaciones = evaluaciones;
        this.puestos = puestos;
        this.candidatoDAO = candidatoDAO;
        this.caracteristicaDAO = caracteristicaDAO;
        this.preguntaDAO = preguntaDAO;
        this.cuestionarioDAO = cuestionarioDAO;
        this.bloqueDAO = bloqueDAO;
        this.preguntaCuestionarioDAO = preguntaCuestionarioDAO;
        if (maximoActivo < 1 || maximoProceso < 1 || maximoAccesos < 1)
            throw new IllegalArgumentException("Los límites del cuestionario deben ser positivos.");
        this.preguntasPorBloque = preguntasPorBloque;
        this.maximoActivo = maximoActivo;
        this.maximoProceso = maximoProceso;
        this.maximoAccesos = maximoAccesos;
    }

    public List<CandidatoEvaluacionDTO> buscarCandidatos(String apellido, String nombre, Integer numero) {
        if ((apellido == null || apellido.isBlank()) && (nombre == null || nombre.isBlank()) && numero == null)
            throw new IllegalArgumentException("Se debe completar al menos un criterio de búsqueda.");
        if (apellido != null && apellido.length() > 20 || nombre != null && nombre.length() > 20)
            throw new IllegalArgumentException("Apellido y nombre admiten como máximo 20 caracteres.");
        if (numero != null && numero <= 0)
            throw new IllegalArgumentException("El número de candidato debe ser positivo.");
        return candidatoDAO.buscarCandidatos(apellido, nombre, numero).stream()
                .map(c -> convertir(c, null)).toList();
    }

    public List<PuestoOpcionDTO> listarPuestos() {
        return puestos.listarOpciones().stream()
                .map(p -> new PuestoOpcionDTO(p.getCodigo(), p.getNombre(), p.getEmpresa().getNombre()))
                .toList();
    }

    public PuestoEvaluacionDTO obtenerPuesto(Integer codigoPuesto) {
        var puesto = obtenerPuestoDominio(codigoPuesto);
        var disponibles = preguntasEvaluables(codigoPuesto);
        return representarPuesto(puesto, disponibles);
    }

    private List<Pregunta> preguntasEvaluables(Integer codigoPuesto) {
        return preguntaDAO.buscarPreguntasActivasDelPuesto(codigoPuesto).stream()
                .filter(Pregunta::esEvaluable).map(Pregunta::paraEvaluacion).toList();
    }

    private PuestoEvaluacionDTO representarPuesto(Puesto puesto, List<Pregunta> disponibles) {
        var caracteristicas = caracteristicaDAO.buscarCaracteristicas(puesto.getCodigo());
        Set<Long> evaluables = obtenerCompetenciasEvaluables(disponibles);
        return new PuestoEvaluacionDTO(puesto.getCodigo(), puesto.getNombre(), puesto.getEmpresa().getNombre(),
                caracteristicas.stream().map(c -> new CompetenciaEvaluacionDTO(
                        c.getCompetencia().getId_competencia(), c.getCompetencia().getNombre(),
                        c.getPonderacion_competencia(), evaluables.contains(c.getCompetencia().getId_competencia())))
                        .toList());
    }

    public void verificarCandidatos(List<Integer> numeros) {
        validarNumeros(numeros);
        var candidatos = candidatoDAO.buscarPorNumeros(numeros);
        comprobarCandidatos(numeros, candidatos);
        comprobarPendientes(numeros);
    }

    public PreparacionEvaluacionDTO preparar(SolicitudEvaluacionDTO solicitud) {
        List<Integer> numeros = numeros(solicitud);
        verificarCandidatos(numeros);
        PuestoEvaluacionDTO puesto = obtenerPuesto(solicitud.codigoPuesto());
        validarCompetencias(puesto);
        var candidatos = candidatoDAO.buscarPorNumeros(numeros);
        var claves = new HashSet<String>();
        var resultado = candidatos.stream()
                .map(c -> {
                    String clave;
                    do { clave = generarClave(); } while (!claves.add(clave));
                    return convertir(c, clave);
                })
                .sorted(Comparator.comparing(CandidatoEvaluacionDTO::apellido)
                        .thenComparing(CandidatoEvaluacionDTO::nombre)
                        .thenComparing(CandidatoEvaluacionDTO::nroCandidato)).toList();
        return new PreparacionEvaluacionDTO(puesto, resultado);
    }

    @Transactional
    public ResultadoEvaluacionDTO finalizar(SolicitudEvaluacionDTO solicitud) {
        List<Integer> numeros = numeros(solicitud);
        validarNumeros(numeros);
        if (solicitud.candidatos().stream().anyMatch(c -> c.claveIngreso() == null ||
                c.claveIngreso().length() != 8 || !c.claveIngreso().matches("[A-Z0-9]{8}") ||
                c.claveIngreso().chars().noneMatch(Character::isLetter) ||
                c.claveIngreso().chars().noneMatch(Character::isDigit)))
            throw new IllegalArgumentException("Las claves deben tener 8 caracteres, con letras y números.");
        Set<String> claves = solicitud.candidatos().stream()
                .map(CandidatoEvaluacionDTO::claveIngreso).collect(Collectors.toSet());
        if (claves.size() != numeros.size())
            throw new IllegalArgumentException("Las claves de ingreso deben ser distintas.");



        var candidatos = candidatoDAO.bloquearYBuscarCandidatos(numeros);
        comprobarCandidatos(numeros, candidatos);
        comprobarPendientes(numeros);
        Puesto puesto = obtenerPuestoDominio(solicitud.codigoPuesto());
        List<Pregunta> disponibles = preguntasEvaluables(puesto.getCodigo());
        var vista = representarPuesto(puesto, disponibles);
        validarCompetencias(vista);

        var idsCompetencias = vista.competencias().stream().map(CompetenciaEvaluacionDTO::idCompetencia)
                .collect(Collectors.toSet());
        var modeloComun = new ModeloCuestionario(disponibles.stream()
                .filter(p -> idsCompetencias.contains(p.getFactor().getCompetencia().getId_competencia()))
                .toList(), ALEATORIO);

        String fechaNombre = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));

        String nombrePuesto = puesto.getNombre();
        int maximoNombrePuesto = 150 - "Evaluación  ".length() - fechaNombre.length();
        if (nombrePuesto.length() > maximoNombrePuesto)
            nombrePuesto = nombrePuesto.substring(0, maximoNombrePuesto);
        String nombreEvaluacion = "Evaluación " + nombrePuesto + " " + fechaNombre;
        var evaluacion = new Evaluacion(nombreEvaluacion, puesto);
        Map<Integer, String> clavesPorCandidato = solicitud.candidatos().stream()
                .collect(Collectors.toMap(CandidatoEvaluacionDTO::nroCandidato,
                        CandidatoEvaluacionDTO::claveIngreso));
        var cuestionarios = new ArrayList<Cuestionario>();
        for (var candidato : candidatos) {
            evaluacion.agregarCandidato(candidato);
            var cuestionario = new Cuestionario(evaluacion, candidato,
                    calcularHash(clavesPorCandidato.get(candidato.getNro_candidato())),
                    maximoActivo, maximoProceso, maximoAccesos);
            List<Pregunta> modelo = modeloComun.sortear(ALEATORIO);
            for (int inicio = 0; inicio < modelo.size(); inicio += preguntasPorBloque) {
                var bloque = new Bloque_cuestionario(cuestionario, inicio / preguntasPorBloque + 1);
                for (int i = inicio; i < Math.min(inicio + preguntasPorBloque, modelo.size()); i++)
                    bloque.agregarPregunta(modelo.get(i));
                cuestionario.agregarBloque(bloque);
            }
            candidato.agregarCuestionario(cuestionario);
            cuestionarios.add(cuestionario);
        }
        evaluaciones.guardar(evaluacion);
        for (var cuestionario : cuestionarios) {
            long idCuestionario = cuestionarioDAO.guardar(cuestionario);
            for (var bloque : cuestionario.getBloques()) {
                long idBloque = bloqueDAO.guardar(idCuestionario, bloque);
                for (var pregunta : bloque.getPreguntas())
                    preguntaCuestionarioDAO.guardar(idBloque, pregunta);
            }
        }
        var resultado = candidatos.stream().map(c -> convertir(c, clavesPorCandidato.get(c.getNro_candidato())))
                .sorted(Comparator.comparing(CandidatoEvaluacionDTO::apellido)
                        .thenComparing(CandidatoEvaluacionDTO::nombre)
                        .thenComparing(CandidatoEvaluacionDTO::nroCandidato)).toList();
        return new ResultadoEvaluacionDTO(evaluacion.getId_evaluacion(), evaluacion.getNombre(),
                puesto.getNombre(), puesto.getEmpresa().getNombre(), resultado, modeloComun.puntajeMaximo());
    }

    private Puesto obtenerPuestoDominio(Integer codigo) {
        if (codigo == null) throw new IllegalArgumentException("Se debe seleccionar un puesto.");
        return puestos.buscar(codigo, null, null).stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No existe el puesto seleccionado."));
    }

    private static Set<Long> obtenerCompetenciasEvaluables(List<Pregunta> preguntas) {
        Map<Long, Map<Long, Long>> conteos = preguntas.stream().collect(Collectors.groupingBy(
                p -> p.getFactor().getCompetencia().getId_competencia(),
                Collectors.groupingBy(p -> p.getFactor().getId_factor(), Collectors.counting())));
        return conteos.entrySet().stream()
                .filter(e -> e.getValue().values().stream().anyMatch(c -> c >= 2))
                .map(Map.Entry::getKey).collect(Collectors.toSet());
    }

    private static void validarCompetencias(PuestoEvaluacionDTO puesto) {
        if (puesto.competencias().isEmpty())
            throw new IllegalStateException("El puesto no tiene competencias configuradas.");
        var incorrectas = puesto.competencias().stream().filter(c -> !c.evaluable())
                .map(CompetenciaEvaluacionDTO::nombre).toList();
        if (!incorrectas.isEmpty())
            throw new IllegalStateException("No se pueden evaluar las competencias: " + String.join(", ", incorrectas)
                    + ". Cada una necesita al menos un factor con 2 preguntas válidas.");
    }

    private static List<Integer> numeros(SolicitudEvaluacionDTO solicitud) {
        if (solicitud == null || solicitud.candidatos() == null)
            throw new IllegalArgumentException("Se debe seleccionar al menos un candidato.");
        if (solicitud.candidatos().stream().anyMatch(c -> c == null))
            throw new IllegalArgumentException("Se recibió un candidato inválido.");
        return solicitud.candidatos().stream().map(CandidatoEvaluacionDTO::nroCandidato).toList();
    }

    private static void validarNumeros(List<Integer> numeros) {
        if (numeros == null || numeros.isEmpty() || numeros.stream().anyMatch(n -> n == null || n <= 0))
            throw new IllegalArgumentException("Se debe seleccionar al menos un candidato válido.");
        if (numeros.size() != new HashSet<>(numeros).size())
            throw new IllegalArgumentException("No se pueden repetir candidatos.");
    }

    private static void comprobarCandidatos(List<Integer> numeros, List<Candidato> encontrados) {
        if (encontrados.size() != numeros.size() || !encontrados.stream().map(Candidato::getNro_candidato)
                .collect(Collectors.toSet()).containsAll(numeros))
            throw new IllegalArgumentException("Uno o más candidatos seleccionados no existen.");
    }

    private void comprobarPendientes(List<Integer> numeros) {
        var pendientes = candidatoDAO.buscarConCuestionarioEnEstados(numeros, Cuestionario.estadosPendientes());
        if (!pendientes.isEmpty())
            throw new IllegalStateException("Ya poseen cuestionarios activos o en proceso: "
                    + pendientes.stream().map(c -> c.getUsuario().getApellido() + ", "
                    + c.getUsuario().getNombre() + " (N.º " + c.getNro_candidato() + ")")
                    .collect(Collectors.joining("; ")) + ".");
    }

    private static CandidatoEvaluacionDTO convertir(Candidato candidato, String clave) {
        var usuario = candidato.getUsuario();
        return new CandidatoEvaluacionDTO(candidato.getNro_candidato(), usuario.getApellido(),
                usuario.getNombre(), usuario.getTipo_documento().name(), usuario.getDocumento(), clave);
    }

    private static String generarClave() {
        char[] caracteres = new char[8];
        caracteres[0] = LETRAS.charAt(ALEATORIO.nextInt(LETRAS.length()));
        caracteres[1] = DIGITOS.charAt(ALEATORIO.nextInt(DIGITOS.length()));
        for (int i = 2; i < caracteres.length; i++)
            caracteres[i] = ALFANUMERICO.charAt(ALEATORIO.nextInt(ALFANUMERICO.length()));
        for (int i = caracteres.length - 1; i > 0; i--) {
            int j = ALEATORIO.nextInt(i + 1);
            char aux = caracteres[i]; caracteres[i] = caracteres[j]; caracteres[j] = aux;
        }
        return new String(caracteres);
    }

    private static String calcularHash(String clave) {
        byte[] sal = new byte[16];
        ALEATORIO.nextBytes(sal);
        var especificacion = new PBEKeySpec(clave.toCharArray(), sal, ITERACIONES_CLAVE, 256);
        try {
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(especificacion).getEncoded();
            return "PBKDF2WithHmacSHA256:" + ITERACIONES_CLAVE + ":"
                    + java.util.Base64.getEncoder().encodeToString(sal) + ":"
                    + java.util.Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("No fue posible proteger la clave de ingreso.", e);
        } finally {
            especificacion.clearPassword();
        }
    }
}
