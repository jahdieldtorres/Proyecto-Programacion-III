package autoparts.service;

import autoparts.dao.CompatibilityDAO;
import autoparts.dao.PriceHistoryDAO;
import autoparts.dao.VehicleDAO;
import autoparts.model.PriceChange;
import autoparts.model.Status;
import autoparts.model.Vehicle;
import java.util.ArrayList;
import java.util.List;

/**
 * Datos extra que muestra la página de una oferta: el historial de precio y
 * los vehículos compatibles con el repuesto. Recibe los DAO por constructor y
 * depende solo de sus interfaces.
 *
 * @author Héctor Guevara
 */
public class OfferDetailService {

    private final PriceHistoryDAO priceHistoryDAO;
    private final CompatibilityDAO compatibilityDAO;
    private final VehicleDAO vehicleDAO;

    /**
     * Crea el servicio con sus DAO.
     *
     * @param priceHistoryDAO  historial de precios de las ofertas
     * @param compatibilityDAO relación repuesto-vehículo
     * @param vehicleDAO       vehículos
     */
    public OfferDetailService(PriceHistoryDAO priceHistoryDAO, CompatibilityDAO compatibilityDAO,
            VehicleDAO vehicleDAO) {
        this.priceHistoryDAO = priceHistoryDAO;
        this.compatibilityDAO = compatibilityDAO;
        this.vehicleDAO = vehicleDAO;
    }

    /**
     * Cambios de precio de una oferta, del más viejo al más nuevo.
     *
     * @param inventoryId identificador de la oferta
     * @return cambios de precio; lista vacía si nunca ha cambiado
     */
    public List<PriceChange> findPriceHistory(int inventoryId) {
        return priceHistoryDAO.listByInventory(inventoryId);
    }

    /**
     * Vehículos activos con los que es compatible un repuesto.
     *
     * @param componentId identificador del repuesto
     * @return vehículos compatibles (puede estar vacía)
     */
    public List<Vehicle> findCompatibleVehicles(int componentId) {
        List<Vehicle> vehicles = new ArrayList<>();
        for (int vehicleId : compatibilityDAO.listVehicleIds(componentId)) {
            Vehicle vehicle = vehicleDAO.findById(vehicleId);
            if (vehicle != null && vehicle.getStatus() == Status.ACTIVO) {
                vehicles.add(vehicle);
            }
        }
        return vehicles;
    }
}
