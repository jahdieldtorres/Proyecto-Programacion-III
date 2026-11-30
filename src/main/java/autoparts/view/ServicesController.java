package autoparts.view;

import autoparts.AppServices;
import autoparts.exception.InvalidDataException;
import autoparts.exception.PersistenceException;
import autoparts.model.Fee;
import autoparts.model.Status;
import autoparts.model.Workshop;
import autoparts.model.WorkshopService;
import autoparts.service.Session;
import autoparts.util.ImageStorage;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;

/**
 * Controlador de Servicios (Services.fxml).
 *
 * Muestra los talleres aliados activos con su foto, su descripción, sus
 * servicios y la tarifa vigente de cada uno. Cada taller tiene el botón
 * "Escribir por WhatsApp", igual que en el mapa, y cada servicio el botón
 * "Agendar" para pedir una cita (si es invitado, se abre la ventana
 * "Regístrate"). Solo llama a servicios a través de AppServices.
 *
 * Las tarjetas se reparten el ancho de la ventana: tres por fila si es
 * grande, dos si es mediana y una si es muy angosta. Crecen y se encogen
 * al cambiar el tamaño.
 *
 * @author Jahdiel Torres
 * @author Héctor Guevara (servicios y tarifas)
 */
public class ServicesController {

    /** Alto de la foto del taller (o del recuadro con el ícono si no tiene foto). */
    private static final double PHOTO_HEIGHT = 150;

    /** Ancho al que se carga la foto en memoria, para que una foto muy grande no pese de más. */
    private static final double PHOTO_LOAD_WIDTH = 800;

    /** Radio de la esquina de la tarjeta (borde de 1 px incluido), para recortar la foto. */
    private static final double CARD_RADIUS = 13;

    /** Desde este ancho de la cuadrícula caben tres tarjetas por fila. */
    private static final double THREE_COLUMNS_WIDTH = 1000;

    /** Desde este ancho caben dos tarjetas por fila; por debajo, una. */
    private static final double TWO_COLUMNS_WIDTH = 620;

    /** Claves donde el recuadro de la foto guarda la imagen que muestra, para recortarla al cambiar de ancho. */
    private static final String PHOTO_VIEW = "photoView";
    private static final String PHOTO_IMAGE = "photoImage";

    @FXML
    private GridPane workshopsBox;
    @FXML
    private Label lblMessage;

    /** Tarjetas ya armadas, en orden. Se reubican cuando cambia el número de columnas. */
    private final List<VBox> cards = new ArrayList<>();

    /** Número de columnas con el que están acomodadas las tarjetas ahora. */
    private int columns;

    /**
     * JavaFX llama este método automáticamente al cargar la pantalla.
     */
    @FXML
    private void initialize() {
        try {
            for (Workshop workshop : AppServices.partners().findAllWorkshops()) {
                if (workshop.getStatus() == Status.ACTIVO) {
                    cards.add(workshopCard(workshop));
                }
            }
        } catch (PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
        if (cards.isEmpty() && lblMessage.getText().isEmpty()) {
            lblMessage.setText("Todavía no hay talleres aliados con servicios.");
        }

        arrangeCards(columnsFor(workshopsBox.getWidth()));
        // Al agrandar o achicar la ventana, solo se reacomoda si cambia el número de columnas
        workshopsBox.widthProperty().addListener((observable, oldWidth, width) -> {
            int wanted = columnsFor(width.doubleValue());
            if (wanted != columns) {
                arrangeCards(wanted);
            }
        });
    }

    /**
     * Cuántas tarjetas caben por fila según el ancho disponible.
     */
    private int columnsFor(double width) {
        if (width <= 0) {
            return 2; // todavía no se ha medido la pantalla
        }
        if (width >= THREE_COLUMNS_WIDTH) {
            return 3;
        }
        return width >= TWO_COLUMNS_WIDTH ? 2 : 1;
    }

    /**
     * Acomoda las tarjetas en la cuadrícula. Cada columna ocupa el mismo
     * porcentaje del ancho, así las tarjetas llenan toda la fila y crecen
     * con la ventana.
     */
    private void arrangeCards(int newColumns) {
        columns = newColumns;
        workshopsBox.getChildren().clear();
        workshopsBox.getColumnConstraints().clear();
        for (int i = 0; i < columns; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / columns);
            column.setHgrow(Priority.ALWAYS);
            workshopsBox.getColumnConstraints().add(column);
        }
        for (int i = 0; i < cards.size(); i++) {
            workshopsBox.add(cards.get(i), i % columns, i / columns);
        }
    }

