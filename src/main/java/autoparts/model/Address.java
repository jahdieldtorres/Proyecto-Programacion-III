package autoparts.model;

/**
 * Dirección de entrega de un cliente: barrio y dirección escritos por él.
 * Un cliente puede tener varias; la primera que guarda queda como principal.
 * Corresponde a una fila de USER_ADDRESSES.
 *
 * @author Jahdiel Torres
 */
public class Address {

    private int id;
    private final int userId;
    private final String neighborhood;
    private final String address;
    private final boolean main;

    public Address(int id, int userId, String neighborhood, String address, boolean main) {
        this.id = id;
        this.userId = userId;
        this.neighborhood = neighborhood;
        this.address = address;
        this.main = main;
    }

    /**
     * Texto para mostrar la dirección completa, por ejemplo
     * "Calle 15 # 8-20, Los Músicos".
     */
    @Override
    public String toString() {
        return address + ", " + neighborhood;
    }

    public int getId() { return id; }

    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }

    public String getNeighborhood() { return neighborhood; }

    public String getAddress() { return address; }

    public boolean isMain() { return main; }
}
