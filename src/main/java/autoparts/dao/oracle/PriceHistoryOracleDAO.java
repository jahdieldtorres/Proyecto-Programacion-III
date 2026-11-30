package autoparts.dao.oracle;

import autoparts.dao.PriceHistoryDAO;
import autoparts.exception.PersistenceException;
import autoparts.model.PriceChange;
import autoparts.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Consulta la tabla PRICE_HISTORY de Oracle. Es una consulta directa (como
 * ComponentImageOracleDAO), así que no necesita ningún script nuevo en la
 * base de datos.
 *
 * @author Héctor Guevara
 */
public class PriceHistoryOracleDAO implements PriceHistoryDAO {

    private static final String LIST_BY_INVENTORY =
            "SELECT CHANGE_DATE, OLD_PRICE, NEW_PRICE FROM PRICE_HISTORY "
            + "WHERE INVENTORY_ID = ? ORDER BY CHANGE_DATE, ID";

    @Override
    public List<PriceChange> listByInventory(int inventoryId) {
        List<PriceChange> changes = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(LIST_BY_INVENTORY)) {
            statement.setInt(1, inventoryId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    changes.add(new PriceChange(
                            result.getTimestamp("CHANGE_DATE").toLocalDateTime().toLocalDate(),
                            result.getInt("OLD_PRICE"),
                            result.getInt("NEW_PRICE")));
                }
            }
        } catch (SQLException e) {
            throw new PersistenceException("No se pudo leer el historial de precios.", e);
        }
        return changes;
    }
}
