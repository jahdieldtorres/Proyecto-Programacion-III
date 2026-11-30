package autoparts.service;

import autoparts.dao.OrderDAO;
import autoparts.exception.InvalidDataException;
import autoparts.model.Address;
import autoparts.model.Cart;
import autoparts.model.CartItem;
import autoparts.model.Offer;
import autoparts.model.Order;
import autoparts.model.OrderStatus;
import autoparts.model.User;
import java.util.List;
import java.util.Optional;

/**
 * Reglas de negocio de los pedidos.
 *
 * El cliente agrega repuestos al carrito sin pasar del stock, confirma el
 * pedido con una dirección de entrega y lo sigue en Mis pedidos. ORIGEN (el
 * administrador) coordina cada pedido con los almacenes y avanza su estado:
 * PENDIENTE → CONFIRMADO → ENVIADO → ENTREGADO, o lo cancela.
 *
 * Este servicio no toca el stock: lo resta el disparador TRG_ORDER_ITEMS_STOCK
 * al guardar el pedido (y lo rechaza si otro cliente compró antes) y lo
 * devuelve TRG_ORDERS_CANCEL al cancelarlo.
 *
 * @author Héctor Guevara
 * @author Jahdiel Torres
 */
public class OrderService {

    private final OrderDAO orderDAO;

    public OrderService(OrderDAO orderDAO) {
        this.orderDAO = orderDAO;
    }

    // ---------- Cliente ----------

    /**
     * Agrega una oferta al carrito sin pasar del stock. Si la oferta ya estaba
     * en el carrito, cuenta las unidades que ya tiene.
     *
     * @throws InvalidDataException si la cantidad es menor que 1 o pasa del stock
     */
    public void addToCart(Cart cart, Offer offer, int quantity) {
        if (quantity < 1) {
            throw new InvalidDataException("La cantidad debe ser de al menos 1 unidad.");
        }
        int inCart = quantityInCart(cart, offer.getItem().getId());
        if (inCart + quantity > offer.getStock()) {
            throw new InvalidDataException("Solo hay " + offer.getStock() + " disponibles y ya tienes "
                    + inCart + " en el carrito.");
        }
        cart.add(offer, quantity);
    }

    /**
     * Confirma el pedido del cliente con las líneas del carrito y la dirección
     * elegida. Si se guarda bien, el carrito queda vacío. Si falla (por
     * ejemplo, ya no alcanza el stock), el carrito no cambia.
     *
     * @param cart    carrito a confirmar
     * @param address dirección de entrega del cliente
     * @return el pedido guardado, con su identificador
     * @throws InvalidDataException si el carrito está vacío, no hay sesión o falta la dirección
     * @throws autoparts.exception.PersistenceException si no hay stock suficiente o falla la base
     */
    public Order checkout(Cart cart, Address address) {
        if (cart == null || cart.isEmpty()) {
            throw new InvalidDataException("El carrito está vacío.");
        }
        User user = Session.getUser();
        if (user == null || Session.isGuest()) {
            throw new InvalidDataException("Debes iniciar sesión para confirmar el pedido.");
        }
        if (address == null || address.getUserId() != user.getId()) {
            throw new InvalidDataException("Elige la dirección de entrega.");
        }
        Order order = cart.toOrder(user.getId());
        order.setAddressId(address.getId());
        order.setId(orderDAO.save(order));
        cart.clear();
        return order;
    }

    /**
     * Pedidos de un cliente, del más reciente al más antiguo.
     */
    public List<Order> findByUser(int userId) {
        return orderDAO.findByUser(userId);
    }

    /**
     * Busca un pedido con sus líneas. El cliente solo ve sus propios pedidos;
     * el administrador ve todos.
     *
     * @return el pedido, o vacío si no existe o es de otro cliente
     */
    public Optional<Order> findById(int id) {
        Order order = orderDAO.findById(id);
        User user = Session.getUser();
        if (order == null || user == null) {
            return Optional.empty();
        }
        if (order.getUserId() != user.getId() && !Session.isAdmin()) {
            return Optional.empty();
        }
        return Optional.of(order);
    }

    // ---------- Administrador (ORIGEN coordina) ----------

    /**
     * Todos los pedidos, del más reciente al más antiguo.
     *
     * @throws InvalidDataException si quien pide no es administrador
     */
    public List<Order> findAll() {
        requireAdmin();
        return orderDAO.findAll();
    }

    /**
     * Pasa el pedido al siguiente estado del seguimiento.
     *
     * @return el estado nuevo
     * @throws InvalidDataException si no es administrador o el pedido ya terminó
     */
    public OrderStatus advance(Order order) {
        requireAdmin();
        OrderStatus next = order.getStatus().next();
        if (next == null) {
            throw new InvalidDataException("Este pedido ya terminó: no se puede avanzar.");
        }
        orderDAO.updateStatus(order.getId(), next);
        order.setStatus(next);
        return next;
    }

    /**
     * Cancela el pedido. La base devuelve el stock de sus repuestos.
     *
     * @throws InvalidDataException si no es administrador o el pedido ya terminó
     */
    public void cancel(Order order) {
        requireAdmin();
        if (order.getStatus().isFinished()) {
            throw new InvalidDataException("Este pedido ya terminó: no se puede cancelar.");
        }
        orderDAO.updateStatus(order.getId(), OrderStatus.CANCELADO);
        order.setStatus(OrderStatus.CANCELADO);
    }

    private void requireAdmin() {
        if (!Session.isAdmin()) {
            throw new InvalidDataException("Solo el administrador puede gestionar los pedidos.");
        }
    }

    private int quantityInCart(Cart cart, int inventoryId) {
        for (CartItem item : cart.getItems()) {
            if (item.getInventoryId() == inventoryId) {
                return item.getQuantity();
            }
        }
        return 0;
    }
}