    /**
     * Tarjeta de un taller: foto, nombre, descripción, especialidad, dirección,
     * teléfono, la lista de sus servicios con tarifa y el botón de WhatsApp.
     */
    private VBox workshopCard(Workshop workshop) {
        Label name = new Label(workshop.getCompanyName());
        name.getStyleClass().add("offer-supplier");
        name.setWrapText(true);

        Label specialty = new Label(workshop.getSpecialty() + " · " + workshop.getBayCount() + " bahías");
        specialty.getStyleClass().add("badge-green");
        Label address = new Label(workshop.getAddress());
        address.getStyleClass().add("secondary-text");
        address.setWrapText(true);
        Label phone = new Label("Tel. " + workshop.getPhone());
        phone.getStyleClass().add("secondary-text");

        Label servicesTitle = new Label("Servicios");
        servicesTitle.getStyleClass().add("field-label");
        VBox servicesBox = new VBox(8);
        loadServices(workshop, servicesBox);

        Button whatsapp = new Button("Escribir por WhatsApp");
        whatsapp.getStyleClass().add("whatsapp-button");
        whatsapp.setOnAction(event -> openWhatsApp(workshop));

        VBox body = new VBox(8, name);
        // La descripción va justo debajo del nombre; si el taller no tiene, no se muestra
        if (workshop.getDescription() != null && !workshop.getDescription().isBlank()) {
            Label description = new Label(workshop.getDescription());
            description.getStyleClass().add("secondary-text");
            description.setWrapText(true);
            body.getChildren().add(description);
        }
        // El espacio flexible empuja el botón al fondo, para que queden alineados en la fila
        Region space = new Region();
        VBox.setVgrow(space, Priority.ALWAYS);
        body.getChildren().addAll(specialty, address, phone, servicesTitle, servicesBox, space, whatsapp);
        body.getStyleClass().add("service-card-body");
        VBox.setVgrow(body, Priority.ALWAYS);

        VBox card = new VBox(photo(workshop), body);
        card.getStyleClass().addAll("card", "workshop-card");
        // Sin ancho fijo: lo da la columna. El máximo grande deja que todas las de una fila midan lo mismo de alto
        card.setMinWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setMaxHeight(Double.MAX_VALUE);
        return card;
    }

    /**
     * Parte de arriba de la tarjeta: la foto del taller, recortada para llenar
     * el ancho. Si el taller no tiene foto (o el archivo no está), muestra el
     * ícono de llave como respaldo. Arriba a la derecha lleva el botón para
     * subir o cambiar la foto.
     */
    private StackPane photo(Workshop workshop) {
        StackPane box = new StackPane();
        box.setMinSize(0, PHOTO_HEIGHT);
        box.setPrefHeight(PHOTO_HEIGHT);
        box.setMaxHeight(PHOTO_HEIGHT);

        Button change = new Button();
        change.getStyleClass().add("photo-button");
        StackPane.setAlignment(change, Pos.TOP_RIGHT);
        StackPane.setMargin(change, new Insets(8));
        change.setOnAction(event -> changePhoto(workshop, box, change));

        // Un solo oyente: recorta la foto que esté mostrando el recuadro en ese momento
        box.widthProperty().addListener((observable, oldWidth, width) -> {
            if (box.getProperties().get(PHOTO_VIEW) instanceof ImageView view
                    && box.getProperties().get(PHOTO_IMAGE) instanceof Image image) {
                cover(view, image, width.doubleValue());
            }
        });
        showPhoto(box, workshop, change);

        // Recorte con las esquinas de arriba redondeadas, igual que la tarjeta.
        // Es más alto que la foto para que las esquinas de abajo queden rectas.
        Rectangle clip = new Rectangle();
        clip.setArcWidth(CARD_RADIUS * 2);
        clip.setArcHeight(CARD_RADIUS * 2);
        clip.setHeight(PHOTO_HEIGHT + CARD_RADIUS);
        clip.widthProperty().bind(box.widthProperty());
        box.setClip(clip);
        return box;
    }

