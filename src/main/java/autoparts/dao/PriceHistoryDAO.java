package autoparts.dao;

import autoparts.model.PriceChange;
import java.util.List;

/**
 * Acceso a datos del historial de precios de las ofertas. Es solo de lectura:
 * las filas las crea el disparador de la base cuando cambia el precio.
 *
 * @author Héctor Guevara
 */
public interface PriceHistoryDAO {

    /**
     * Devuelve los cambios de precio de una oferta, del más antiguo al más reciente.
     *
     * @param inventoryId identificador de la oferta (INVENTORY.ID)
     * @return lista de cambios; vacía si el precio nunca cambió
     */
    List<PriceChange> listByInventory(int inventoryId);
}
