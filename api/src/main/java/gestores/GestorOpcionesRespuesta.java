package gestores;

import dao.ItemRespuestaDAO;
import dao.TipoRespuestaDAO;
import domain.Item_respuesta;
import domain.Tipo_respuesta;
import dto.AltaOpcionRespuestaDTO;
import dto.ItemRespuestaDTO;
import dto.OpcionRespuestaDTO;
import dto.OpcionRespuestaListadoDTO;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestorOpcionesRespuesta extends PlantillaAlta<AltaOpcionRespuestaDTO, OpcionRespuestaDTO> {
    private static final Pattern DIACRITICOS = Pattern.compile("\\p{M}+");
    private final TipoRespuestaDAO tipos;
    private final ItemRespuestaDAO items;

    public GestorOpcionesRespuesta(TipoRespuestaDAO tipos, ItemRespuestaDAO items) {
        this.tipos = tipos;
        this.items = items;
    }

    @Transactional(readOnly = true)
    public List<OpcionRespuestaListadoDTO> buscar(String nombre) {
        String criterio = normalizarBusqueda(nombre);
        return tipos.listar().stream()
                .filter(t -> normalizarBusqueda(t.getNombre()).contains(criterio))
                .sorted(Comparator.comparing((Tipo_respuesta t) -> normalizarBusqueda(t.getNombre()))
                        .thenComparing(Tipo_respuesta::getId_tipo_respuesta))
                .map(t -> new OpcionRespuestaListadoDTO(t.getId_tipo_respuesta(), t.getNombre(), t.getDescripcion())).toList();
    }

    @Transactional
    public OpcionRespuestaDTO darDeAlta(AltaOpcionRespuestaDTO datos) {
        return ejecutarAlta(datos);
    }

    @Override
    protected void validar(AltaOpcionRespuestaDTO datos, List<String> errores) {
        if (datos == null) datos = new AltaOpcionRespuestaDTO(null, null, null);
        if (vacio(datos.nombre())) errores.add("Ingresar nombre de la opción de respuesta.");
        else if (normalizar(datos.nombre()).length() > 120) errores.add("El nombre admite hasta 120 caracteres.");
        if (vacio(datos.descripcion())) errores.add("Ingresar descripción de la opción de respuesta.");
        if (datos.opciones() == null || datos.opciones().isEmpty()) {
            errores.add("Ingresar al menos dos alternativas.");
            return;
        }
        if (datos.opciones().size() < 2) errores.add("Ingresar al menos dos alternativas.");
        var ordenes = new HashSet<Integer>();
        var descripciones = new HashSet<String>();
        boolean ordenesValidos = true;
        boolean descripcionRepetida = false;
        int fila = 0;
        for (var alternativa : datos.opciones()) {
            fila++;
            if (alternativa == null || alternativa.orden() == null) {
                errores.add("Fila " + fila + ": ingresar orden de visualización.");
                ordenesValidos = false;
            } else {
                try {
                    int orden = alternativa.orden().intValueExact();
                    if (orden < 1 || orden > datos.opciones().size() || !ordenes.add(orden)) ordenesValidos = false;
                } catch (ArithmeticException e) {
                    ordenesValidos = false;
                }
            }
            if (alternativa == null || vacio(alternativa.descripcion())) {
                errores.add("Fila " + fila + ": ingresar descripción de la alternativa.");
            } else {
                String descripcion = normalizar(alternativa.descripcion());
                if (descripcion.length() > 200) errores.add("Fila " + fila + ": la descripción admite hasta 200 caracteres.");
                if (!descripciones.add(descripcion)) descripcionRepetida = true;
            }
        }
        if (!ordenesValidos) errores.add("El orden de visualización debe ser consecutivo, desde 1, sin repetirse.");
        if (descripcionRepetida) errores.add("La descripción de una alternativa está más de una vez en la opción de respuesta.");
    }

    @Override
    protected void verificarDuplicados(AltaOpcionRespuestaDTO datos, List<String> duplicados) {
        if (tipos.existeNombreTipoRespuesta(normalizar(datos.nombre()))) duplicados.add("El nombre de la opción de respuesta ya existe.");
    }

    @Override
    protected OpcionRespuestaDTO registrar(AltaOpcionRespuestaDTO datos) {
        var alternativas = datos.opciones().stream()
                .map(a -> new Item_respuesta(null, a.orden().intValueExact(), normalizar(a.descripcion())))
                .sorted(Comparator.comparing(Item_respuesta::getOrden_visualizacion)).toList();
        var tipo = new Tipo_respuesta(null, normalizar(datos.nombre()), normalizar(datos.descripcion()), alternativas);
        Long id = tipos.guardarTipoRespuesta(tipo);
        for (var alternativa : alternativas) items.guardarItemRespuesta(id, alternativa);
        return representar(tipos.buscarTipoPorId(id)
                .orElseThrow(() -> new IllegalStateException("No se pudo recuperar la opción de respuesta creada.")));
    }

    private static String normalizarBusqueda(String texto) {
        return vacio(texto) ? "" : DIACRITICOS.matcher(Normalizer.normalize(normalizar(texto), Normalizer.Form.NFD)).replaceAll("");
    }

    private static OpcionRespuestaDTO representar(Tipo_respuesta tipo) {
        return new OpcionRespuestaDTO(tipo.getId_tipo_respuesta(), tipo.getNombre(), tipo.getDescripcion(),
                tipo.getItems().stream().map(i -> new ItemRespuestaDTO(i.getId_item_respuesta(), i.getOrden_visualizacion(), i.getDescripcion())).toList());
    }
}
