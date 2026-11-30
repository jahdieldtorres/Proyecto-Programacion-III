package autoparts.model;

/**
 * Estado de un pedido. ORIGEN coordina cada pedido con los almacenes y lo
 * avanza en este orden: PENDIENTE → CONFIRMADO → ENVIADO → ENTREGADO.
 * En cualquier momento antes de entregarse se puede CANCELAR.
 *
 * @author Héctor Guevara
 * @author Jahdiel Torres
 */
public enum OrderStatus {
    PENDIENTE,
    CONFIRMADO,
    ENVIADO,
    ENTREGADO,
    CANCELADO;

    /**
     * Estado que sigue en el seguimiento del pedido.
     *
     * @return el siguiente estado, o null si el pedido ya terminó (entregado o cancelado)
     */
    public OrderStatus next() {
        return switch (this) {
            case PENDIENTE -> CONFIRMADO;
            case CONFIRMADO -> ENVIADO;
            case ENVIADO -> ENTREGADO;
            case ENTREGADO, CANCELADO -> null;
        };
    }

    /**
     * Un pedido terminó cuando ya se entregó o se canceló: no cambia más.
     */
    public boolean isFinished() {
        return this == ENTREGADO || this == CANCELADO;
    }
}
