package autoparts.dao;

import autoparts.model.PriceChange;
import java.util.List;

/**
 * Acceso al historial de precios de las ofertas. Solo se consulta: las filas
 * las crea el disparador de la base de datos al cambiar el precio.
 *
 * @author Héctor Guevara
 */
public interface PriceHistoryDAO {

    /**
     * Devuelve los cambios de precio de una oferta, del más viejo al más nuevo.
     *
     * @param inventoryId identificador de la oferta (INVENTORY.ID)
     * @return cambios de precio; lista vacía si el precio nunca ha cambiado
     */
    List<PriceChange> listByInventory(int inventoryId);
}
