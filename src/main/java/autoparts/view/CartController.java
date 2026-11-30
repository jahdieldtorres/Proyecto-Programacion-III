package autoparts.view;

import autoparts.AppServices;
import autoparts.exception.InvalidDataException;
import autoparts.exception.PersistenceException;
import autoparts.model.Address;
import autoparts.model.Cart;
import autoparts.model.CartItem;
import autoparts.model.Component;
import autoparts.model.Order;
import autoparts.service.Session;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Controlador del carrito (Cart.fxml).
 *
 * Muestra los repuestos agrupados por almacén, porque cada almacén cobra su
 * propio envío. Deja cambiar cantidades, quitar repuestos, elegir la
 * dirección de entrega y confirmar el pedido. Las cuentas (subtotales, envíos
 * y total) las hace la clase Cart; las reglas del pedido, OrderService.
 *
 * @author Jahdiel Torres
 */
public class CartController {

    @FXML
    private Label lblCount;
    @FXML
    private ScrollPane scroll;
    @FXML
    private VBox groupsBox;
    @FXML
    private VBox emptyBox;
    @FXML
    private Label lblUnits;
    @FXML
    private Label lblSubtotal;
    @FXML
    private Label lblStores;
    @FXML
    private Label lblShipping;
    @FXML
    private Label lblTotal;
    @FXML
    private Button btnConfirm;
    @FXML
    private Label lblMessage;
    @FXML
    private ComboBox<Address> cmbAddress;
    @FXML
    private VBox newAddressBox;
    @FXML
    private TextField txtNeighborhood;
    @FXML
    private TextField txtAddress;

    /** Nombre de cada repuesto por su id, para mostrarlo en las filas. */
    private final Map<Integer, String> componentNames = new HashMap<>();

    /**
     * JavaFX llama este método automáticamente al cargar la pantalla.
     */
    @FXML
    private void initialize() {
        loadComponentNames();
        loadAddresses();
        refresh();
    }

    /**
     * Vuelve a dibujar el carrito y el resumen. Se llama después de cada cambio.
     */
    private void refresh() {
        Cart cart = Session.getCart();
        groupsBox.getChildren().clear();
        for (List<CartItem> group : groupBySupplier(cart).values()) {
            groupsBox.getChildren().add(supplierCard(group, cart));
        }

        boolean empty = cart.isEmpty();
        emptyBox.setVisible(empty);
        scroll.setVisible(!empty);
        btnConfirm.setDisable(empty);

        int stores = cart.getShippingBySupplier().size();
        lblCount.setText(cart.getUnitCount() + " unidades de " + Formats.stores(stores));
        lblUnits.setText("Repuestos (" + cart.getUnitCount() + " unidades)");
        lblSubtotal.setText(Formats.money(cart.getSubtotal()));
        lblStores.setText("Envíos (" + Formats.stores(stores) + ")");
        lblShipping.setText(Formats.money(cart.getShippingTotal()));
        lblTotal.setText(Formats.money(cart.getTotal()));
        DashboardController.refreshCartCount();
    }

    /**
     * Agrupa las líneas del carrito por almacén, en el orden en que se agregaron.
     */
    private Map<Integer, List<CartItem>> groupBySupplier(Cart cart) {
        Map<Integer, List<CartItem>> groups = new LinkedHashMap<>();
        for (CartItem item : cart.getItems()) {
            groups.computeIfAbsent(item.getSupplierId(), id -> new ArrayList<>()).add(item);
        }
        return groups;
    }

    /**
     * Tarjeta de un almacén: encabezado con su nombre y envío, y una fila por repuesto.
     */
    private VBox supplierCard(List<CartItem> group, Cart cart) {
        CartItem first = group.get(0);
        Label name = new Label(first.getOffer().getSupplierName());
        name.getStyleClass().add("offer-supplier");
        Label shipping = new Label("Envío " + Formats.money(cart.getShippingBySupplier().get(first.getSupplierId()))
                + " · entrega en " + first.getOffer().getDeliveryDays() + " días");
        shipping.getStyleClass().add("secondary-text");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox header = new HBox(name, space, shipping);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("cart-group-header");

        VBox card = new VBox(header);
        card.getStyleClass().add("card");
        for (CartItem item : group) {
            card.getChildren().add(itemRow(item, cart));
        }
        return card;
    }

    /**
     * Fila de un repuesto: nombre, precio, cantidad, subtotal y botón para quitarlo.
     */
    private HBox itemRow(CartItem item, Cart cart) {
        Label name = new Label(componentNames.getOrDefault(item.getOffer().getItem().getComponentId(), "Repuesto"));
        name.getStyleClass().add("product-name");
        Label detail = new Label(Formats.money(item.getUnitPrice()) + " c/u · "
                + Formats.condition(item.getOffer().getCondition())
                + " · " + item.getOffer().getStock() + " disponibles");
        detail.getStyleClass().add("secondary-text");
        VBox info = new VBox(3, name, detail);

        Spinner<Integer> quantity = new Spinner<>(1, item.getOffer().getStock(), item.getQuantity());
        quantity.setPrefWidth(80);
        quantity.valueProperty().addListener((observable, oldValue, newValue) -> {
            cart.setQuantity(item.getInventoryId(), newValue);
            refresh();
        });

        Label subtotal = new Label(Formats.money(item.getSubtotal()));
        subtotal.getStyleClass().add("product-price");
        subtotal.setMinWidth(110);
        subtotal.setAlignment(Pos.CENTER_RIGHT);

        Button remove = new Button("Quitar");
        remove.getStyleClass().add("link-button-danger");
        remove.setOnAction(event -> {
            cart.remove(item.getInventoryId());
            refresh();
        });

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox row = new HBox(16, info, space, quantity, subtotal, remove);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("cart-row");
        return row;
    }

