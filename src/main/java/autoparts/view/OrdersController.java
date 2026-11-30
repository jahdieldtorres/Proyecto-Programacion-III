package autoparts.view;

import autoparts.AppServices;
import autoparts.exception.PersistenceException;
import autoparts.model.Inventory;
import autoparts.model.Order;
import autoparts.model.OrderItem;
import autoparts.model.Supplier;
import autoparts.service.Session;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Controlador de Mis pedidos (Orders.fxml): una tarjeta por pedido del
 * cliente, con su fecha, los almacenes, el total y el estado. "Ver pedido"
 * abre la página de seguimiento.
 *
 * @author Jahdiel Torres
 */
public class OrdersController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.of("es", "CO"));

    @FXML
    private Label lblCount;
    @FXML
    private Label lblMessage;
    @FXML
    private VBox listBox;
    @FXML
    private VBox emptyBox;

    /** Almacén de cada oferta (ID del inventario → nombre del almacén). */
    private final Map<Integer, String> storeByInventory = new HashMap<>();

    @FXML
    private void initialize() {
        try {
            loadStoreNames();
            List<Order> orders = AppServices.orders().findByUser(Session.getUser().getId());
            for (Order order : orders) {
                listBox.getChildren().add(orderCard(order));
            }
            boolean empty = orders.isEmpty();
            emptyBox.setVisible(empty);
            emptyBox.setManaged(empty);
            lblCount.setText(empty ? "" : orders.size() == 1 ? "1 pedido" : orders.size() + " pedidos");
        } catch (PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
    }

    /**
     * Tarjeta de un pedido: número, fecha y almacenes a la izquierda; total,
     * estado y botón a la derecha.
     */
    private HBox orderCard(Order order) {
        Label number = new Label("Pedido #" + order.getId());
        number.getStyleClass().add("offer-supplier");
        Label date = new Label(order.getOrderDate().format(DATE_FORMAT));
        date.getStyleClass().add("secondary-text");
        Label stores = new Label(storesOf(order));
        stores.getStyleClass().add("secondary-text");
        stores.setWrapText(true);
        VBox left = new VBox(4, number, date, stores);

        Label total = new Label(Formats.money(order.getTotal()));
        total.getStyleClass().add("product-price");
        Label status = new Label(Formats.orderStatus(order.getStatus()));
        status.getStyleClass().add(Formats.orderStatusStyle(order.getStatus()));
        Button view = new Button("Ver pedido");
        view.getStyleClass().add("secondary-button");
        view.setOnAction(event -> DashboardController.openOrder(order.getId(), false));
        VBox right = new VBox(8, total, status, view);
        right.setAlignment(Pos.CENTER_RIGHT);

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox card = new HBox(16, left, space, right);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("card");
        return card;
    }

    /**
     * Nombres de los almacenes del pedido, sin repetir, separados por coma.
     */
    private String storesOf(Order order) {
        Set<String> names = new LinkedHashSet<>();
        for (OrderItem item : order.getItems()) {
            names.add(storeByInventory.getOrDefault(item.getInventoryId(), "Almacén"));
        }
        return String.join(", ", names);
    }

    /**
     * Lee una vez el inventario y los almacenes para saber de qué almacén es cada línea.
     */
    private void loadStoreNames() {
        Map<Integer, String> supplierNames = new HashMap<>();
        for (Supplier supplier : AppServices.partners().findAllSuppliers()) {
            supplierNames.put(supplier.getId(), supplier.getCompanyName());
        }
        for (Inventory item : AppServices.inventory().findAll()) {
            storeByInventory.put(item.getId(), supplierNames.get(item.getSupplierId()));
        }
    }

    @FXML
    private void goToCatalog() {
        DashboardController.openCatalogWith("");
    }
}
