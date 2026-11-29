package autoparts.service;

import autoparts.dao.AddressDAO;
import autoparts.exception.InvalidDataException;
import autoparts.model.Address;
import java.util.List;
import java.util.Optional;

/**
 * Reglas de negocio de las direcciones de entrega: validar el barrio y la
 * dirección antes de guardarlos.
 *
 * @author Jahdiel Torres
 */
public class AddressService {

    private static final int MAX_NEIGHBORHOOD = 80;
    private static final int MAX_ADDRESS = 200;

    private final AddressDAO addressDAO;

    public AddressService(AddressDAO addressDAO) {
        this.addressDAO = addressDAO;
    }

    /**
     * Revisa que el barrio y la dirección estén completos y no sean muy largos.
     * Se llama antes de guardar, por ejemplo al crear la cuenta.
     *
     * @throws InvalidDataException si algún dato no es válido
     */
    public void validate(String neighborhood, String address) {
        if (isBlank(neighborhood) || isBlank(address)) {
            throw new InvalidDataException("Escribe el barrio y la dirección.");
        }
        if (neighborhood.trim().length() > MAX_NEIGHBORHOOD) {
            throw new InvalidDataException("El barrio puede tener máximo " + MAX_NEIGHBORHOOD + " caracteres.");
        }
        if (address.trim().length() > MAX_ADDRESS) {
            throw new InvalidDataException("La dirección puede tener máximo " + MAX_ADDRESS + " caracteres.");
        }
    }

    /**
     * Guarda una dirección nueva del cliente. Si es la primera, queda como principal.
     *
     * @param userId       identificador del cliente
     * @param neighborhood barrio
     * @param address      dirección (calle, número, apartamento)
     * @return la dirección guardada, con su ID
     * @throws InvalidDataException si algún dato no es válido
     */
    public Address add(int userId, String neighborhood, String address) {
        validate(neighborhood, address);
        Address newAddress = new Address(0, userId, neighborhood.trim(), address.trim(), false);
        newAddress.setId(addressDAO.save(newAddress));
        return newAddress;
    }

    /**
     * Devuelve las direcciones de un cliente, primero la principal.
     */
    public List<Address> findByUser(int userId) {
        return addressDAO.findByUser(userId);
    }

    /**
     * Busca una dirección por su ID.
     */
    public Optional<Address> findById(int id) {
        return addressDAO.findById(id);
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