    /**
     * Pone en el recuadro la foto actual del taller, o el ícono si no tiene.
     * Se usa al armar la tarjeta y otra vez después de subir una foto nueva.
     */
    private void showPhoto(StackPane box, Workshop workshop, Button change) {
        box.getChildren().clear();
        box.getStyleClass().removeAll("service-photo", "service-photo-empty");
        box.getProperties().remove(PHOTO_VIEW);
        box.getProperties().remove(PHOTO_IMAGE);

        Image image = loadPhoto(workshop);
        if (image == null) {
            box.getStyleClass().add("service-photo-empty");
            var icon = Icons.create(Icons.WRENCH);
            icon.setScaleX(2.4);
            icon.setScaleY(2.4);
            box.getChildren().add(icon);
            change.setText("Subir foto");
        } else {
            box.getStyleClass().add("service-photo");
            ImageView view = new ImageView(image);
            // Sin manejar por el layout: así la foto nunca impide que la tarjeta se achique
            view.setManaged(false);
            box.getProperties().put(PHOTO_VIEW, view);
            box.getProperties().put(PHOTO_IMAGE, image);
            cover(view, image, box.getWidth());
            box.getChildren().add(view);
            change.setText("Cambiar foto");
        }
        box.getChildren().add(change);
    }

    /**
     * Botón "Subir foto" / "Cambiar foto": abre el selector de archivos y guarda
     * la foto elegida (.jpg o .png) en el taller, con el mismo servicio que usa
     * el formulario de socios. Si es invitado, abre la ventana "Regístrate".
     */
    private void changePhoto(Workshop workshop, StackPane box, Button source) {
        if (!Session.requireAccount()) {
            GuestDialog.show(source);
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Elegir la foto del taller");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Fotos (*.jpg, *.jpeg, *.png)", "*.jpg", "*.jpeg", "*.png"));
        File file = chooser.showOpenDialog(source.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            AppServices.partners().changePhoto(workshop.getId(), file);
            // changePhoto guarda en la base; aquí se trae el nombre nuevo para volver a dibujar la foto
            AppServices.partners().findById(workshop.getId())
                    .ifPresent(updated -> workshop.setImageFile(updated.getImageFile()));
            lblMessage.setText("");
            showPhoto(box, workshop, source);
        } catch (InvalidDataException | PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
    }

    /**
     * Carga la foto del taller desde images/partners/. Devuelve null si el taller
     * no tiene foto, si el archivo no existe o si no se pudo leer.
     */
    private Image loadPhoto(Workshop workshop) {
        String fileName = workshop.getImageFile();
        if (!ImageStorage.exists(ImageStorage.PARTNERS_DIR, fileName)) {
            return null;
        }
        Path path = ImageStorage.resolve(ImageStorage.PARTNERS_DIR, fileName);
        Image image = new Image(path.toUri().toString(), PHOTO_LOAD_WIDTH, 0, true, true);
        return image.isError() ? null : image;
    }

    /**
     * Hace que la foto llene todo el recuadro sin deformarse: recorta lo que
     * sobra por los lados o por arriba y abajo, desde el centro.
     */
    private void cover(ImageView view, Image image, double width) {
        double imageWidth = image.getWidth();
        double imageHeight = image.getHeight();
        if (width <= 0 || imageWidth <= 0 || imageHeight <= 0) {
            return;
        }
        double boxRatio = width / PHOTO_HEIGHT;
        Rectangle2D visible;
        if (imageWidth / imageHeight > boxRatio) {
            double visibleWidth = imageHeight * boxRatio;
            visible = new Rectangle2D((imageWidth - visibleWidth) / 2, 0, visibleWidth, imageHeight);
        } else {
            double visibleHeight = imageWidth / boxRatio;
            visible = new Rectangle2D(0, (imageHeight - visibleHeight) / 2, imageWidth, visibleHeight);
        }
        view.setPreserveRatio(false);
        view.setViewport(visible);
        view.setFitWidth(width);
        view.setFitHeight(PHOTO_HEIGHT);
    }

