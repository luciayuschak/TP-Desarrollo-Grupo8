package gestores;

import dao.BloqueCuestionarioDAO;
import dao.CuestionarioDAO;
import dao.PreguntaPorCuestionarioDAO;
import dao.ResultadoCompetenciaDAO;
import domain.Bloque_cuestionario;
import domain.Competencia;
import domain.Cuestionario;
import domain.Enum_estado_cuestionario;
import domain.Factor;
import domain.Pregunta_por_cuestionario;
import domain.Resultado_por_competencia;
import dto.BloqueCuestionarioDTO;
import dto.EntregaBloqueDTO;
import dto.EstadoCuestionarioDTO;
import dto.IngresoCuestionarioDTO;
import dto.OpcionCuestionarioDTO;
import dto.PreguntaCuestionarioDTO;
import dto.RespuestaCuestionarioDTO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
@Service
public class GestorCuestionario {
    private final CuestionarioDAO cuestionarios;
    private final BloqueCuestionarioDAO bloqueDAO;
    private final PreguntaPorCuestionarioDAO preguntaCuestionarioDAO;
    private final ResultadoCompetenciaDAO resultadoDAO;
    private final String instrucciones;
    private final Clock reloj;
    @Autowired
    public GestorCuestionario(CuestionarioDAO cuestionarios, BloqueCuestionarioDAO bloqueDAO, PreguntaPorCuestionarioDAO preguntaCuestionarioDAO, ResultadoCompetenciaDAO resultadoDAO,
            @Value("${cuestionario.instrucciones:Respondé todas las preguntas de cada bloque. Una vez que avances, no podrás revisar las respuestas del bloque anterior.}")
                    String instrucciones) {
        this(cuestionarios, bloqueDAO, preguntaCuestionarioDAO, resultadoDAO, instrucciones, Clock.systemDefaultZone());
    }


    GestorCuestionario(CuestionarioDAO cuestionarios, BloqueCuestionarioDAO bloqueDAO, PreguntaPorCuestionarioDAO preguntaCuestionarioDAO, ResultadoCompetenciaDAO resultadoDAO, String instrucciones, Clock reloj) {
        this.cuestionarios = cuestionarios;
        this.bloqueDAO = bloqueDAO;
        this.preguntaCuestionarioDAO = preguntaCuestionarioDAO;
        this.resultadoDAO = resultadoDAO;
        this.instrucciones = instrucciones;
        this.reloj = reloj;
    }

    @Transactional
    public Cuestionario autenticar(IngresoCuestionarioDTO ingreso) {
        if (ingreso == null || ingreso.tipoDocumento() == null || ingreso.documento() == null
                || ingreso.clave() == null || ingreso.documento().isBlank()
                || ingreso.documento().strip().length() > 30
                || !ingreso.tipoDocumento().toUpperCase(Locale.ROOT).matches("DNI|LE|LC|PP"))
            throw new IllegalArgumentException("Ingresá tipo y número de documento y clave de acceso.");
        String clave = ingreso.clave().strip().toUpperCase(Locale.ROOT);
        if (!clave.matches("[A-Z0-9]{8}")) throw new SecurityException("Credenciales incorrectas o cuestionario no disponible.");
        Cuestionario q = cuestionarios.buscarPorDocumento(
                ingreso.tipoDocumento().toUpperCase(Locale.ROOT), ingreso.documento().strip(), Cuestionario.estadosPendientes());
        if (q == null || !verificarClave(clave, q.getHash_clave_ingreso()))
            throw new SecurityException("Credenciales incorrectas o cuestionario no disponible.");

        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (verificarVencimiento(q, ahora)) return q;  
        if (q.getCantidad_accesos() >= q.getCantidad_accesos_max()) {
            q.cerrar(Enum_estado_cuestionario.INCOMPLETO, ahora);
            cuestionarios.actualizar(q);
            return q;
        }
        q.registrarAcceso(ahora);
        cuestionarios.actualizar(q);
        return q;
    }

    @Transactional
    public EstadoCuestionarioDTO ver(long id, int acceso) {
        Cuestionario q = cargarSesion(id, acceso);
        verificarVencimiento(q, LocalDateTime.now(reloj));
        return representar(q);
    }

    @Transactional
    public EstadoCuestionarioDTO iniciar(long id, int acceso) {
        Cuestionario q = cargarSesion(id, acceso);
        if (verificarVencimiento(q, LocalDateTime.now(reloj))) return representar(q);
        if (q.getEstado_cuestionario() == Enum_estado_cuestionario.ACTIVO) {
            q.iniciar(LocalDateTime.now(reloj));
            cuestionarios.actualizar(q);
        }
        return representar(q);
    }

