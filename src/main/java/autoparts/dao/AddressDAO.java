package autoparts.dao;

import autoparts.model.Address;
import java.util.List;
import java.util.Optional;

/**
 * Operaciones para guardar y consultar las direcciones de los clientes.
 *
 * @author Jahdiel Torres
 */
public interface AddressDAO {

    /**
     * Guarda una dirección nueva.
     *
     * @param address dirección a guardar (sin ID)
     * @return el ID que le asignó la base
     */
    int save(Address address);

    /**
     * Busca una dirección por su ID.
     *
     * @param id identificador de la dirección
     * @return la dirección, o vacío si no existe
     */
    Optional<Address> findById(int id);

    /**
     * Devuelve las direcciones de un cliente, primero la principal.
     *
     * @param userId identificador del cliente
     * @return lista de direcciones (vacía si no tiene)
     */
    List<Address> findByUser(int userId);
}