    /**
     * Agrega una fila por cada servicio activo del taller. Si no tiene, avisa.
     */
    private void loadServices(Workshop workshop, VBox servicesBox) {
        try {
            List<WorkshopService> services = AppServices.serviceCatalog().findActiveByWorkshop(workshop.getId());
            for (WorkshopService service : services) {
                servicesBox.getChildren().add(serviceRow(workshop, service));
            }
            if (services.isEmpty()) {
                Label empty = new Label("Este taller todavía no tiene servicios publicados.");
                empty.getStyleClass().add("secondary-text");
                empty.setWrapText(true);
                servicesBox.getChildren().add(empty);
            }
        } catch (PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
    }

    /**
     * Fila de un servicio: nombre y descripción a la izquierda; tarifa vigente
     * y botón Agendar a la derecha.
     *
     * La columna de la derecha nunca se encoge (siempre mide lo que mide su
     * contenido), así el precio y el botón se leen completos. Lo que se
     * acomoda en varias líneas es la descripción de la izquierda.
     */
    private HBox serviceRow(Workshop workshop, WorkshopService service) {
        Label name = new Label(service.getName());
        name.setWrapText(true);
        VBox left = new VBox(2, name);
        if (service.getDescription() != null && !service.getDescription().isBlank()) {
            Label description = new Label(service.getDescription());
            description.getStyleClass().add("secondary-text");
            description.setWrapText(true);
            left.getChildren().add(description);
        }
        // La izquierda se lleva todo el espacio sobrante y es la que cede cuando falta
        HBox.setHgrow(left, Priority.ALWAYS);
        left.setMaxWidth(Double.MAX_VALUE);

        Label price = new Label(priceText(service));
        price.getStyleClass().add("product-price");
        price.setMinWidth(Region.USE_PREF_SIZE);

        Button schedule = new Button("Agendar");
        schedule.getStyleClass().add("secondary-button");
        schedule.setMinWidth(Region.USE_PREF_SIZE);
        schedule.setOnAction(event -> schedule(workshop, service, schedule));

        VBox right = new VBox(4, price, schedule);
        right.setAlignment(Pos.CENTER_RIGHT);
        right.setMinWidth(Region.USE_PREF_SIZE);

        HBox row = new HBox(10, left, right);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /**
     * Botón Agendar: abre el formulario de la cita. Si es invitado, abre la
     * ventana "Regístrate para comprar". Al agendar, lleva a Mis citas.
     */
    private void schedule(Workshop workshop, WorkshopService service, Button source) {
        if (!Session.requireAccount()) {
            GuestDialog.show(source);
            return;
        }
        Navigator.openForm("AppointmentForm.fxml", "Agendar cita",
                (AppointmentFormController form) -> form.setup(service, workshop.getCompanyName(),
                        DashboardController::openAppointments));
    }

    /**
     * Texto de la tarifa vigente del servicio, o "Consultar" si no tiene.
     */
    private String priceText(WorkshopService service) {
        try {
            return AppServices.fees().findCurrentByService(service.getId())
                    .map(Fee::getAmount)
                    .map(Formats::money)
                    .orElse("Consultar");
        } catch (PersistenceException e) {
            lblMessage.setText(e.getMessage());
            return "Consultar";
        }
    }

    private void openWhatsApp(Workshop workshop) {
        String text = "Hola " + workshop.getCompanyName()
                + ", te escribo desde ORIGEN. Quiero consultar por sus servicios.";
        if (!WhatsApp.open(workshop, text)) {
            lblMessage.setText("No se pudo abrir WhatsApp. Escribe al " + workshop.getPhone() + ".");
        }
    }
}
