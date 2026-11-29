-- =====================================================================
-- ORIGEN · Script 13 · Direcciones, seguimiento de pedidos y aceptación de datos
-- Programación de Computadores III · Universidad Popular del Cesar
-- Motor: Oracle Autonomous Database (Always Free)
-- @author Jahdiel Torres
--
-- Cómo correrlo: Database Actions → SQL → pegar todo → "Ejecutar script" (F5).
-- Va después del 12. Se puede correr varias veces: lo que ya existe no se repite.
--
-- Qué hace:
--   1. USERS.TERMS_ACCEPTED_AT: fecha en que el cliente aceptó los términos y
--      el tratamiento de sus datos personales (Ley 1581 de 2012).
--   2. USER_ADDRESSES.NEIGHBORHOOD: el barrio se escribe como texto. La columna
--      NEIGHBORHOOD_ID pasa a ser opcional (las direcciones viejas la conservan).
--   3. ORDERS.ADDRESS_ID: dirección a la que se envía cada pedido. Es opcional
--      para que los pedidos que ya existen sigan siendo válidos.
--   4. Estados del pedido: PENDIENTE → CONFIRMADO → ENVIADO → ENTREGADO, o CANCELADO.
--   5. TRG_ORDERS_CANCEL: al cancelar un pedido, devuelve el stock.
--   6. PKG_ADDRESSES (nuevo): direcciones de los clientes.
--   7. PKG_ORDERS: el del 06b, más la dirección, LIST_ALL y UPDATE_STATUS.
--
-- Después de correr este script, NO volver a correr el 06b: devolvería
-- PKG_ORDERS a su versión anterior.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1, 2 y 3. Columnas nuevas
-- ---------------------------------------------------------------------
DECLARE
    PROCEDURE add_column(p_table IN VARCHAR2, p_name IN VARCHAR2, p_definition IN VARCHAR2) IS
        v_count NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_count
        FROM USER_TAB_COLUMNS
        WHERE TABLE_NAME = p_table AND COLUMN_NAME = p_name;
        IF v_count = 0 THEN
            EXECUTE IMMEDIATE 'ALTER TABLE ' || p_table || ' ADD (' || p_name || ' ' || p_definition || ')';
        END IF;
    END add_column;
BEGIN
    add_column('USERS', 'TERMS_ACCEPTED_AT', 'DATE');
    add_column('USER_ADDRESSES', 'NEIGHBORHOOD', 'VARCHAR2(80)');
    add_column('ORDERS', 'ADDRESS_ID', 'NUMBER');
END;
/

DECLARE
    v_nullable VARCHAR2(1);
    v_count    NUMBER;
BEGIN
    SELECT NULLABLE INTO v_nullable
    FROM USER_TAB_COLUMNS
    WHERE TABLE_NAME = 'USER_ADDRESSES' AND COLUMN_NAME = 'NEIGHBORHOOD_ID';
    IF v_nullable = 'N' THEN
        EXECUTE IMMEDIATE 'ALTER TABLE USER_ADDRESSES MODIFY (NEIGHBORHOOD_ID NULL)';
    END IF;

    SELECT COUNT(*) INTO v_count FROM USER_CONSTRAINTS WHERE CONSTRAINT_NAME = 'FK_ORDERS_ADDRESS';
    IF v_count = 0 THEN
        EXECUTE IMMEDIATE 'ALTER TABLE ORDERS ADD CONSTRAINT FK_ORDERS_ADDRESS '
                || 'FOREIGN KEY (ADDRESS_ID) REFERENCES USER_ADDRESSES (ID)';
    END IF;
END;
/

-- Las direcciones de prueba toman el nombre de su barrio como texto.
UPDATE USER_ADDRESSES A
SET NEIGHBORHOOD = (SELECT N.NAME FROM NEIGHBORHOODS N WHERE N.ID = A.NEIGHBORHOOD_ID)
WHERE NEIGHBORHOOD IS NULL AND NEIGHBORHOOD_ID IS NOT NULL;
COMMIT;

-- ---------------------------------------------------------------------
-- 4. Estados del pedido
-- ---------------------------------------------------------------------
DECLARE
    v_count NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_count FROM USER_CONSTRAINTS WHERE CONSTRAINT_NAME = 'CK_ORDERS_STATUS';
    IF v_count > 0 THEN
        EXECUTE IMMEDIATE 'ALTER TABLE ORDERS DROP CONSTRAINT CK_ORDERS_STATUS';
    END IF;
    EXECUTE IMMEDIATE 'ALTER TABLE ORDERS ADD CONSTRAINT CK_ORDERS_STATUS CHECK (STATUS IN '
            || '(''PENDIENTE'', ''CONFIRMADO'', ''ENVIADO'', ''ENTREGADO'', ''CANCELADO''))';
END;
/

