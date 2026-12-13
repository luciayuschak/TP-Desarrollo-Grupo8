package gestores;

import dao.CandidatoDAO;
import domain.Candidato;
import domain.Enum_tipo_documento;
import domain.Usuario;
import dto.ResultadoImportacionDTO;
import importacion.FilaCandidato;
import importacion.ControlImportacion;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestorCandidatos {
    private final CandidatoDAO candidatoDAO;

    public GestorCandidatos(CandidatoDAO candidatoDAO) {
        this.candidatoDAO = candidatoDAO;
    }

    @Transactional
    public ResultadoImportacionDTO importar(List<FilaCandidato> filas, ControlImportacion control) {
        control.comprobar();
        if (filas == null || filas.isEmpty()) throw new IllegalArgumentException("No hay candidatos para importar.");
        var numeros = new HashSet<Integer>();
        var registros = new ArrayList<Registro>();
        for (var fila : filas) {
            control.comprobar();
            Registro registro = validar(fila);
            if (!numeros.add(registro.numero())) throw error(fila.numeroFila(), "Número de candidato repetido en el archivo.");
            registros.add(registro);
        }
        candidatoDAO.bloquearImportaciones();
        int creados = 0, actualizados = 0, eliminados = 0;
        for (var registro : registros) {
            control.comprobar();
            var anterior = candidatoDAO.buscarParaImportacion(registro.numero());
            try {
                if (registro.eliminado()) {
                    if (anterior.isPresent() && !anterior.get().isEliminado()) {
                        candidatoDAO.marcarEliminado(registro.numero());
                        eliminados++;
                    }
                } else if (anterior.isEmpty()) {
                    candidatoDAO.crear(registro.candidato());
                    creados++;
                } else if (!anterior.get().mismosDatos(registro.candidato())) {
                    candidatoDAO.actualizar(registro.candidato());
                    actualizados++;
                }
            } catch (DuplicateKeyException e) {
                throw error(registro.fila(), "Número de candidato o documento en conflicto con otro registro.");
            }
        }
        control.finalizar();
        return new ResultadoImportacionDTO(creados, actualizados, eliminados);
    }

    private Registro validar(FilaCandidato fila) {
        int n = fila.numeroFila();
        List<String> c = fila.campos();
        if (c.size() != 11) throw error(n, "Se esperaban 11 columnas.");
        int numero;
        try {
            if (!c.get(0).strip().matches("[0-9]+")) throw new NumberFormatException();
            numero = Integer.parseInt(c.get(0).strip());
            if (numero <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) { throw error(n, "Número de candidato inválido."); }
        String baja = c.get(10).strip();
        if (!baja.equalsIgnoreCase("True") && !baja.equalsIgnoreCase("False"))
            throw error(n, "Eliminado debe ser True o False.");
        if (Boolean.parseBoolean(baja)) return new Registro(n, numero, true, null);
        String apellido = texto(c.get(1), "Apellido", 100, n);
        String nombre = texto(c.get(2), "Nombre", 100, n);
        String documento = texto(c.get(3), "Número de documento", 30, n);
        Enum_tipo_documento tipo;
        try { tipo = Enum_tipo_documento.valueOf(c.get(4).strip().toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException e) { throw error(n, "Tipo de documento inválido (DNI, LE, LC o PP)."); }
        if (!tipo.documentoValido(documento))
            throw error(n, tipo == Enum_tipo_documento.PP
                    ? "El pasaporte debe contener únicamente letras y números, sin espacios ni símbolos."
                    : "El número de documento (" + tipo + ") debe contener únicamente números enteros, sin letras, puntos ni decimales.");
        LocalDate fecha;
        try {
            String f = c.get(5).strip();
            if (!f.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) throw new DateTimeParseException("Formato", f, 0);
            fecha = LocalDate.parse(f);
            if (fecha.isAfter(LocalDate.now()) || fecha.getYear() < 1) throw error(n, "Fecha de nacimiento inválida.");
        } catch (DateTimeParseException e) { throw error(n, "Fecha de nacimiento inválida (aaaa-mm-dd)."); }
        String genero = c.get(6).strip().toUpperCase(Locale.ROOT);
        if (!genero.equals("H") && !genero.equals("M")) throw error(n, "Género debe ser H o M.");
        String nacionalidad = texto(c.get(7), "Nacionalidad", 150, n);
        String email = texto(c.get(8), "Email", 150, n);
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) throw error(n, "Email inválido.");
        String escolaridad = texto(c.get(9), "Escolaridad", 150, n);
        var usuario = new Usuario(nombre, apellido, documento.toUpperCase(Locale.ROOT), tipo);
        return new Registro(n, numero, false, new Candidato(numero, usuario, fecha, genero.charAt(0),
                nacionalidad, email, escolaridad, false));
    }

    private String texto(String valor, String campo, int maximo, int fila) {
        String limpio = valor.strip();
        if (limpio.isEmpty() || limpio.length() > maximo || limpio.indexOf('\0') >= 0)
            throw error(fila, campo + " obligatorio o demasiado largo.");
        return limpio;
    }

    private static IllegalArgumentException error(int fila, String mensaje) {
        return new IllegalArgumentException("Fila " + fila + ": " + mensaje);
    }

    private record Registro(int fila, int numero, boolean eliminado, Candidato candidato) {}
}
