package autoparts.view;

import autoparts.AppServices;
import autoparts.exception.InvalidDataException;
import autoparts.exception.PersistenceException;
import autoparts.model.CatalogItem;
import autoparts.model.ComparisonCriterion;
import autoparts.model.Component;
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
import java.util.List;
import java.util.Locale;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * Controlador de la página de una oferta (OfferDetail.fxml).
 *
 * Muestra todo lo que el cliente necesita para decidir una compra: galería de
 * fotos, condiciones (garantía, entrega, envío), ficha técnica según el tipo
 * de repuesto, vehículos compatibles, historial de precio, datos del almacén
 * (con el mapa y WhatsApp) y las otras ofertas del mismo repuesto para
 * comparar. Cada bloque se carga por separado: si uno falla, los demás se
 * siguen mostrando.
 *
 * Se abre desde ComponentDetailController con DashboardController.openOffer.
 *
 * @author Héctor Guevara
 */
public class OfferDetailController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.of("es", "CO"));

    /** Repuesto y oferta que se van a mostrar. Los deja listos la pantalla anterior. */
    private static CatalogItem pendingItem;
    private static Offer pendingOffer;

    @FXML
    private Label lblMessage;
    @FXML
    private ImageView imgMain;
    @FXML
    private Label lblNoPhoto;
    @FXML
    private FlowPane thumbsBox;
    @FXML
    private Label lblBrand;
    @FXML
    private Label lblName;
    @FXML
    private Label lblReference;
    @FXML
    private Label lblCondition;
    @FXML
    private Label lblCompatibility;
    @FXML
    private Label lblSupplier;
    @FXML
    private Label lblOfferDescription;
    @FXML
    private Label lblPrice;
    @FXML
    private Label lblShipping;
    @FXML
    private Label lblDelivery;
    @FXML
    private Label lblWarranty;
    @FXML
    private Label lblStock;
    @FXML
    private Spinner<Integer> spnQuantity;
    @FXML
    private Label lblTotal;
    @FXML
    private VBox descriptionCard;
    @FXML
    private Label lblComponentDescription;
    @FXML
    private VBox specsCard;
    @FXML
    private GridPane specsGrid;
    @FXML
    private VBox vehiclesCard;
    @FXML
    private FlowPane vehiclesBox;
    @FXML
    private VBox historyBox;
    @FXML
    private ImageView imgStore;
    @FXML
    private Label lblStoreNoPhoto;
    @FXML
    private Label lblStoreName;
    @FXML
    private Label lblStoreDescription;
    @FXML
    private Label lblStoreAddress;
    @FXML
    private VBox othersBox;

    private CatalogItem item;
    private Offer offer;

    /**
     * Deja listo el repuesto y la oferta que mostrará la pantalla.
     *
     * @param selected repuesto al que pertenece la oferta
     * @param chosen   oferta que se quiere ver
     */
    public static void setOffer(CatalogItem selected, Offer chosen) {
        pendingItem = selected;
        pendingOffer = chosen;
    }

    /**
     * JavaFX llama este método automáticamente al cargar la pantalla.
     */
    @FXML
    private void initialize() {
        item = pendingItem;
        offer = pendingOffer;
        if (item == null || offer == null) {
            lblName.setText("Elige una oferta en el detalle de un repuesto.");
            return;
        }
        showSummary();
        showGallery();
        showDescription();
        showSpecs();
        showVehicles();
        showPriceHistory();
        showStore();
        showOtherOffers();
    }

    // ---------- Resumen y condiciones ----------

    /**
     * Nombre del repuesto, etiquetas, precio, entrega, garantía y cantidad.
     */
    private void showSummary() {
        Component component = item.getComponent();
        lblBrand.setText(component.getBrand().getName().toUpperCase());
        lblName.setText(component.getName());
        lblReference.setText(component.getReference());
        lblCondition.setText(Formats.condition(offer.getCondition()));
        lblSupplier.setText("Vendido por " + offer.getSupplierName());

        String description = offer.getDescription();
        boolean hasDescription = description != null && !description.isBlank();
        lblOfferDescription.setText(hasDescription ? description : "");
        lblOfferDescription.setVisible(hasDescription);
        lblOfferDescription.setManaged(hasDescription);

        if (item.getCompatible() == null) {
            lblCompatibility.setVisible(false);
            lblCompatibility.setManaged(false);
        } else if (item.isCompatible()) {
            lblCompatibility.setText("✓ Compatible con tu " + Session.getVehicle().getModelName());
            lblCompatibility.getStyleClass().add("badge-blue");
        } else {
            lblCompatibility.setText("Compatibilidad por confirmar");
            lblCompatibility.getStyleClass().add("badge-gray");
        }

        lblPrice.setText(Formats.money(offer.getPrice()));
        lblShipping.setText("+ envío " + Formats.money(offer.getShippingCost()));
        lblDelivery.setText("Llega en " + offer.getDeliveryDays()
                + (offer.getDeliveryDays() == 1 ? " día" : " días"));
        lblWarranty.setText("Garantía de " + offer.getWarrantyMonths()
                + (offer.getWarrantyMonths() == 1 ? " mes" : " meses"));
        lblStock.setText(offer.getStock() + " disponibles");

        spnQuantity.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, offer.getStock(), 1));
        spnQuantity.valueProperty().addListener((observable, before, now) -> showTotal());
        showTotal();
    }

    /**
     * Total de la compra con la cantidad elegida: precio por unidad más el envío.
     */
    private void showTotal() {
        Integer quantity = spnQuantity.getValue();
        int units = quantity == null ? 1 : quantity;
        lblTotal.setText("Total: " + Formats.money(offer.getPrice() * units + offer.getShippingCost()));
    }

    // ---------- Galería ----------

    /**
     * Foto grande con sus miniaturas. Si la oferta no tiene fotos propias se
     * usa la del repuesto; si tampoco hay, queda el texto "Sin foto".
     */
    private void showGallery() {
        List<String> urls = new ArrayList<>();
        try {
            urls.addAll(AppServices.inventoryImages().findAllImageUrls(offer.getItem().getId()));
        } catch (PersistenceException e) {
            // Si falla la consulta, se usa la foto del repuesto.
        }
        if (urls.isEmpty() && item.getImageUrl() != null) {
            urls.add(item.getImageUrl());
        }
        if (urls.isEmpty()) {
            return;
        }
        showMainPhoto(urls.get(0));
        if (urls.size() > 1) {
            for (String url : urls) {
                thumbsBox.getChildren().add(thumbnail(url));
            }
        }
    }

    private void showMainPhoto(String url) {
        imgMain.setImage(new Image(url, 386, 280, true, true, true));
        lblNoPhoto.setVisible(false);
    }

    /**
     * Miniatura que, al hacer clic, pasa a ser la foto grande.
     */
    private StackPane thumbnail(String url) {
        ImageView view = new ImageView(new Image(url, 64, 64, true, true, true));
        view.setFitWidth(64);
        view.setFitHeight(64);
        view.setPreserveRatio(true);
        StackPane box = new StackPane(view);
        box.setMinSize(68, 68);
        box.setPrefSize(68, 68);
        box.setMaxSize(68, 68);
        box.getStyleClass().add("product-photo");
        box.setCursor(Cursor.HAND);
        box.setOnMouseClicked(event -> showMainPhoto(url));
        return box;
    }

    // ---------- Descripción y ficha técnica ----------

    private void showDescription() {
        String description = item.getComponent().getDescription();
        boolean hasDescription = description != null && !description.isBlank();
        lblComponentDescription.setText(hasDescription ? description : "");
        descriptionCard.setVisible(hasDescription);
        descriptionCard.setManaged(hasDescription);
    }

    /**
     * Ficha técnica según el tipo de repuesto: llanta, rin, motor o transmisión.
     * Los datos generales (categoría y procedencia) salen siempre.
     */
    private void showSpecs() {
        Component component = item.getComponent();
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Categoría", component.getCategory().getName()});
        rows.add(new String[]{"Procedencia", component.getOrigin()});
        if (component instanceof Tire tire) {
            rows.add(new String[]{"Ancho", tire.getWidthMm() + " mm"});
            rows.add(new String[]{"Perfil", String.valueOf(tire.getProfile())});
            rows.add(new String[]{"Diámetro del rin", tire.getDiameterInches() + " pulgadas"});
            rows.add(new String[]{"Índice de carga", String.valueOf(tire.getLoadIndex())});
            rows.add(new String[]{"Índice de velocidad", tire.getSpeedIndex()});
        } else if (component instanceof Rim rim) {
            rows.add(new String[]{"Diámetro", rim.getDiameterInches() + " pulgadas"});
            rows.add(new String[]{"Ancho", rim.getWidthInches() + " pulgadas"});
            rows.add(new String[]{"PCD", rim.getPcd()});
            rows.add(new String[]{"Material", rim.getMaterial().getDisplayName()});
        } else if (component instanceof Engine engine) {
            rows.add(new String[]{"Cilindrada", engine.getDisplacementCc() + " cc"});
            rows.add(new String[]{"Cilindros", String.valueOf(engine.getCylinders())});
            rows.add(new String[]{"Combustible", engine.getFuel().getDisplayName()});
            rows.add(new String[]{"Potencia", engine.getHorsepower() + " HP"});
        } else if (component instanceof Transmission transmission) {
            rows.add(new String[]{"Tipo", transmission.getTransmissionType().getDisplayName()});
            rows.add(new String[]{"Velocidades", String.valueOf(transmission.getNumberOfSpeeds())});
        }

        int index = 0;
        for (String[] row : rows) {
            Label name = new Label(row[0]);
            name.getStyleClass().add("secondary-text");
            Label value = new Label(row[1]);
            specsGrid.add(name, 0, index);
            specsGrid.add(value, 1, index);
            index++;
        }
    }

    // ---------- Vehículos compatibles ----------

    private void showVehicles() {
        try {
            List<Vehicle> vehicles = AppServices.offerDetails().findCompatibleVehicles(item.getComponent().getId());
            if (vehicles.isEmpty()) {
                vehiclesBox.getChildren().add(secondary("Aún no hay vehículos registrados como compatibles."));
            }
            for (Vehicle vehicle : vehicles) {
                Label chip = new Label(vehicle.getBrand().getName() + " " + vehicle.getModelName()
                        + " " + vehicle.getYearRelease());
                chip.getStyleClass().add("badge-gray");
                vehiclesBox.getChildren().add(chip);
            }
        } catch (PersistenceException e) {
            vehiclesBox.getChildren().add(secondary("No se pudo cargar la compatibilidad."));
        }
    }

    // ---------- Historial de precio ----------

    /**
     * Gráfica de línea con el precio a lo largo del tiempo. El historial lo
     * llena un disparador de la base de datos cuando cambia el precio, así que
     * una oferta que nunca ha cambiado de precio no tiene puntos.
     */
    private void showPriceHistory() {
        try {
            List<PriceChange> changes = AppServices.offerDetails().findPriceHistory(offer.getItem().getId());
            if (changes.isEmpty()) {
                historyBox.getChildren().add(secondary("El precio no ha cambiado desde que se publicó la oferta."));
                return;
            }
            historyBox.getChildren().addAll(secondary(priceSummary(changes)), priceChart(changes));
        } catch (PersistenceException e) {
            historyBox.getChildren().add(secondary("No se pudo cargar el historial de precio."));
        }
    }

    private String priceSummary(List<PriceChange> changes) {
        int lowest = changes.get(0).oldPrice();
        int highest = lowest;
        for (PriceChange change : changes) {
            lowest = Math.min(lowest, change.newPrice());
            highest = Math.max(highest, change.newPrice());
        }
        return changes.size() + (changes.size() == 1 ? " cambio" : " cambios") + " de precio · más bajo "
                + Formats.money(lowest) + " · más alto " + Formats.money(highest);
    }

    private LineChart<String, Number> priceChart(List<PriceChange> changes) {
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setForceZeroInRange(false);
        yAxis.setTickLabelFormatter(new StringConverter<Number>() {
            @Override
            public String toString(Number value) {
                return Formats.money(value.intValue());
            }

            @Override
            public Number fromString(String text) {
                return 0;
            }
        });

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        List<String> used = new ArrayList<>();
        PriceChange first = changes.get(0);
        series.getData().add(new XYChart.Data<>(uniqueLabel(used, "Antes del " + first.date().format(DATE_FORMAT)),
                first.oldPrice()));
        for (PriceChange change : changes) {
            series.getData().add(new XYChart.Data<>(uniqueLabel(used, change.date().format(DATE_FORMAT)),
                    change.newPrice()));
        }

        LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.getData().add(series);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setPrefHeight(240);
        chart.setMinHeight(240);
        return chart;
    }

    /**
     * El eje de categorías no admite dos etiquetas iguales (dos cambios el
     * mismo día), así que se les agrega un número.
     */
    private String uniqueLabel(List<String> used, String label) {
        String result = label;
        int count = 2;
        while (used.contains(result)) {
            result = label + " (" + count + ")";
            count++;
        }
        used.add(result);
        return result;
    }

    // ---------- Almacén ----------

    private void showStore() {
        Partner store = offer.getSupplier();
        lblStoreName.setText(store.getCompanyName());
        lblStoreAddress.setText(store.getAddress());
        String description = store.getDescription();
        boolean hasDescription = description != null && !description.isBlank();
        lblStoreDescription.setText(hasDescription ? description : "");
        lblStoreDescription.setVisible(hasDescription);
        lblStoreDescription.setManaged(hasDescription);

        String photo = AppServices.partners().findPhotoUrl(store);
        if (photo != null) {
            imgStore.setImage(new Image(photo, 96, 96, true, true, true));
            lblStoreNoPhoto.setVisible(false);
        }
    }

    @FXML
    private void showOnMap() {
        DashboardController.openMapAt(offer.getSupplier().getId());
    }

    @FXML
    private void openWhatsApp() {
        String text = "Hola, vi en ORIGEN el repuesto " + item.getComponent().getName()
                + " (" + item.getComponent().getReference() + ") a " + Formats.money(offer.getPrice())
                + ". ¿Sigue disponible?";
        if (!WhatsApp.open(offer.getSupplier(), text)) {
            showMessage("No se pudo abrir WhatsApp en este computador.", true);
        }
    }

    // ---------- Otras ofertas ----------

    /**
     * Las demás ofertas del mismo repuesto, de la más barata a la más cara,
     * para que el cliente compare sin volver atrás.
     */
    private void showOtherOffers() {
        try {
            List<Offer> offers = AppServices.comparator().compare(item.getComponent().getId(),
                    ComparisonCriterion.PRICE);
            int shown = 0;
            for (Offer other : offers) {
                if (other.getItem().getId() == offer.getItem().getId()) {
                    continue;
                }
                othersBox.getChildren().add(otherOfferRow(other));
                shown++;
            }
            if (shown == 0) {
                othersBox.getChildren().add(secondary("Este repuesto no tiene otras ofertas por ahora."));
            }
        } catch (InvalidDataException | PersistenceException e) {
            othersBox.getChildren().add(secondary("No se pudieron cargar las otras ofertas."));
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
        view.getStyleClass().add("action-button");
        view.setOnAction(event -> DashboardController.openOffer(item, other));

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox row = new HBox(16, left, space, priceBox, view);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().addAll("card", "offer-row");
        return row;
    }

    // ---------- Carrito y navegación ----------

    /**
     * Agrega la oferta al carrito de la sesión con la cantidad elegida.
     * OrderService revisa que no pase del stock. Si quien mira es invitado,
     * abre la ventana "Regístrate para comprar".
     */
    @FXML
    private void addToCart() {
        if (!Session.requireAccount()) {
            GuestDialog.show(lblMessage);
            return;
        }
        int quantity = spnQuantity.getValue();
        try {
            AppServices.orders().addToCart(Session.getCart(), offer, quantity);
        } catch (InvalidDataException e) {
            showMessage(e.getMessage(), true);
            return;
        }
        DashboardController.refreshCartCount();
        showMessage("Agregado al carrito: " + quantity + " × " + item.getComponent().getName()
                + " de " + offer.getSupplierName() + ".", false);
    }

    private Label secondary(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("secondary-text");
        label.setWrapText(true);
        return label;
    }

    private void showMessage(String text, boolean error) {
        lblMessage.getStyleClass().removeAll("error-message", "success-message");
        lblMessage.getStyleClass().add(error ? "error-message" : "success-message");
        lblMessage.setText(text);
    }

    @FXML
    private void back() {
        if (item == null) {
            DashboardController.openCatalogWith("");
            return;
        }
        DashboardController.openDetail(item);
    }
}
