package es.tracker.ui;

import es.tracker.ia.GeneradorService;
import es.tracker.servicio.ContactoService;
import es.tracker.servicio.EmpresaService;
import es.tracker.servicio.EntrevistaService;
import es.tracker.servicio.EstadisticasService;
import es.tracker.servicio.NotaService;
import es.tracker.servicio.OfertaService;

/**
 * Los servicios de la aplicacion. Se crean una vez al arrancar y el
 * {@link es.tracker.ui.comun.NavegadorEscenas} pasa a cada controlador los que necesita.
 *
 * @param ofertas      servicio de candidaturas
 * @param empresas     servicio de empresas
 * @param entrevistas  servicio de entrevistas
 * @param notas        servicio de notas de las candidaturas
 * @param contactos    servicio de contactos
 * @param estadisticas servicio de estadisticas
 * @param generador    generador de textos con IA (Ollama)
 */
public record Servicios(OfertaService ofertas, EmpresaService empresas, EntrevistaService entrevistas,
                        NotaService notas, ContactoService contactos, EstadisticasService estadisticas,
                        GeneradorService generador) {
}