    @Transactional
    public EstadoCuestionarioDTO enviarBloque(long id, int acceso, EntregaBloqueDTO entrega) {
        Cuestionario q = cargarSesion(id, acceso);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        if (verificarVencimiento(q, ahora)) return representar(q);
        if (q.getEstado_cuestionario() != Enum_estado_cuestionario.EN_PROCESO)
            throw new IllegalStateException("Primero debés aceptar las instrucciones del cuestionario.");
        List<Bloque_cuestionario> bloques = cargarBloques(q.getId());
        Bloque_cuestionario actual = bloques.stream().filter(b -> !b.isCompleto())
                .findFirst().orElseThrow(() -> new IllegalStateException("El cuestionario no tiene bloques pendientes."));
        if (entrega == null || entrega.numeroBloque() != actual.getNumero_de_bloque()
                || entrega.respuestas() == null)
            throw new IllegalArgumentException("El bloque solicitado no corresponde al bloque pendiente.");
        if (entrega.respuestas().size() != actual.getPreguntas().size())
            throw new IllegalArgumentException("Debés responder todas las preguntas del bloque.");

        Map<Long, Long> respuestas = new HashMap<>();
        for (RespuestaCuestionarioDTO respuesta : entrega.respuestas()) {
            if (respuesta == null || respuesta.idPreguntaCuestionario() == null || respuesta.idItem() == null
                    || respuestas.putIfAbsent(respuesta.idPreguntaCuestionario(), respuesta.idItem()) != null)
                throw new IllegalArgumentException("Las respuestas deben ser únicas y completas.");
        }


        Map<Long, domain.Ponderacion_respuesta> opcionesValidadas = new HashMap<>();
        for (Pregunta_por_cuestionario pregunta : actual.getPreguntas()) {
            Long idRespuesta = respuestas.get(pregunta.getId_pregunta_cuestionario());
            if (idRespuesta == null)
                throw new IllegalArgumentException("Falta responder la pregunta: "
                        + pregunta.getPregunta().getPregunta());
            var ponderacion = pregunta.getPregunta().getPonderacionRespuestas().stream()
                    .filter(p -> p.getItem_respuesta().getId_item_respuesta().equals(idRespuesta))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Respuesta inválida para una pregunta del bloque."));
            opcionesValidadas.put(pregunta.getId_pregunta_cuestionario(), ponderacion);
        }
        for (Pregunta_por_cuestionario pregunta : actual.getPreguntas()) {
            var opcion = opcionesValidadas.get(pregunta.getId_pregunta_cuestionario());
            pregunta.responder(opcion.getItem_respuesta(), opcion.getPonderacion());
        }
        actual.marcarCompleto();
        preguntaCuestionarioDAO.guardarRespuestas(actual);
        bloqueDAO.cerrar(actual);
        if (bloques.stream().allMatch(Bloque_cuestionario::isCompleto)) {
            List<Resultado_por_competencia> resultados = calcularResultados(q, bloques);
            resultadoDAO.guardarResultados(resultados);
            q.cerrar(Enum_estado_cuestionario.COMPLETO, ahora);
            cuestionarios.actualizar(q);
        }
        return representar(q);
    }

    @Transactional
    public EstadoCuestionarioDTO guardarBorrador(long id, int acceso, EntregaBloqueDTO entrega) {
        Cuestionario q = cargarSesion(id, acceso);
        if (verificarVencimiento(q, LocalDateTime.now(reloj))) return representar(q);
        if (q.getEstado_cuestionario() != Enum_estado_cuestionario.EN_PROCESO)
            throw new IllegalStateException("El cuestionario no está en proceso.");
        List<Bloque_cuestionario> bloques = cargarBloques(q.getId());
        Bloque_cuestionario pendiente = bloques.stream().filter(b -> !b.isCompleto())
                .findFirst().orElseThrow(() -> new IllegalStateException("No hay un bloque pendiente."));
        if (entrega == null || entrega.numeroBloque() != pendiente.getNumero_de_bloque()
                || entrega.respuestas() == null)
            throw new IllegalArgumentException("El borrador no corresponde al bloque actual.");
        Map<Long, Long> respuestas = new HashMap<>();
        Set<Long> preguntasPermitidas = new HashSet<>();
        for (var pregunta : pendiente.getPreguntas())
            preguntasPermitidas.add(pregunta.getId_pregunta_cuestionario());
        for (var r : entrega.respuestas()) {
            if (r == null || r.idPreguntaCuestionario() == null || r.idItem() == null
                    || !preguntasPermitidas.contains(r.idPreguntaCuestionario())
                    || respuestas.putIfAbsent(r.idPreguntaCuestionario(), r.idItem()) != null)
                throw new IllegalArgumentException("El borrador contiene respuestas inválidas.");
        }
        for (var pregunta : pendiente.getPreguntas()) {
            Long idItem = respuestas.get(pregunta.getId_pregunta_cuestionario());
            if (idItem == null) {
                pregunta.guardarBorrador(null, null);
                continue;
            }
            var opcion = pregunta.getPregunta().getPonderacionRespuestas().stream()
                    .filter(o -> o.getItem_respuesta().getId_item_respuesta().equals(idItem))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Una respuesta del borrador no existe."));
            pregunta.guardarBorrador(opcion.getItem_respuesta(), opcion.getPonderacion());
        }
        preguntaCuestionarioDAO.guardarBorrador(pendiente);
        return representar(q);
    }

