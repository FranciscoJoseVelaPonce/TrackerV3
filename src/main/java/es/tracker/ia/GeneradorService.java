package es.tracker.ia;

import es.tracker.modelo.Contacto;
import es.tracker.modelo.Entrevista;
import es.tracker.modelo.Nota;
import es.tracker.modelo.Oferta;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Genera textos de apoyo a una candidatura con un modelo de IA (el GeneratorService
 * del proyecto de clase). Monta el prompt con los datos reales de la candidatura y se
 * lo pasa al {@link ProveedorModelo}. La llamada tarda varios segundos, asi que la
 * interfaz la tiene que hacer en segundo plano.
 */
public class GeneradorService {

    private static final int MAXIMO_NOTAS = 5;

    private final ProveedorModelo proveedor;

    /**
     * Crea el generador con el modelo que se va a usar.
     *
     * @param proveedor proveedor del modelo de IA
     */
    public GeneradorService(ProveedorModelo proveedor) {
        this.proveedor = proveedor;
    }

    /**
     * Nombre del modelo que se usa, para enseñarlo en la interfaz.
     *
     * @return por ejemplo "llama3.2"
     */
    public String getNombreModelo() {
        return proveedor.getNombreModelo();
    }

    /**
     * Genera una carta de presentacion para una candidatura.
     *
     * @param oferta      la candidatura, con su empresa
     * @param entrevistas las entrevistas de la candidatura
     * @param notas       las notas de la candidatura, de la mas reciente a la mas antigua
     * @param contactos   los contactos que tenemos en la empresa
     * @return el texto de la carta
     * @throws AsistenteIaException si el modelo no responde o no devuelve texto
     */
    public String generarCartaPresentacion(Oferta oferta, List<Entrevista> entrevistas, List<Nota> notas,
                                           List<Contacto> contactos) {
        return proveedor.chat("""
                Eres un asistente de búsqueda de empleo.
                Quiero que crees una carta de presentación en español para esta oferta de empleo.
                No inventes datos que no aparezcan aquí: si falta algo (nombre del candidato, años de \
                experiencia, estudios), deja un marcador entre corchetes, por ejemplo [Tu nombre].

                Puesto: "%s"
                Empresa: "%s" (sector %s)
                Descripción de la oferta: "%s"
                Salario anual: %s
                Estado del proceso: %s
                Entrevistas: %s
                Notas del candidato: %s
                Persona de contacto en la empresa: %s

                La carta de presentación debe tener este formato:
                    - Saludo (a la persona de contacto si la hay)
                    - Quién soy (1 párrafo)
                    - Por qué contratarme (1 párrafo)
                    - Solicitud de entrevista o llamada (1 párrafo)

                Respóndeme exclusivamente el texto de la carta, sin explicaciones.
                """.formatted(
                oferta.getTitulo(),
                oferta.getEmpresa().getNombre(),
                oferta.getEmpresa().getSector(),
                oferta.getDescripcion().isEmpty() ? "no disponible" : oferta.getDescripcion(),
                oferta.getSalario() == null ? "no indicado"
                        : NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-ES")).format(oferta.getSalario()) + " €",
                oferta.getEstado().texto(),
                entrevistas.isEmpty() ? "ninguna todavía" : entrevistas.stream()
                        .map(entrevista -> entrevista.getTipo().texto() + " (" + entrevista.getResultado().texto() + ")")
                        .collect(Collectors.joining(", ")),
                notas.isEmpty() ? "ninguna" : notas.stream()
                        .limit(MAXIMO_NOTAS)
                        .map(Nota::getContenido)
                        .collect(Collectors.joining(" | ")),
                contactos.isEmpty() ? "no hay" : contactos.stream()
                        .map(contacto -> contacto.getPuesto().isEmpty() ? contacto.getNombre()
                                : contacto.getNombre() + ", " + contacto.getPuesto())
                        .collect(Collectors.joining("; "))));
    }
}
