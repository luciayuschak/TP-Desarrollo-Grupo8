package importacion;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PushbackReader;
import java.io.Reader;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class LectorCandidatosCSV {
    private static final int MAX_FILAS = 10000;
    private static final int MAX_CAMPO = 4096;
    private static final List<String> ENCABEZADO = List.of("nrocandidato", "apellido", "nombre",
            "nrodocumento", "tipodocumento", "fechadenacimiento", "genero", "nacionalidad",
            "email", "escolaridad", "eliminado");

    private static final String FORMATO_ENCABEZADO = "Los encabezados deben ser los siguientes, en este orden y separados por punto y coma (;): "
            + "Nro candidato;Apellido;Nombre;Nro documento;Tipo documento;Fecha de nacimiento;Género;Nacionalidad;Email;Escolaridad;Eliminado";

    public List<FilaCandidato> leer(Reader entrada) throws IOException {
        var filas = new ArrayList<FilaCandidato>();
        var campos = new ArrayList<String>();
        var campo = new StringBuilder();
        var lector = new PushbackReader(new BufferedReader(entrada), 1);
        int linea = 1, inicio = 1;
        boolean comillas = false, cerradas = false, hayEncabezado = false;
        int c = lector.read();
        if (c == '\uFEFF') c = lector.read();
        while (c != -1) {
            if (comillas) {
                if (c == '"') {
                    int siguiente = lector.read();
                    if (siguiente == '"') campo.append('"');
                    else {
                        comillas = false;
                        cerradas = true;
                        if (siguiente != -1) lector.unread(siguiente);
                    }
                } else {
                    if (c == '\r') {
                        int siguiente = lector.read();
                        if (siguiente != '\n' && siguiente != -1) lector.unread(siguiente);
                        campo.append('\n'); linea++;
                    } else {
                        campo.append((char)c);
                        if (c == '\n') linea++;
                    }
                }
            } else if (c == ';') {
                campos.add(campo.toString()); campo.setLength(0); cerradas = false;
                if (campos.size() >= ENCABEZADO.size()) throw error(inicio, hayEncabezado ? "Se esperaban 11 columnas." : FORMATO_ENCABEZADO);
            } else if (c == '\r' || c == '\n') {
                if (c == '\r') {
                    int siguiente = lector.read();
                    if (siguiente != '\n' && siguiente != -1) lector.unread(siguiente);
                }
                campos.add(campo.toString());
                hayEncabezado = registrar(filas, campos, inicio, hayEncabezado);
                campos.clear(); campo.setLength(0); cerradas = false;
                linea++; inicio = linea;
            } else if (c == '"' && campo.length() == 0 && !cerradas) {
                comillas = true;
            } else {
                if (cerradas || c == '"') throw error(inicio, "Comillas CSV inválidas.");
                campo.append((char)c);
            }
            if (campo.length() > MAX_CAMPO) throw error(inicio, "Campo demasiado largo.");
            c = lector.read();
        }
        if (comillas) throw error(inicio, "Campo entre comillas sin cerrar.");
        if (!campos.isEmpty() || campo.length() > 0 || cerradas) {
            campos.add(campo.toString());
            hayEncabezado = registrar(filas, campos, inicio, hayEncabezado);
        }
        if (!hayEncabezado || filas.isEmpty()) throw new IllegalArgumentException("El archivo no contiene candidatos para importar.");
        return List.copyOf(filas);
    }

    private boolean registrar(List<FilaCandidato> filas, List<String> campos, int inicio, boolean hayEncabezado) {
        if (campos.size() == 1 && campos.getFirst().isBlank()) return hayEncabezado;
        if (campos.size() != ENCABEZADO.size()) throw error(inicio, hayEncabezado ? "Se esperaban 11 columnas separadas por punto y coma (;)." : FORMATO_ENCABEZADO);
        if (!hayEncabezado) {
            var nombres = campos.stream().map(LectorCandidatosCSV::normalizar).toList();
            if (!nombres.equals(ENCABEZADO)) throw error(inicio, FORMATO_ENCABEZADO);
        } else {
            if (filas.size() >= MAX_FILAS) throw error(inicio, "El archivo supera los 10000 candidatos permitidos.");
            filas.add(new FilaCandidato(inicio, campos));
        }
        return true;
    }

    private static String normalizar(String nombre) {
        return Normalizer.normalize(nombre, Normalizer.Form.NFD).toLowerCase(Locale.ROOT)
                .replaceAll("\\p{M}", "").replaceAll("[^a-z0-9]", "");
    }

    private static IllegalArgumentException error(int linea, String mensaje) {
        return new IllegalArgumentException("Fila " + linea + ": " + mensaje);
    }
}