-- ---------------------------------------------------------------------
-- 5. Devolver el stock al cancelar un pedido
--    Es el contrario de TRG_ORDER_ITEMS_STOCK, que lo resta al comprar.
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER TRG_ORDERS_CANCEL
AFTER UPDATE OF STATUS ON ORDERS
FOR EACH ROW
WHEN (NEW.STATUS = 'CANCELADO' AND OLD.STATUS <> 'CANCELADO')
BEGIN
    FOR item IN (SELECT INVENTORY_ID, QUANTITY FROM ORDER_ITEMS WHERE ORDER_ID = :NEW.ID) LOOP
        UPDATE INVENTORY
        SET STOCK = STOCK + item.QUANTITY
        WHERE ID = item.INVENTORY_ID;
    END LOOP;
END;
/

-- ---------------------------------------------------------------------
-- 6. PKG_ADDRESSES · Direcciones de los clientes
-- ---------------------------------------------------------------------
CREATE OR REPLACE PACKAGE PKG_ADDRESSES AS

    -- Las direcciones de un cliente, primero la principal.
    FUNCTION LIST_BY_USER (p_user_id IN NUMBER) RETURN SYS_REFCURSOR;

    -- La dirección con ese ID (cero o una fila).
    FUNCTION FIND_BY_ID (p_id IN NUMBER) RETURN SYS_REFCURSOR;

    -- Guarda una dirección y devuelve su ID. Si es la primera del cliente,
    -- queda como principal.
    FUNCTION INSERT_ADDRESS (
        p_user_id      IN NUMBER,
        p_neighborhood IN VARCHAR2,
        p_address      IN VARCHAR2
    ) RETURN NUMBER;

END PKG_ADDRESSES;
/

CREATE OR REPLACE PACKAGE BODY PKG_ADDRESSES AS

    FUNCTION LIST_BY_USER (p_user_id IN NUMBER) RETURN SYS_REFCURSOR IS
        c_addresses SYS_REFCURSOR;
    BEGIN
        OPEN c_addresses FOR
            SELECT ID, USER_ID, NEIGHBORHOOD, ADDRESS, IS_MAIN
            FROM USER_ADDRESSES
            WHERE USER_ID = p_user_id
            ORDER BY IS_MAIN DESC, ID;
        RETURN c_addresses;
    END LIST_BY_USER;

    FUNCTION FIND_BY_ID (p_id IN NUMBER) RETURN SYS_REFCURSOR IS
        c_address SYS_REFCURSOR;
    BEGIN
        OPEN c_address FOR
            SELECT ID, USER_ID, NEIGHBORHOOD, ADDRESS, IS_MAIN
            FROM USER_ADDRESSES
            WHERE ID = p_id;
        RETURN c_address;
    END FIND_BY_ID;

    FUNCTION INSERT_ADDRESS (
        p_user_id      IN NUMBER,
        p_neighborhood IN VARCHAR2,
        p_address      IN VARCHAR2
    ) RETURN NUMBER IS
        v_id    NUMBER;
        v_count NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_count FROM USER_ADDRESSES WHERE USER_ID = p_user_id;
        INSERT INTO USER_ADDRESSES (USER_ID, NEIGHBORHOOD, ADDRESS, IS_MAIN)
        VALUES (p_user_id, p_neighborhood, p_address, CASE WHEN v_count = 0 THEN 'S' ELSE 'N' END)
        RETURNING ID INTO v_id;
        RETURN v_id;
    END INSERT_ADDRESS;

END PKG_ADDRESSES;
/

-- ---------------------------------------------------------------------
-- 7. PKG_ORDERS · Pedidos (reemplaza al del 06b)
-- ---------------------------------------------------------------------
CREATE OR REPLACE PACKAGE PKG_ORDERS AS

    -- El pedido con ese ID, sin sus líneas (cero o una fila).
    FUNCTION FIND_BY_ID (p_id IN NUMBER) RETURN SYS_REFCURSOR;

    -- Los pedidos de un usuario, del más reciente al más antiguo, sin sus líneas.
    FUNCTION LIST_BY_USER (p_user_id IN NUMBER) RETURN SYS_REFCURSOR;

    -- Todos los pedidos, del más reciente al más antiguo, sin sus líneas.
    -- Los usa el administrador para coordinarlos.
    FUNCTION LIST_ALL RETURN SYS_REFCURSOR;

    -- Las líneas de un pedido, ordenadas por ID.
    FUNCTION LIST_ITEMS (p_order_id IN NUMBER) RETURN SYS_REFCURSOR;

    -- Guarda la fila de ORDERS y devuelve el ID que le dio Oracle.
    FUNCTION INSERT_ORDER (
        p_user_id    IN NUMBER,
        p_order_date IN DATE,
        p_status     IN VARCHAR2,
        p_total      IN NUMBER,
        p_address_id IN NUMBER
    ) RETURN NUMBER;

    -- Guarda una línea del pedido y devuelve el ID que le dio Oracle.
    -- Aquí el disparador revisa y resta el stock.
    FUNCTION INSERT_ORDER_ITEM (
        p_order_id      IN NUMBER,
        p_inventory_id  IN NUMBER,
        p_quantity      IN NUMBER,
        p_unit_price    IN NUMBER,
        p_shipping_cost IN NUMBER
    ) RETURN NUMBER;

    -- Cambia el estado de un pedido y devuelve cuántas filas cambió (0 si no
    -- existe). Si pasa a CANCELADO, TRG_ORDERS_CANCEL devuelve el stock.
    FUNCTION UPDATE_STATUS (p_id IN NUMBER, p_status IN VARCHAR2) RETURN NUMBER;