    private Cuestionario cargarSesion(long id, int acceso) {
        if (id <= 0 || acceso <= 0) throw new SecurityException("Debés iniciar sesión nuevamente.");
        Cuestionario q = cuestionarios.buscarPorId(id);
        if (q == null || q.getCantidad_accesos() != acceso)
            throw new SecurityException("La sesión ya no es válida. Ingresá nuevamente.");
        return q;
    }

    private boolean verificarVencimiento(Cuestionario q, LocalDateTime ahora) {
        if (q.getEstado_cuestionario() == Enum_estado_cuestionario.ACTIVO) {
            if (q.getFecha_activacion() == null)
                throw new IllegalStateException("El cuestionario no tiene fecha de activación.");
            if (ahora.isAfter(q.getFecha_activacion().plusSeconds(q.getTiempo_max_activo_segundos()))) {
                q.cerrar(Enum_estado_cuestionario.SIN_CONTESTAR, ahora);
                cuestionarios.actualizar(q);
                return true;
            }
        }
        if (q.getEstado_cuestionario() == Enum_estado_cuestionario.EN_PROCESO) {
            if (q.getFecha_inicio() == null)
                throw new IllegalStateException("El cuestionario en proceso no tiene fecha de inicio.");
            if (ahora.isAfter(q.getFecha_inicio().plusSeconds(q.getTiempo_max_segundos()))) {
                q.cerrar(Enum_estado_cuestionario.INCOMPLETO, ahora);
                cuestionarios.actualizar(q);
                return true;
            }
        }
        return false;
    }

    public EstadoCuestionarioDTO representar(Cuestionario q) {
        String estado = q.getEstado_cuestionario().name();
        var puesto = q.getEvaluacion().getPuesto();
        String mensaje = switch (q.getEstado_cuestionario()) {
            case COMPLETO -> "El cuestionario fue completado con éxito.";
            case INCOMPLETO -> "El cuestionario quedó incompleto por tiempo o por superar los accesos permitidos.";
            case SIN_CONTESTAR -> "Venció el plazo para iniciar el cuestionario.";
            default -> "";
        };
        Long restantes = null;
        if (q.getEstado_cuestionario() == Enum_estado_cuestionario.ACTIVO)
            restantes = Math.max(0L, ChronoUnit.SECONDS.between(LocalDateTime.now(reloj),
                    q.getFecha_activacion().plusSeconds(q.getTiempo_max_activo_segundos())));
        if (q.getEstado_cuestionario() == Enum_estado_cuestionario.EN_PROCESO)
            restantes = Math.max(0L, ChronoUnit.SECONDS.between(LocalDateTime.now(reloj),
                    q.getFecha_inicio().plusSeconds(q.getTiempo_max_segundos())));
        BloqueCuestionarioDTO bloque = null;
        if (q.getEstado_cuestionario() == Enum_estado_cuestionario.EN_PROCESO) {
            List<Bloque_cuestionario> bloques = cargarBloques(q.getId());
            Bloque_cuestionario pendiente = bloques.stream().filter(b -> !b.isCompleto())
                    .findFirst().orElse(null);
            if (pendiente == null)
                throw new IllegalStateException("El cuestionario en proceso no tiene bloques pendientes.");
            var preguntas = pendiente.getPreguntas().stream().map(p -> {
                var opciones = p.getPregunta().getPonderacionRespuestas().stream()
                        .map(o -> new OpcionCuestionarioDTO(o.getItem_respuesta().getId_item_respuesta(),
                                o.getItem_respuesta().getDescripcion())).toList();
                if (opciones.isEmpty()) throw new IllegalStateException("Hay una pregunta sin opciones válidas.");
                return new PreguntaCuestionarioDTO(p.getId_pregunta_cuestionario(),
                        p.getPregunta().getNombrePregunta(), p.getPregunta().getPregunta(), opciones,
                        p.getRespuesta_seleccionada() == null ? null : p.getRespuesta_seleccionada().getId_item_respuesta());
            }).toList();
            bloque = new BloqueCuestionarioDTO(pendiente.getNumero_de_bloque(), bloques.size(), preguntas);
        }
        return new EstadoCuestionarioDTO(estado, puesto.getNombre(), puesto.getEmpresa().getNombre(),
                instrucciones, q.getCantidad_accesos(), q.getCantidad_accesos_max(), restantes, bloque, mensaje,
                q.getCandidato().getUsuario().getNombre(), q.getCandidato().getUsuario().getApellido(),
                q.getCandidato().getUsuario().getTipo_documento().name(), q.getCandidato().getUsuario().getDocumento(),
                q.getTiempo_max_segundos(), q.getFecha_ultimo_ingreso());
    }

