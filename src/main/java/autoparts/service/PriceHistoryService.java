package autoparts.service;

import autoparts.dao.PriceHistoryDAO;
import autoparts.model.PriceChange;
import java.util.List;

/**
 * Consulta el historial de precios de una oferta para mostrarlo en su página.
 *
 * @author Héctor Guevara
 */
public class PriceHistoryService {

    private final PriceHistoryDAO priceHistoryDAO;

    /**
     * Crea el servicio con su DAO.
     *
     * @param priceHistoryDAO acceso a la tabla PRICE_HISTORY
     */
    public PriceHistoryService(PriceHistoryDAO priceHistoryDAO) {
        this.priceHistoryDAO = priceHistoryDAO;
    }

    /**
     * Devuelve los cambios de precio de una oferta, del más antiguo al más reciente.
     *
     * @param inventoryId identificador de la oferta
     * @return lista de cambios; vacía si el precio nunca cambió
     */
    public List<PriceChange> findByInventory(int inventoryId) {
        return priceHistoryDAO.listByInventory(inventoryId);
    }
}