END PKG_ORDERS;
/

CREATE OR REPLACE PACKAGE BODY PKG_ORDERS AS

    FUNCTION FIND_BY_ID (p_id IN NUMBER) RETURN SYS_REFCURSOR IS
        c_order SYS_REFCURSOR;
    BEGIN
        OPEN c_order FOR
            SELECT ID, USER_ID, ORDER_DATE, STATUS, ADDRESS_ID
            FROM ORDERS
            WHERE ID = p_id;
        RETURN c_order;
    END FIND_BY_ID;

    FUNCTION LIST_BY_USER (p_user_id IN NUMBER) RETURN SYS_REFCURSOR IS
        c_orders SYS_REFCURSOR;
    BEGIN
        OPEN c_orders FOR
            SELECT ID, USER_ID, ORDER_DATE, STATUS, ADDRESS_ID
            FROM ORDERS
            WHERE USER_ID = p_user_id
            ORDER BY ID DESC;
        RETURN c_orders;
    END LIST_BY_USER;

    FUNCTION LIST_ALL RETURN SYS_REFCURSOR IS
        c_orders SYS_REFCURSOR;
    BEGIN
        OPEN c_orders FOR
            SELECT ID, USER_ID, ORDER_DATE, STATUS, ADDRESS_ID
            FROM ORDERS
            ORDER BY ID DESC;
        RETURN c_orders;
    END LIST_ALL;

    FUNCTION LIST_ITEMS (p_order_id IN NUMBER) RETURN SYS_REFCURSOR IS
        c_items SYS_REFCURSOR;
    BEGIN
        OPEN c_items FOR
            SELECT ID, ORDER_ID, INVENTORY_ID, QUANTITY, UNIT_PRICE, SHIPPING_COST
            FROM ORDER_ITEMS
            WHERE ORDER_ID = p_order_id
            ORDER BY ID;
        RETURN c_items;
    END LIST_ITEMS;

    FUNCTION INSERT_ORDER (
        p_user_id    IN NUMBER,
        p_order_date IN DATE,
        p_status     IN VARCHAR2,
        p_total      IN NUMBER,
        p_address_id IN NUMBER
    ) RETURN NUMBER IS
        v_id NUMBER;
    BEGIN
        INSERT INTO ORDERS (USER_ID, ORDER_DATE, STATUS, TOTAL, ADDRESS_ID)
        VALUES (p_user_id, p_order_date, p_status, p_total, p_address_id)
        RETURNING ID INTO v_id;
        RETURN v_id;
    END INSERT_ORDER;

    FUNCTION INSERT_ORDER_ITEM (
        p_order_id      IN NUMBER,
        p_inventory_id  IN NUMBER,
        p_quantity      IN NUMBER,
        p_unit_price    IN NUMBER,
        p_shipping_cost IN NUMBER
    ) RETURN NUMBER IS
        v_id NUMBER;
    BEGIN
        INSERT INTO ORDER_ITEMS (ORDER_ID, INVENTORY_ID, QUANTITY, UNIT_PRICE, SHIPPING_COST)
        VALUES (p_order_id, p_inventory_id, p_quantity, p_unit_price, p_shipping_cost)
        RETURNING ID INTO v_id;
        RETURN v_id;
    END INSERT_ORDER_ITEM;

    FUNCTION UPDATE_STATUS (p_id IN NUMBER, p_status IN VARCHAR2) RETURN NUMBER IS
    BEGIN
        UPDATE ORDERS SET STATUS = p_status WHERE ID = p_id;
        RETURN SQL%ROWCOUNT;
    END UPDATE_STATUS;

END PKG_ORDERS;
/

-- Verificación: deben salir los dos paquetes y el disparador como VALID.
SELECT OBJECT_NAME, OBJECT_TYPE, STATUS
FROM USER_OBJECTS
WHERE OBJECT_NAME IN ('PKG_ADDRESSES', 'PKG_ORDERS', 'TRG_ORDERS_CANCEL')
ORDER BY OBJECT_NAME, OBJECT_TYPE;
