package autoparts;

import autoparts.view.Navigator;
import javafx.application.Application;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * Clase principal: arranca la aplicación ORIGEN - Portal de Repuestos.
 *
 * Más adelante, aquí se crearán los servicios pasándoles su DAO, por ejemplo:
 * new ComparatorService(new OfferFileDAO()).
 *
 * @author Jahdiel Torres
 */
public class Main extends Application {

    @Override
    public void start(Stage window) {
        Navigator.init(window);
        Navigator.goTo(Navigator.LOGIN);
        window.setTitle("ORIGEN | Portal de Repuestos");
        // Ícono del árbol en la ventana y en la barra de tareas (en vez del de Java)
        window.getIcons().add(new Image(Main.class.getResource("view/images/logo-icono.png").toExternalForm()));
        window.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
