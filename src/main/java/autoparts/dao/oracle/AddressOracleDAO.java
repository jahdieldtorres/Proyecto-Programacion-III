package autoparts.dao.oracle;

import autoparts.dao.AddressDAO;
import autoparts.exception.PersistenceException;
import autoparts.model.Address;
import autoparts.util.DatabaseConnection;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Guarda y consulta las direcciones de los clientes en Oracle, a través del
 * paquete PKG_ADDRESSES (script 13).
 *
 * @author Jahdiel Torres
 */
public class AddressOracleDAO implements AddressDAO {

    private static final String CALL_INSERT = "{ ? = call PKG_ADDRESSES.INSERT_ADDRESS(?, ?, ?) }";
    private static final String CALL_FIND_BY_ID = "{ ? = call PKG_ADDRESSES.FIND_BY_ID(?) }";
    private static final String CALL_LIST_BY_USER = "{ ? = call PKG_ADDRESSES.LIST_BY_USER(?) }";

    @Override
    public int save(Address address) {
        try (Connection connection = DatabaseConnection.getConnection();
                CallableStatement call = connection.prepareCall(CALL_INSERT)) {
            call.registerOutParameter(1, Types.NUMERIC); // ID nuevo
            call.setInt(2, address.getUserId());
            call.setString(3, address.getNeighborhood());
            call.setString(4, address.getAddress());
            call.execute();
            return call.getInt(1);
        } catch (SQLException e) {
            throw new PersistenceException("No se pudo guardar la dirección.", e);
        }
    }

    @Override
    public Optional<Address> findById(int id) {
        List<Address> found = query(CALL_FIND_BY_ID, id, "No se pudo buscar la dirección.");
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Override
    public List<Address> findByUser(int userId) {
        return query(CALL_LIST_BY_USER, userId, "No se pudieron leer las direcciones.");
    }

    /**
     * Llama una función del paquete que recibe un ID y devuelve un cursor de direcciones.
     */
    private List<Address> query(String sql, int id, String errorMessage) {
        List<Address> addresses = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
                CallableStatement call = connection.prepareCall(sql)) {
            call.registerOutParameter(1, Types.REF_CURSOR);
            call.setInt(2, id);
            call.execute();
            try (ResultSet result = (ResultSet) call.getObject(1)) {
                while (result.next()) {
                    addresses.add(mapRow(result));
                }
            }
        } catch (SQLException e) {
            throw new PersistenceException(errorMessage, e);
        }
        return addresses;
    }

    private Address mapRow(ResultSet result) throws SQLException {
        return new Address(result.getInt("ID"), result.getInt("USER_ID"),
                result.getString("NEIGHBORHOOD"), result.getString("ADDRESS"),
                "S".equals(result.getString("IS_MAIN")));
    }
}
