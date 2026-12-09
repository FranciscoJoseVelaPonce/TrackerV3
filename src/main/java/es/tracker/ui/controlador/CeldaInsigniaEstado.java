package es.tracker.ui.controlador;

import es.tracker.modelo.Estado;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;

/**
 * Celda de tabla que enseña el estado de una candidatura como una insignia
 * con el color del manual de estilo.
 *
 * @param <S> tipo de las filas de la tabla
 */
public class CeldaInsigniaEstado<S> extends TableCell<S, Estado> {

    private final Label insignia = new Label();

    /**
     * Crea la celda.
     */
    public CeldaInsigniaEstado() {
        insignia.getStyleClass().add("insignia");
    }

    @Override
    protected void updateItem(Estado estado, boolean vacia) {
        super.updateItem(estado, vacia);
        if (vacia || estado == null) {
            setGraphic(null);
            return;
        }
        insignia.setText(estado.toString());
        insignia.getStyleClass().removeIf(clase -> clase.startsWith("estado-"));
        insignia.getStyleClass().add("estado-" + estado.texto());
        setGraphic(insignia);
    }
}