    /**
     * Pregunta si confirma el pedido y, si dice que sí, lo guarda con
     * OrderService y abre su página de seguimiento. Si falla (por ejemplo, ya
     * no alcanza el stock), el carrito no cambia.
     */
    @FXML
    private void confirm() {
        Address address = cmbAddress.getValue();
        if (address == null) {
            showMessage("Elige a qué dirección enviamos tu pedido.", true);
            return;
        }
        Cart cart = Session.getCart();
        if (!askConfirmation(cart, address)) {
            return;
        }
        try {
            Order order = AppServices.orders().checkout(cart, address);
            DashboardController.refreshCartCount();
            DashboardController.openOrder(order.getId(), true);
        } catch (InvalidDataException | PersistenceException e) {
            showMessage(e.getMessage(), true);
        }
    }

    /**
     * Ventana con el resumen del pedido antes de guardarlo: cada almacén con
     * sus unidades y su envío, la dirección y el total.
     *
     * @return true si el cliente confirmó
     */
    private boolean askConfirmation(Cart cart, Address address) {
        Label title = new Label("¿Confirmar tu pedido?");
        title.getStyleClass().add("card-title");
        VBox root = new VBox(12, title);

        for (List<CartItem> group : groupBySupplier(cart).values()) {
            CartItem first = group.get(0);
            int units = group.stream().mapToInt(CartItem::getQuantity).sum();
            Label store = new Label(first.getOffer().getSupplierName());
            store.getStyleClass().add("offer-supplier");
            Label detail = new Label(units + (units == 1 ? " unidad" : " unidades") + " · envío "
                    + Formats.money(cart.getShippingBySupplier().get(first.getSupplierId()))
                    + " · llega en " + first.getOffer().getDeliveryDays() + " días");
            detail.getStyleClass().add("secondary-text");
            root.getChildren().add(new VBox(2, store, detail));
        }

        Label addressTitle = new Label("Se enviará a");
        addressTitle.getStyleClass().add("field-label");
        Label addressText = new Label(address.toString());
        addressText.setWrapText(true);

        Label totalLabel = new Label("Total");
        totalLabel.getStyleClass().add("field-label");
        Label total = new Label(Formats.money(cart.getTotal()));
        total.getStyleClass().add("total-price");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox totalRow = new HBox(totalLabel, space, total);
        totalRow.setAlignment(Pos.BASELINE_LEFT);

        Label notice = new Label("ORIGEN coordina tu pedido con cada almacén. Sigues su estado en Mis pedidos.");
        notice.getStyleClass().add("notice");
        notice.setWrapText(true);

        boolean[] confirmed = {false};
        Stage dialog = new Stage();
        Button yes = new Button("Confirmar pedido");
        yes.getStyleClass().add("action-button");
        yes.setDefaultButton(true);
        yes.setOnAction(event -> {
            confirmed[0] = true;
            dialog.close();
        });
        Button no = new Button("Volver al carrito");
        no.getStyleClass().add("secondary-button");
        no.setCancelButton(true); // Esc también la cierra
        no.setOnAction(event -> dialog.close());
        HBox buttons = new HBox(10, no, yes);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(new Separator(), new VBox(2, addressTitle, addressText),
                totalRow, notice, buttons);
        root.getStyleClass().add("app-background");
        root.setPadding(new Insets(24));
        root.setPrefWidth(420);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(CartController.class.getResource("styles.css").toExternalForm());
        dialog.initOwner(btnConfirm.getScene().getWindow());
        dialog.initModality(Modality.WINDOW_MODAL); // bloquea la ventana de atrás
        dialog.setTitle("Confirmar pedido");
        dialog.setResizable(false);
        dialog.setScene(scene);
        dialog.showAndWait();
        return confirmed[0];
    }

    /**
     * Muestra u oculta los campos para agregar otra dirección.
     */
    @FXML
    private void toggleNewAddress() {
        boolean show = !newAddressBox.isVisible();
        newAddressBox.setVisible(show);
        newAddressBox.setManaged(show);
    }

    /**
     * Guarda la dirección nueva y la deja elegida para este pedido.
     */
    @FXML
    private void saveAddress() {
        try {
            Address address = AppServices.addresses().add(Session.getUser().getId(),
                    txtNeighborhood.getText(), txtAddress.getText());
            cmbAddress.getItems().add(address);
            cmbAddress.setValue(address);
            txtNeighborhood.clear();
            txtAddress.clear();
            toggleNewAddress();
            showMessage("Dirección guardada.", false);
        } catch (InvalidDataException | PersistenceException e) {
            showMessage(e.getMessage(), true);
        }
    }

    /**
     * Carga las direcciones del cliente y deja elegida la principal.
     */
    private void loadAddresses() {
        try {
            cmbAddress.getItems().setAll(AppServices.addresses().findByUser(Session.getUser().getId()));
            if (!cmbAddress.getItems().isEmpty()) {
                cmbAddress.setValue(cmbAddress.getItems().get(0)); // la principal va primero
            }
        } catch (PersistenceException e) {
            showMessage(e.getMessage(), true);
        }
    }

    private void showMessage(String text, boolean error) {
        lblMessage.getStyleClass().removeAll("error-message", "success-message");
        lblMessage.getStyleClass().add(error ? "error-message" : "success-message");
        lblMessage.setText(text);
    }

    @FXML
    private void goToCatalog() {
        DashboardController.openCatalogWith("");
    }

    /**
     * Lee una vez los repuestos para poder mostrar su nombre en cada fila.
     */
    private void loadComponentNames() {
        try {
            for (Component component : AppServices.components().findAll()) {
                componentNames.put(component.getId(), component.getName());
            }
        } catch (PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
    }
}
