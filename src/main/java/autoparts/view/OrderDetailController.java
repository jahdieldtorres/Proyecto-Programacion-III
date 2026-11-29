package autoparts.view;

import autoparts.AppServices;
import autoparts.exception.PersistenceException;
import autoparts.model.Component;
import autoparts.model.Inventory;
import autoparts.model.Order;
import autoparts.model.OrderItem;
import autoparts.model.OrderStatus;
import autoparts.model.Supplier;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Controlador de la página de un pedido (OrderDetail.fxml).
 *
 * Arriba muestra el seguimiento: Pendiente → Confirmado → Enviado →
 * Entregado, con el paso actual resaltado y una frase. Abajo, la dirección de
 * entrega y los repuestos agrupados por almacén, con el envío y el total.
 *
 * @author Jahdiel Torres
 */
public class OrderDetailController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy, h:mm a", Locale.of("es", "CO"));

    /** Pasos del seguimiento, en orden (Cancelado no es un paso). */
    private static final OrderStatus[] STEPS = {
        OrderStatus.PENDIENTE, OrderStatus.CONFIRMADO, OrderStatus.ENVIADO, OrderStatus.ENTREGADO
    };

    /** Pedido que hay que mostrar y si se acaba de confirmar (los fija DashboardController). */
    private static int pendingOrderId;
    private static boolean justPlaced;

    @FXML
    private Label lblPlaced;
    @FXML
    private Label lblTitle;
    @FXML
    private Label lblDate;
    @FXML
    private Label lblStatus;
    @FXML
    private VBox trackingBox;
    @FXML
    private Label lblAddress;
    @FXML
    private VBox storesBox;
    @FXML
    private HBox totalBox;
    @FXML
    private Label lblMessage;

    /**
     * Indica qué pedido mostrar antes de abrir la pantalla.
     *
     * @param orderId identificador del pedido
     * @param placed  true si el cliente lo acaba de confirmar (muestra el aviso verde)
     */
    public static void setOrder(int orderId, boolean placed) {
        pendingOrderId = orderId;
        justPlaced = placed;
    }

    @FXML
    private void initialize() {
        try {
            Order order = AppServices.orders().findById(pendingOrderId).orElse(null);
            if (order == null) {
                lblMessage.setText("No encontramos ese pedido.");
                return;
            }
            showHeader(order);
            showTracking(order.getStatus());
            lblAddress.setText(addressOf(order));
            showStores(order);
        } catch (PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
    }

    private void showHeader(Order order) {
        if (justPlaced) {
            lblPlaced.setText("¡Pedido #" + order.getId() + " confirmado! ORIGEN ya lo está coordinando con los almacenes.");
            lblPlaced.setVisible(true);
            lblPlaced.setManaged(true);
        }
        lblTitle.setText("Pedido #" + order.getId());
        lblDate.setText(order.getOrderDate().format(DATE_FORMAT));
        lblStatus.setText(Formats.orderStatus(order.getStatus()));
        lblStatus.getStyleClass().add(Formats.orderStatusStyle(order.getStatus()));
        Label total = new Label("Total");
        total.getStyleClass().add("field-label");
        Label amount = new Label(Formats.money(order.getTotal()));
        amount.getStyleClass().add("total-price");
        totalBox.getChildren().setAll(total, amount);
    }

    /**
     * Dibuja la barra de seguimiento: un punto por paso, unidos por líneas. Los
     * pasos ya cumplidos van en azul. Si el pedido se canceló, la barra queda gris.
     */
    private void showTracking(OrderStatus status) {
        int current = indexOf(status);
        HBox bar = new HBox();
        bar.setAlignment(Pos.CENTER_LEFT);
        HBox labels = new HBox();
        for (int i = 0; i < STEPS.length; i++) {
            boolean done = i <= current;
            Region dot = new Region();
            dot.getStyleClass().add("step-dot");
            if (done) {
                dot.getStyleClass().add("step-dot-done");
            }
            bar.getChildren().add(dot);
            if (i < STEPS.length - 1) {
                Region line = new Region();
                line.getStyleClass().add("step-line");
                if (i < current) {
                    line.getStyleClass().add("step-line-done");
                }
                HBox.setHgrow(line, Priority.ALWAYS);
                bar.getChildren().add(line);
            }
            Label name = new Label(Formats.orderStatus(STEPS[i]));
            name.getStyleClass().add("step-label");
            if (i == current) {
                name.getStyleClass().add("step-label-current");
            }
            name.setMaxWidth(Double.MAX_VALUE);
            name.setAlignment(i == 0 ? Pos.CENTER_LEFT : i == STEPS.length - 1 ? Pos.CENTER_RIGHT : Pos.CENTER);
            HBox.setHgrow(name, Priority.ALWAYS);
            labels.getChildren().add(name);
        }
        if (status == OrderStatus.CANCELADO) {
            bar.getStyleClass().add("step-cancelled");
        }
        Label phrase = new Label(phraseFor(status));
        phrase.setWrapText(true);
        trackingBox.getChildren().setAll(bar, labels, phrase);
    }

    /**
     * Posición del estado en la barra. Un pedido cancelado deja la barra en el
     * primer paso (en gris).
     */
    private int indexOf(OrderStatus status) {
        for (int i = 0; i < STEPS.length; i++) {
            if (STEPS[i] == status) {
                return i;
            }
        }
        return 0;
    }

    private String phraseFor(OrderStatus status) {
        return switch (status) {
            case PENDIENTE -> "ORIGEN está confirmando tu pedido con los almacenes.";
            case CONFIRMADO -> "Los almacenes confirmaron tu pedido y lo están preparando.";
            case ENVIADO -> "Tu pedido va en camino.";
            case ENTREGADO -> "¡Recibiste tu pedido! Gracias por comprar en ORIGEN.";
            case CANCELADO -> "Este pedido fue cancelado.";
        };
    }

    private String addressOf(Order order) {
        if (order.getAddressId() == 0) {
            return "Sin dirección registrada.";
        }
        return AppServices.addresses().findById(order.getAddressId())
                .map(Object::toString).orElse("Sin dirección registrada.");
    }

    /**
     * Una tarjeta por almacén con sus repuestos: cantidad, nombre, precio y subtotal.
     */
    private void showStores(Order order) {
        Map<Integer, String> componentNames = new HashMap<>();
        for (Component component : AppServices.components().findAll()) {
            componentNames.put(component.getId(), component.getName());
        }
        Map<Integer, String> supplierNames = new HashMap<>();
        for (Supplier supplier : AppServices.partners().findAllSuppliers()) {
            supplierNames.put(supplier.getId(), supplier.getCompanyName());
        }
        Map<Integer, Inventory> inventory = new HashMap<>();
        for (Inventory item : AppServices.inventory().findAll()) {
            inventory.put(item.getId(), item);
        }

        // Agrupa las líneas por almacén, en el orden en que aparecen.
        Map<Integer, List<OrderItem>> groups = new LinkedHashMap<>();
        for (OrderItem item : order.getItems()) {
            Inventory offer = inventory.get(item.getInventoryId());
            int supplierId = offer == null ? 0 : offer.getSupplierId();
            groups.computeIfAbsent(supplierId, id -> new ArrayList<>()).add(item);
        }

        storesBox.getChildren().clear();
        for (Map.Entry<Integer, List<OrderItem>> group : groups.entrySet()) {
            int shipping = group.getValue().stream().mapToInt(OrderItem::getShippingCost).sum();
            Label store = new Label(supplierNames.getOrDefault(group.getKey(), "Almacén"));
            store.getStyleClass().add("offer-supplier");
            Label shippingLabel = new Label("Envío " + Formats.money(shipping));
            shippingLabel.getStyleClass().add("secondary-text");
            Region space = new Region();
            HBox.setHgrow(space, Priority.ALWAYS);
            HBox header = new HBox(store, space, shippingLabel);
            header.getStyleClass().add("cart-group-header");
            VBox card = new VBox(header);
            card.getStyleClass().add("card");

            for (OrderItem item : group.getValue()) {
                Inventory offer = inventory.get(item.getInventoryId());
                String name = offer == null ? "Repuesto" : componentNames.getOrDefault(offer.getComponentId(), "Repuesto");
                Label line = new Label(item.getQuantity() + " × " + name + "  ·  "
                        + Formats.money(item.getUnitPrice()) + " c/u");
                Label subtotal = new Label(Formats.money(item.getSubtotal()));
                subtotal.getStyleClass().add("product-price");
                Region gap = new Region();
                HBox.setHgrow(gap, Priority.ALWAYS);
                HBox row = new HBox(line, gap, subtotal);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("cart-row");
                card.getChildren().add(row);
            }
            storesBox.getChildren().add(card);
        }
    }

    @FXML
    private void back() {
        DashboardController.openOrders();
    }
}
