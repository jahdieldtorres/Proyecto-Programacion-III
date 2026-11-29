package autoparts.view;

import autoparts.AppServices;
import autoparts.exception.InvalidDataException;
import autoparts.exception.PersistenceException;
import autoparts.model.CatalogItem;
import autoparts.model.Component;
import autoparts.model.ComparisonCriterion;
import autoparts.model.Engine;
import autoparts.model.Offer;
import autoparts.model.Partner;
import autoparts.model.PriceChange;
import autoparts.model.Rim;
import autoparts.model.Tire;
import autoparts.model.Transmission;
import autoparts.model.Vehicle;
import autoparts.service.Session;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.event.Event;
import javafx.scene.control.Spinner;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Controlador de la página de una oferta (OfferDetail.fxml).
 *
 * Se abre al hacer clic en una oferta del detalle de un repuesto. Muestra la
 * galería de fotos de la oferta, su precio, condición, garantía y entrega, la
 * ficha técnica según el tipo de repuesto, los vehículos compatibles, el
 * historial de precio, los datos del almacén (con botones para ver su
 * ubicación en el mapa y escribirle por WhatsApp) y las otras ofertas del mismo
 * repuesto para comparar. Desde aquí también se agrega al carrito.
 *
 * Cada sección que depende de la base de datos se carga por separado: si una
 * falla, las demás se siguen mostrando.
 *
 * @author Héctor Guevara
 */
public class OfferDetailController {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Oferta y repuesto que se van a mostrar. Los deja listos la pantalla anterior. */
    private static CatalogItem pendingItem;
    private static Offer pendingOffer;

    @FXML
    private VBox pageBox;

    private CatalogItem item;
    private Offer offer;
    private Label lblMessage;
    private ImageView bigPhoto;

    public static void setOffer(CatalogItem selectedItem, Offer selectedOffer) {
        pendingItem = selectedItem;
        pendingOffer = selectedOffer;
    }

    @FXML
    private void initialize() {
        item = pendingItem;
        offer = pendingOffer;
        if (item == null || offer == null) {
            pageBox.getChildren().add(new Label("Elige una oferta en el detalle de un repuesto."));
            return;
        }
        lblMessage = new Label();
        lblMessage.setWrapText(true);

        pageBox.getChildren().add(topSection());
        addSection(descriptionSection());
        addSection(specsSection());
        addSection(vehiclesSection());
        addSection(priceHistorySection());
        addSection(supplierSection());
        addSection(otherOffersSection());
    }

    /** Agrega una sección solo si se pudo armar (null = no hay nada que mostrar). */
    private void addSection(VBox section) {
        if (section != null) {
            pageBox.getChildren().add(section);
        }
    }

    // ---------- Parte de arriba: galería y compra ----------

    private HBox topSection() {
        HBox top = new HBox(24, gallery(), buyBox());
        top.setAlignment(Pos.TOP_LEFT);
        return top;
    }

    /**
     * Galería: foto grande y, debajo, miniaturas. Si la oferta no tiene fotos
     * propias, se usa la del repuesto.
     */
    private VBox gallery() {
        List<String> urls = new ArrayList<>();
        try {
            urls.addAll(AppServices.inventoryImages().findAllImageUrls(offer.getItem().getId()));
        } catch (PersistenceException e) {
            // Si falla la consulta, se usa la foto del repuesto.
        }
        if (urls.isEmpty() && item.getImageUrl() != null) {
            urls.add(item.getImageUrl());
        }

        StackPane frame = new StackPane();
        frame.setMinSize(420, 300);
        frame.setPrefSize(420, 300);
        frame.setMaxSize(420, 300);
        frame.getStyleClass().add("product-photo");
        bigPhoto = new ImageView();
        bigPhoto.setFitWidth(404);
        bigPhoto.setFitHeight(284);
        bigPhoto.setPreserveRatio(true);
        if (urls.isEmpty()) {
            Label noPhoto = new Label("Sin foto");
            noPhoto.getStyleClass().add("secondary-text");
            frame.getChildren().add(noPhoto);
        } else {
            bigPhoto.setImage(new Image(urls.get(0), 404, 284, true, true, true));
            frame.getChildren().add(bigPhoto);
        }

        VBox box = new VBox(10, frame);
        if (urls.size() > 1) {
            HBox thumbs = new HBox(8);
            for (String url : urls) {
                ImageView thumb = new ImageView(new Image(url, 72, 72, true, true, true));
                thumb.setFitWidth(72);
                thumb.setFitHeight(72);
                thumb.setPreserveRatio(true);
                StackPane cell = new StackPane(thumb);
                cell.setMinSize(76, 76);
                cell.setPrefSize(76, 76);
                cell.getStyleClass().add("product-photo");
                cell.setStyle("-fx-cursor: hand;");
                cell.setOnMouseClicked(event ->
                        bigPhoto.setImage(new Image(url, 404, 284, true, true, true)));
                thumbs.getChildren().add(cell);
            }
            box.getChildren().add(thumbs);
        }
        return box;
    }

