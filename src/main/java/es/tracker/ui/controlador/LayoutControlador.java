package es.tracker.ui.controlador;

import es.tracker.ui.comun.NavegadorEscenas;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Controlador de la ventana principal: el menu lateral cambia la vista que se
 * ve en la zona central.
 */
public class LayoutControlador implements Initializable {

    @FXML
    private ToggleGroup grupoMenu;
    @FXML
    private StackPane zonaCentral;

    /**
     * Se ejecuta al cargar el FXML. Impide que el menu se quede sin ninguna opcion marcada.
     *
     * @param location  ubicacion del FXML
     * @param resources recursos de la vista, o null
     */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        grupoMenu.selectedToggleProperty().addListener((observable, anterior, nuevo) -> {
            if (nuevo == null) {
                anterior.setSelected(true);
            }
        });
    }

    /**
     * Devuelve la zona central donde el navegador carga cada vista.
     *
     * @return el contenedor central
     */
    public StackPane getZonaCentral() {
        return zonaCentral;
    }

    /**
     * Abre el listado de candidaturas.
     *
     * @param actionEvent evento del boton del menu
     */
    @FXML
    public void onCandidaturas(ActionEvent actionEvent) {
        NavegadorEscenas.navegarA("ofertas.fxml", "Candidaturas");
    }

    /**
     * Abre la gestion de empresas.
     *
     * @param actionEvent evento del boton del menu
     */
    @FXML
    public void onEmpresas(ActionEvent actionEvent) {
        NavegadorEscenas.navegarA("empresas.fxml", "Empresas");
    }

    /**
     * Abre la gestion de entrevistas.
     *
     * @param actionEvent evento del boton del menu
     */
    @FXML
    public void onEntrevistas(ActionEvent actionEvent) {
        NavegadorEscenas.navegarA("entrevistas.fxml", "Entrevistas");
    }

    /**
     * Abre la gestion de contactos.
     *
     * @param actionEvent evento del boton del menu
     */
    @FXML
    public void onContactos(ActionEvent actionEvent) {
        NavegadorEscenas.navegarA("contactos.fxml", "Contactos");
    }

    /**
     * Abre el panel de estadisticas.
     *
     * @param actionEvent evento del boton del menu
     */
    @FXML
    public void onEstadisticas(ActionEvent actionEvent) {
        NavegadorEscenas.navegarA("estadisticas.fxml", "Estadísticas");
    }
}
