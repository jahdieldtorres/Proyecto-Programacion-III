package autoparts.view;

import autoparts.AppServices;
import autoparts.exception.InvalidDataException;
import autoparts.exception.PersistenceException;
import autoparts.model.Inventory;
import autoparts.model.Order;
import autoparts.model.OrderItem;
import autoparts.model.OrderStatus;
import autoparts.model.Supplier;
import autoparts.model.User;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Controlador de Pedidos en Administrar (AdminOrders.fxml).
 *
 * ORIGEN coordina cada pedido: el administrador ve quién lo hizo, a dónde va
 * y qué almacenes participan (con su teléfono para llamarlos), y avanza el
 * estado: Pendiente → Confirmado → Enviado → Entregado, o lo cancela.
 *
 * @author Jahdiel Torres
 */
public class AdminOrdersController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy, h:mm a", Locale.of("es", "CO"));

    private static final String ALL = "Todos";

    @FXML
    private Label lblCount;
    @FXML
    private Label lblMessage;
    @FXML
    private VBox listBox;
    @FXML
    private VBox emptyBox;
    @FXML
    private ComboBox<String> cmbFilter;

    /** Datos que se leen una vez para armar las tarjetas. */
    private final Map<Integer, Inventory> inventory = new HashMap<>();
    private final Map<Integer, Supplier> suppliers = new HashMap<>();

    @FXML
    private void initialize() {
        cmbFilter.getItems().add(ALL);
        for (OrderStatus status : OrderStatus.values()) {
            cmbFilter.getItems().add(Formats.orderStatus(status));
        }
        cmbFilter.getSelectionModel().select(ALL);
        try {
            for (Inventory item : AppServices.inventory().findAll()) {
                inventory.put(item.getId(), item);
            }
            for (Supplier supplier : AppServices.partners().findAllSuppliers()) {
                suppliers.put(supplier.getId(), supplier);
            }
        } catch (PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
        load();
    }

    /**
     * Lee todos los pedidos, aplica el filtro de estado y dibuja una tarjeta por cada uno.
     */
    @FXML
    private void load() {
        listBox.getChildren().clear();
        lblMessage.setText("");
        try {
            List<Order> shown = new ArrayList<>();
            for (Order order : AppServices.orders().findAll()) {
                if (matchesFilter(order)) {
                    shown.add(order);
                }
            }
            for (Order order : shown) {
                listBox.getChildren().add(orderCard(order));
            }
            boolean empty = shown.isEmpty();
            emptyBox.setVisible(empty);
            emptyBox.setManaged(empty);
            lblCount.setText(shown.size() == 1 ? "1 pedido" : shown.size() + " pedidos");
        } catch (InvalidDataException | PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
    }

    private boolean matchesFilter(Order order) {
        String filter = cmbFilter.getValue();
        return filter == null || ALL.equals(filter) || filter.equals(Formats.orderStatus(order.getStatus()));
    }

    /**
     * Tarjeta de un pedido: cliente, dirección y almacenes a la izquierda;
     * total, estado y botones a la derecha.
     */
    private HBox orderCard(Order order) {
        Label number = new Label("Pedido #" + order.getId() + " · " + order.getOrderDate().format(DATE_FORMAT));
        number.getStyleClass().add("offer-supplier");
        Label client = new Label("Cliente: " + clientOf(order));
        Label address = new Label("Enviar a: " + addressOf(order));
        address.setWrapText(true);
        VBox left = new VBox(4, number, client, address);
        for (String store : storesOf(order)) {
            Label line = new Label(store);
            line.getStyleClass().add("secondary-text");
            left.getChildren().add(line);
        }

        Label total = new Label(Formats.money(order.getTotal()));
        total.getStyleClass().add("product-price");
        Label status = new Label(Formats.orderStatus(order.getStatus()));
        status.getStyleClass().add(Formats.orderStatusStyle(order.getStatus()));
        VBox right = new VBox(8, total, status);
        right.setAlignment(Pos.CENTER_RIGHT);
        if (!order.getStatus().isFinished()) {
            Button advance = new Button("Pasar a " + Formats.orderStatus(order.getStatus().next()));
            advance.getStyleClass().add("primary-button");
            advance.setOnAction(event -> advance(order));
            Button cancel = new Button("Cancelar pedido");
            cancel.getStyleClass().add("link-button-danger");
            cancel.setOnAction(event -> cancel(order));
            right.getChildren().addAll(advance, cancel);
        }

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox card = new HBox(16, left, space, right);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("card");
        return card;
    }

    private void advance(Order order) {
        try {
            AppServices.orders().advance(order);
            load();
        } catch (InvalidDataException | PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
    }

    private void cancel(Order order) {
        try {
            AppServices.orders().cancel(order);
            load();
        } catch (InvalidDataException | PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
    }

    private String clientOf(Order order) {
        User user = AppServices.users().findById(order.getUserId()).orElse(null);
        return user == null ? "Cliente #" + order.getUserId() : user.getName() + " · " + user.getEmail();
    }

    private String addressOf(Order order) {
        if (order.getAddressId() == 0) {
            return "sin dirección registrada";
        }
        return AppServices.addresses().findById(order.getAddressId())
                .map(Object::toString).orElse("sin dirección registrada");
    }

    /**
     * Una línea por almacén del pedido: nombre, teléfono y unidades pedidas.
     */
    private List<String> storesOf(Order order) {
        Map<Integer, Integer> unitsBySupplier = new LinkedHashMap<>();
        for (OrderItem item : order.getItems()) {
            Inventory offer = inventory.get(item.getInventoryId());
            int supplierId = offer == null ? 0 : offer.getSupplierId();
            unitsBySupplier.merge(supplierId, item.getQuantity(), Integer::sum);
        }
        List<String> lines = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : unitsBySupplier.entrySet()) {
            Supplier supplier = suppliers.get(entry.getKey());
            String name = supplier == null ? "Almacén" : supplier.getCompanyName() + " · Tel. " + supplier.getPhone();
            lines.add(name + " · " + entry.getValue() + " unidades");
        }
        return lines;
    }
}