    private List<Bloque_cuestionario> cargarBloques(long idCuestionario) {
        var bloques = bloqueDAO.buscarBloques(idCuestionario);
        int numeroEsperado = 1;
        for (var bloque : bloques) {
            if (bloque.getNumero_de_bloque() != numeroEsperado++ ||
                    bloque.getPreguntas().size() != bloque.getCantidad_de_preguntas())
                throw new IllegalStateException("La estructura guardada del cuestionario está incompleta.");
        }
        return bloques;
    }

    private static List<Resultado_por_competencia> calcularResultados(Cuestionario q,
                                                                  List<Bloque_cuestionario> bloques) {

        Map<Long, List<Pregunta_por_cuestionario>> porFactor = new LinkedHashMap<>();
        Map<Long, Competencia> competencias = new LinkedHashMap<>();
        for (var bloque : bloques) for (var pregunta : bloque.getPreguntas()) {
            Factor factor = pregunta.getPregunta().getFactor();
            competencias.put(factor.getCompetencia().getId_competencia(), factor.getCompetencia());
            porFactor.computeIfAbsent(factor.getId_factor(), k -> new ArrayList<>()).add(pregunta);
        }
        Map<Long, List<BigDecimal>> totalesPorCompetencia = new LinkedHashMap<>();
        for (var preguntas : porFactor.values()) {
            if (preguntas.size() != 2 || preguntas.stream().anyMatch(p -> !p.isCompleta()
                    || p.getPonderacion_obtenida() == null))
                throw new IllegalStateException("No se pueden calcular resultados: hay un factor incompleto.");
            BigDecimal suma = preguntas.stream().map(p -> BigDecimal.valueOf(p.getPonderacion_obtenida()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            Long idCompetencia = preguntas.getFirst().getPregunta().getFactor().getCompetencia().getId_competencia();
            totalesPorCompetencia.computeIfAbsent(idCompetencia, k -> new ArrayList<>())
                    .add(suma.divide(BigDecimal.valueOf(2), 8, RoundingMode.HALF_UP));
        }
        if (totalesPorCompetencia.isEmpty())
            throw new IllegalStateException("El cuestionario no tiene factores evaluables.");
        List<Resultado_por_competencia> resultados = new ArrayList<>();
        for (var entrada : totalesPorCompetencia.entrySet()) {
            BigDecimal suma = entrada.getValue().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal promedio = suma.divide(BigDecimal.valueOf(entrada.getValue().size()),
                    2, RoundingMode.HALF_UP);
            resultados.add(new Resultado_por_competencia(q, competencias.get(entrada.getKey()), promedio.doubleValue()));
        }
        return resultados;
    }


    static boolean verificarClave(String clave, String almacenada) {
        if (clave == null || almacenada == null) return false;
        try {
            String[] partes = almacenada.split(":", -1);
            if (partes.length != 4 || !"PBKDF2WithHmacSHA256".equals(partes[0])) return false;
            int iteraciones = Integer.parseInt(partes[1]);
            if (iteraciones < 100_000 || iteraciones > 1_000_000) return false;
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] hash = Base64.getDecoder().decode(partes[3]);
            if (sal.length < 16 || hash.length != 32) return false;
            PBEKeySpec especificacion = new PBEKeySpec(clave.toCharArray(), sal, iteraciones, 256);
            try {
                byte[] calculado = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                        .generateSecret(especificacion).getEncoded();
                return MessageDigest.isEqual(hash, calculado);
            } finally {
                especificacion.clearPassword();
            }
        } catch (Exception e) {
            return false;
        }
    }
}