    /** Datos de la compra: nombre, precio, condiciones, cantidad y botón de agregar. */
    private VBox buyBox() {
        Component component = item.getComponent();
        Label brand = new Label(component.getBrand().getName().toUpperCase());
        brand.getStyleClass().add("product-brand");
        Label name = new Label(component.getName());
        name.getStyleClass().add("section-title");
        name.setWrapText(true);
        Label reference = new Label(component.getReference());
        reference.getStyleClass().add("reference-chip");

        Label price = new Label(Formats.money(offer.getPrice()));
        price.getStyleClass().add("product-price");
        Label shipping = new Label("+ envío " + Formats.money(offer.getShippingCost())
                + " · Total " + Formats.money(offer.getTotalCost()));
        shipping.getStyleClass().add("secondary-text");

        Label condition = new Label(Formats.condition(offer.getCondition()));
        condition.getStyleClass().add("badge-blue");
        Label warranty = new Label("Garantía " + offer.getWarrantyMonths() + " meses");
        warranty.getStyleClass().add("badge-gray");
        Label delivery = new Label("Llega en " + offer.getDeliveryDays()
                + (offer.getDeliveryDays() == 1 ? " día" : " días"));
        delivery.getStyleClass().add("badge-amber");
        HBox badges = new HBox(8, condition, warranty, delivery);

        Label stock = new Label(offer.getStock() + " disponibles");
        stock.getStyleClass().add("secondary-text");

        Spinner<Integer> quantity = new Spinner<>(1, Math.max(1, offer.getStock()), 1);
        quantity.setPrefWidth(90);
        Button add = new Button("Agregar al carrito");
        add.getStyleClass().add("action-button");
        add.setOnAction(event -> addToCart(quantity.getValue()));
        HBox buy = new HBox(12, quantity, add);
        buy.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(10, brand, name, reference, price, shipping, badges, stock, buy, lblMessage);
        box.getStyleClass().add("card");
        box.setPadding(new Insets(20));
        HBox.setHgrow(box, Priority.ALWAYS);
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    // ---------- Secciones ----------

    private VBox descriptionSection() {
        String offerText = offer.getDescription();
        String componentText = item.getComponent().getDescription();
        boolean hasOffer = offerText != null && !offerText.isBlank();
        boolean hasComponent = componentText != null && !componentText.isBlank();
        if (!hasOffer && !hasComponent) {
            return null;
        }
        VBox section = section("Descripción");
        if (hasOffer) {
            section.getChildren().add(wrapped(offerText));
        }
        if (hasComponent) {
            section.getChildren().add(wrapped(componentText));
        }
        return section;
    }

    /** Ficha técnica: cambia según el tipo de repuesto (llanta, rin, motor o transmisión). */
    private VBox specsSection() {
        Component component = item.getComponent();
        Map<String, String> specs = new LinkedHashMap<>();
        specs.put("Categoría", component.getCategory().getName());
        specs.put("Procedencia", component.getOrigin());
        if (component instanceof Tire tire) {
            specs.put("Ancho", tire.getWidthMm() + " mm");
            specs.put("Perfil", String.valueOf(tire.getProfile()));
            specs.put("Diámetro", tire.getDiameterInches() + " pulgadas");
            specs.put("Índice de carga", String.valueOf(tire.getLoadIndex()));
            specs.put("Índice de velocidad", tire.getSpeedIndex());
        } else if (component instanceof Rim rim) {
            specs.put("Diámetro", rim.getDiameterInches() + " pulgadas");
            specs.put("Ancho", rim.getWidthInches() + " pulgadas");
            specs.put("PCD", rim.getPcd());
            specs.put("Material", String.valueOf(rim.getMaterial()));
        } else if (component instanceof Engine engine) {
            specs.put("Cilindrada", engine.getDisplacementCc() + " cc");
            specs.put("Cilindros", String.valueOf(engine.getCylinders()));
            specs.put("Combustible", String.valueOf(engine.getFuel()));
            specs.put("Potencia", engine.getHorsepower() + " HP");
        } else if (component instanceof Transmission transmission) {
            specs.put("Tipo", String.valueOf(transmission.getTransmissionType()));
            specs.put("Velocidades", String.valueOf(transmission.getNumberOfSpeeds()));
        }
        GridPane grid = new GridPane();
        grid.setHgap(32);
        grid.setVgap(8);
        int row = 0;
        for (Map.Entry<String, String> spec : specs.entrySet()) {
            Label key = new Label(spec.getKey());
            key.getStyleClass().add("secondary-text");
            grid.add(key, 0, row);
            grid.add(new Label(spec.getValue()), 1, row);
            row++;
        }
        VBox section = section("Ficha técnica");
        section.getChildren().add(grid);
        return section;
    }

    private VBox vehiclesSection() {
        VBox section = section("Vehículos compatibles");
        try {
            List<Vehicle> vehicles = AppServices.vehicles()
                    .findCompatibleVehicles(item.getComponent().getId());
            if (vehicles.isEmpty()) {
                section.getChildren().add(muted("Compatibilidad por confirmar con el almacén."));
                return section;
            }
            FlowPane flow = new FlowPane(8, 8);
            for (Vehicle vehicle : vehicles) {
                Label chip = new Label(vehicle.getBrand().getName() + " " + vehicle.getModelName()
                        + " " + vehicle.getYearRelease());
                chip.getStyleClass().add("badge-gray");
                flow.getChildren().add(chip);
            }
            section.getChildren().add(flow);
        } catch (InvalidDataException | PersistenceException e) {
            section.getChildren().add(muted("No se pudo cargar la compatibilidad."));
        }
        return section;
    }

    /** Historial de precio: una línea con el precio inicial y cada cambio. */
    private VBox priceHistorySection() {
        VBox section = section("Historial de precio");
        try {
            List<PriceChange> changes = AppServices.priceHistory().findByInventory(offer.getItem().getId());
            if (changes.isEmpty()) {
                section.getChildren().add(muted("El precio de esta oferta no ha cambiado."));
                return section;
            }
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.getData().add(new XYChart.Data<>("Inicial", changes.get(0).oldPrice()));
            for (PriceChange change : changes) {
                series.getData().add(new XYChart.Data<>(
                        change.date().format(DATE_FORMAT), change.newPrice()));
            }
            NumberAxis yAxis = new NumberAxis();
            yAxis.setForceZeroInRange(false);
            yAxis.setLabel("Pesos");
            LineChart<String, Number> chart = new LineChart<>(new CategoryAxis(), yAxis);
            chart.setLegendVisible(false);
            chart.setAnimated(false);
            chart.setPrefHeight(240);
            chart.setMinHeight(240);
            chart.getData().add(series);
            section.getChildren().add(chart);
        } catch (PersistenceException e) {
            section.getChildren().add(muted("No se pudo cargar el historial de precio."));
        }
        return section;
    }

    /** Datos del almacén que hace la oferta, con sus botones de mapa y WhatsApp. */
    private VBox supplierSection() {
        Partner supplier = offer.getSupplier();
        VBox section = section("Almacén");

        StackPane photo = new StackPane();
        photo.setMinSize(120, 120);
        photo.setPrefSize(120, 120);
        photo.setMaxSize(120, 120);
        photo.getStyleClass().add("product-photo");
        String photoUrl = AppServices.partners().findPhotoUrl(supplier);
        if (photoUrl == null) {
            Label noPhoto = new Label("Sin foto");
            noPhoto.getStyleClass().add("secondary-text");
            photo.getChildren().add(noPhoto);
        } else {
            ImageView view = new ImageView(new Image(photoUrl, 116, 116, true, true, true));
            view.setFitWidth(116);
            view.setFitHeight(116);
            view.setPreserveRatio(true);
            photo.getChildren().add(view);
        }

        Label name = new Label(supplier.getCompanyName());
        name.getStyleClass().add("offer-supplier");
        VBox info = new VBox(6, name);
        String description = supplier.getDescription();
        if (description != null && !description.isBlank()) {
            info.getChildren().add(wrapped(description));
        }
        Label address = new Label(supplier.getAddress());
        address.getStyleClass().add("secondary-text");
        address.setWrapText(true);
        info.getChildren().add(address);

        Button map = new Button("Ver en el mapa");
        map.getStyleClass().add("action-button");
        map.setOnAction(event -> DashboardController.openMapAt(supplier));
        Button whatsapp = new Button("Escribir por WhatsApp");
        whatsapp.getStyleClass().add("whatsapp-button");
        whatsapp.setOnAction(event -> {
            String text = "Hola " + supplier.getCompanyName() + ", me interesa " + item.getComponent().getName()
                    + " que vi en ORIGEN.";
            if (!WhatsApp.open(supplier, text)) {
                showMessage("No se pudo abrir WhatsApp. Escribe al " + supplier.getPhone() + ".", true);
            }
        });
        HBox buttons = new HBox(10, map, whatsapp);
        info.getChildren().add(buttons);
        HBox.setHgrow(info, Priority.ALWAYS);

        HBox row = new HBox(16, photo, info);
        row.setAlignment(Pos.TOP_LEFT);
        section.getChildren().add(row);
        return section;
    }

    /** Las otras ofertas del mismo repuesto, de la más barata a la más cara. */
    private VBox otherOffersSection() {
        try {
            List<Offer> others = AppServices.comparator()
                    .compare(item.getComponent().getId(), ComparisonCriterion.PRICE);
            others.removeIf(other -> other.getItem().getId() == offer.getItem().getId());
            if (others.isEmpty()) {
                return null;
            }
            VBox section = section("Otras ofertas del mismo repuesto");
            for (Offer other : others) {
                section.getChildren().add(otherOfferRow(other));
            }
            return section;
        } catch (InvalidDataException | PersistenceException e) {
            return null;
        }
    }

    private HBox otherOfferRow(Offer other) {
        Label supplier = new Label(other.getSupplierName());
        supplier.getStyleClass().add("offer-supplier");
        Label details = new Label(Formats.condition(other.getCondition())
                + " · Garantía " + other.getWarrantyMonths() + " meses"
                + " · Entrega en " + other.getDeliveryDays() + " días");
        details.getStyleClass().add("secondary-text");
        VBox left = new VBox(4, supplier, details);
        Label price = new Label(Formats.money(other.getPrice()));
        price.getStyleClass().add("product-price");
        Label shipping = new Label("+ envío " + Formats.money(other.getShippingCost()));
        shipping.getStyleClass().add("secondary-text");
        VBox priceBox = new VBox(2, price, shipping);
        priceBox.setAlignment(Pos.CENTER_RIGHT);
        Button view = new Button("Ver oferta");
        view.getStyleClass().add("link-button");
        view.setOnAction(event -> DashboardController.openOffer(item, other));

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox row = new HBox(16, left, space, priceBox, view);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().addAll("card", "offer-row");
        row.setStyle("-fx-cursor: hand;");
        row.setOnMouseClicked(event -> {
            if (!clickedControl(event, row)) {
                DashboardController.openOffer(item, other);
            }
        });
        return row;
    }

    // ---------- Acciones ----------

    private void addToCart(int quantity) {
        if (!Session.requireAccount()) {
            GuestDialog.show(lblMessage);
            return;
        }
        Session.getCart().add(offer, quantity);
        DashboardController.refreshCartCount();
        showMessage("Agregado al carrito: " + quantity + " × " + item.getComponent().getName()
                + " de " + offer.getSupplierName() + ".", false);
    }

    private void showMessage(String text, boolean error) {
        lblMessage.getStyleClass().removeAll("error-message", "success-message");
        lblMessage.getStyleClass().add(error ? "error-message" : "success-message");
        lblMessage.setText(text);
    }

    @FXML
    private void back() {
        if (item != null) {
            DashboardController.openDetail(item);
        } else {
            DashboardController.openCatalogWith("");
        }
    }

    /**
     * Indica si el clic cayó sobre un botón o un selector de cantidad dentro de
     * la fila. Así, hacer clic en la fila abre la oferta, pero usar un botón de
     * la fila no la abre.
     *
     * @param event evento del clic
     * @param row   fila que recibe el clic
     * @return true si el clic fue sobre un control (botón o selector)
     */
    static boolean clickedControl(Event event, Node row) {
        Object target = event.getTarget();
        Node node = target instanceof Node ? (Node) target : null;
        while (node != null && node != row) {
            if (node instanceof ButtonBase || node instanceof Spinner) {
                return true;
            }
            node = node.getParent();
        }
        return false;
    }

    // ---------- Ayudas de armado ----------

    private VBox section(String title) {
        Label heading = new Label(title);
        heading.getStyleClass().add("card-title");
        VBox box = new VBox(10, heading);
        box.getStyleClass().add("card");
        box.setPadding(new Insets(16, 20, 18, 20));
        return box;
    }

    private Label wrapped(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        return label;
    }

    private Label muted(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("secondary-text");
        label.setWrapText(true);
        return label;
    }
}
