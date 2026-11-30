-- =====================================================================
-- ORIGEN · Script 14 · Socios nuevos: 4 talleres y 2 almacenes
-- Programación de Computadores III · Universidad Popular del Cesar
-- Motor: Oracle Autonomous Database (Always Free)
-- @author Jahdiel Torres
--
-- Cómo correrlo: Database Actions → SQL → pegar todo → "Ejecutar script" (F5).
-- Va después del 13 (necesita 09 por PARTNERS.DESCRIPTION). Se puede correr
-- varias veces: lo que ya existe no se repite (socios por NIT, servicios por
-- taller y nombre, ofertas activas por almacén y repuesto).
--
-- Qué hace: pasa de 2 talleres y 4 almacenes a 6 talleres y 6 almacenes.
--   Talleres nuevos (cada uno con 4 servicios y su tarifa vigente):
--     Mecánica y Diagnóstico Sicarare ......... Motor y diagnóstico
--     Electroauto Villa Corelca ............... Sistema eléctrico
--     Latonería y Pintura Dangond ............. Latonería y pintura
--     Moto Taller Garupal ..................... Motos
--   Almacenes nuevos (con ofertas de repuestos que ya están en COMPONENTS):
--     Autopartes 12 de Octubre ................ repuestos de carro
--     Llantas, Rines y Motos del Valle ........ llantas, rines y repuestos de moto
--
-- Los ID los genera la base; los vínculos se hacen por NIT y por REFERENCE
-- del repuesto, así que no dependen del orden de los INSERT.
--
-- Datos de prueba: NIT, teléfonos y direcciones son inventados. Las coordenadas
-- son aproximadas de cada barrio (como las de los socios actuales); se pueden
-- ajustar desde Socios → Editar sin tocar este script. Las fotos no se cargan
-- aquí: se suben desde el formulario de socios.
-- Los precios de las ofertas parten del promedio de las ofertas actuales de
-- cada repuesto, con una variación de ±5 %.
-- =====================================================================

SET DEFINE OFF;

DECLARE
    -- Fecha de inicio de las tarifas nuevas.
    c_fee_start CONSTANT DATE := DATE '2026-11-29';

    FUNCTION partner_id(p_tax_id IN VARCHAR2) RETURN NUMBER IS
        v_id NUMBER;
    BEGIN
        SELECT ID INTO v_id FROM PARTNERS WHERE TAX_ID = p_tax_id;
        RETURN v_id;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            RAISE_APPLICATION_ERROR(-20100, 'No existe el socio con NIT ' || p_tax_id);
    END partner_id;

    -- Taller: fila en PARTNERS y en WORKSHOPS (si el NIT no existe todavía).
    PROCEDURE add_workshop(
        p_name IN VARCHAR2, p_tax_id IN VARCHAR2, p_phone IN VARCHAR2,
        p_address IN VARCHAR2, p_latitude IN NUMBER, p_longitude IN NUMBER,
        p_description IN VARCHAR2, p_specialty IN VARCHAR2, p_bays IN NUMBER
    ) IS
        v_count NUMBER;
        v_id    NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_count FROM PARTNERS WHERE TAX_ID = p_tax_id;
        IF v_count = 0 THEN
            INSERT INTO PARTNERS (PARTNER_TYPE, COMPANY_NAME, TAX_ID, PHONE, STATUS,
                                  REGISTRATION_DATE, ADDRESS, LATITUDE, LONGITUDE, DESCRIPTION)
            VALUES ('TALLER', p_name, p_tax_id, p_phone, 'ACTIVO',
                    c_fee_start, p_address, p_latitude, p_longitude, p_description)
            RETURNING ID INTO v_id;
            INSERT INTO WORKSHOPS (PARTNER_ID, SPECIALTY, BAY_COUNT)
            VALUES (v_id, p_specialty, p_bays);
        END IF;
    END add_workshop;

    -- Almacén (proveedor): fila en PARTNERS y en SUPPLIERS (si el NIT no existe todavía).
    PROCEDURE add_supplier(
        p_name IN VARCHAR2, p_tax_id IN VARCHAR2, p_phone IN VARCHAR2,
        p_address IN VARCHAR2, p_latitude IN NUMBER, p_longitude IN NUMBER,
        p_description IN VARCHAR2, p_delivery_days IN NUMBER
    ) IS
        v_count NUMBER;
        v_id    NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_count FROM PARTNERS WHERE TAX_ID = p_tax_id;
        IF v_count = 0 THEN
            INSERT INTO PARTNERS (PARTNER_TYPE, COMPANY_NAME, TAX_ID, PHONE, STATUS,
                                  REGISTRATION_DATE, ADDRESS, LATITUDE, LONGITUDE, DESCRIPTION)
            VALUES ('PROVEEDOR', p_name, p_tax_id, p_phone, 'ACTIVO',
                    c_fee_start, p_address, p_latitude, p_longitude, p_description)
            RETURNING ID INTO v_id;
            INSERT INTO SUPPLIERS (PARTNER_ID, DELIVERY_DAYS)
            VALUES (v_id, p_delivery_days);
        END IF;
    END add_supplier;

    -- Servicio de un taller y su tarifa vigente (si el taller no tiene ya un servicio con ese nombre).
    PROCEDURE add_service(
        p_workshop_tax_id IN VARCHAR2, p_name IN VARCHAR2,
        p_description IN VARCHAR2, p_amount IN NUMBER
    ) IS
        v_workshop NUMBER := partner_id(p_workshop_tax_id);
        v_count    NUMBER;
        v_service  NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_count
        FROM SERVICES
        WHERE WORKSHOP_ID = v_workshop AND NAME = p_name;
        IF v_count = 0 THEN
            INSERT INTO SERVICES (WORKSHOP_ID, NAME, DESCRIPTION, STATUS)
            VALUES (v_workshop, p_name, p_description, 'ACTIVO')
            RETURNING ID INTO v_service;
            INSERT INTO FEES (SERVICE_ID, AMOUNT, START_DATE, STATUS)
            VALUES (v_service, p_amount, c_fee_start, 'ACTIVO');
        END IF;
    END add_service;

    -- Oferta de un almacén por REFERENCE del repuesto (si no tiene ya una oferta activa de ese repuesto).
    PROCEDURE add_offer(
        p_supplier_tax_id IN VARCHAR2, p_reference IN VARCHAR2,
        p_price IN NUMBER, p_stock IN NUMBER, p_shipping IN NUMBER,
        p_warranty IN NUMBER, p_condition IN VARCHAR2, p_description IN VARCHAR2
    ) IS
        v_supplier  NUMBER := partner_id(p_supplier_tax_id);
        v_component NUMBER;
        v_count     NUMBER;
    BEGIN
        BEGIN
            SELECT ID INTO v_component FROM COMPONENTS WHERE REFERENCE = p_reference;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                RAISE_APPLICATION_ERROR(-20101, 'No existe el repuesto con referencia ' || p_reference);
        END;
        SELECT COUNT(*) INTO v_count
        FROM INVENTORY
        WHERE SUPPLIER_ID = v_supplier AND COMPONENT_ID = v_component AND STATUS = 'ACTIVO';
        IF v_count = 0 THEN
            INSERT INTO INVENTORY (SUPPLIER_ID, COMPONENT_ID, PRICE, STOCK, SHIPPING_COST,
                                   WARRANTY_MONTHS, CONDITION, DESCRIPTION, STATUS)
            VALUES (v_supplier, v_component, p_price, p_stock, p_shipping,
                    p_warranty, p_condition, p_description, 'ACTIVO');
        END IF;
    END add_offer;
BEGIN
    -- 1. Socios
    add_workshop('Mecánica y Diagnóstico Sicarare', '900701001-1', '3011010101',
                 'Carrera 9 # 20-35, Sicarare', 10.4795, -73.2415,
                 'Taller de motor y diagnóstico con escáner: afinación, cambio de aceite, correas y revisión de fallas. Cuenta con 5 bahías de trabajo.',
                 'Motor y diagnóstico', 5);
    add_workshop('Electroauto Villa Corelca', '900702002-2', '3012020202',
                 'Calle 38 # 12-18, Villa Corelca', 10.4335, -73.261,
                 'Taller de sistema eléctrico para carro: baterías, alternadores, motores de arranque, luces y fusibles. Atención con 3 bahías de trabajo.',
                 'Sistema eléctrico', 3);
    add_workshop('Latonería y Pintura Dangond', '900703003-3', '3013030303',
                 'Calle 14 # 22-40, Dangond', 10.469, -73.27,
                 'Taller de latonería y pintura: reparación de abolladuras, pintura por piezas y pulido. Cuenta con 4 bahías de trabajo.',
                 'Latonería y pintura', 4);
    add_workshop('Moto Taller Garupal', '900704004-4', '3014040404',
                 'Carrera 7 # 31-12, Garupal', 10.4895, -73.257,
                 'Taller de motocicletas: mantenimiento general, kit de arrastre, frenos y afinación. Atención rápida con 3 bahías de trabajo.',
                 'Motos', 3);
    add_supplier('Autopartes 12 de Octubre', '900705005-5', '3015050505',
                 'Calle 22 # 4-55, 12 de Octubre', 10.456, -73.2455,
                 'Almacén de repuestos para carro en el barrio 12 de Octubre. Frenos, filtros, bujías, sistema eléctrico y suspensión, con entrega en 2 días.', 2);
    add_supplier('Llantas, Rines y Motos del Valle', '900706006-6', '3016060606',
                 'Carrera 18 # 8-30, Cañaguate', 10.4585, -73.2635,
                 'Almacén de llantas y rines para carro, camioneta y motocicleta, con repuestos de moto: kit de arrastre, bujías y pastillas. Entrega en 3 días.', 3);

    -- 2. Servicios y tarifas de los talleres nuevos
    -- Mecánica y Diagnóstico Sicarare
    add_service('900701001-1', 'Diagnóstico con escáner',
                'Lectura de códigos de falla y revisión de sensores del motor', 70000);
    add_service('900701001-1', 'Cambio de aceite y filtro',
                'Mano de obra del cambio de aceite y filtro, con revisión de niveles', 45000);
    add_service('900701001-1', 'Cambio de correa de accesorios',
                'Reemplazo de la correa multi-V y revisión del tensor', 55000);
    add_service('900701001-1', 'Afinación del motor',
                'Cambio de bujías y filtros y calibración del motor', 150000);
    -- Electroauto Villa Corelca
    add_service('900702002-2', 'Revisión del sistema eléctrico',
                'Prueba de batería, fusibles, luces y cableado', 40000);
    add_service('900702002-2', 'Cambio de batería',
                'Instalación de la batería y prueba de carga', 25000);
    add_service('900702002-2', 'Revisión de alternador y motor de arranque',
                'Diagnóstico y prueba de carga del alternador y del motor de arranque', 85000);
    add_service('900702002-2', 'Reparación de luces y fusibles',
                'Cambio de bombillos, fusibles y revisión del circuito de luces', 35000);
    -- Latonería y Pintura Dangond
    add_service('900703003-3', 'Reparación de abolladuras',
                'Enderezado de latonería sin cambiar la pieza', 180000);
    add_service('900703003-3', 'Pintura de pieza',
                'Preparación y pintura de una pieza de la carrocería', 250000);
    add_service('900703003-3', 'Pulido y brillado',
                'Pulido completo de la pintura y brillado', 120000);
    add_service('900703003-3', 'Retoque de rayones',
                'Retoque de rayones y raspones superficiales', 90000);
    -- Moto Taller Garupal
    add_service('900704004-4', 'Mantenimiento general de moto',
                'Revisión de frenos, cadena, aceite y luces', 80000);
    add_service('900704004-4', 'Cambio de kit de arrastre',
                'Cambio de cadena, piñón y plato', 50000);
    add_service('900704004-4', 'Cambio de pastillas de freno de moto',
                'Reemplazo de pastillas delanteras o traseras de motocicleta', 25000);
    add_service('900704004-4', 'Afinación de motocicleta',
                'Cambio de bujía y filtro de aire, y calibración del motor', 70000);

    -- 3. Inventario de los almacenes nuevos (repuestos que ya existen en COMPONENTS)
    -- Autopartes 12 de Octubre
    add_offer('900705005-5', 'PF-1234', 170000, 14, 14000, 8, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Pastillas de freno delanteras
    add_offer('900705005-5', 'PF-1235', 95500, 22, 10000, 6, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Pastillas de freno traseras
    add_offer('900705005-5', 'PF-2201', 161500, 9, 10000, 6, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Pastillas de freno delanteras cerámicas
    add_offer('900705005-5', 'DF-4410', 231500, 30, 16000, 9, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Disco de freno ventilado
    add_offer('900705005-5', 'DF-4421', 143500, 6, 11000, 6, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Disco de freno trasero sólido
    add_offer('900705005-5', 'CF-3320', 367500, 18, 14000, 6, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Caliper de freno delantero
    add_offer('900705005-5', 'MF-1140', 42000, 12, 8000, 6, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Manguera de freno flexible
    add_offer('900705005-5', 'FO-3301', 31000, 25, 9000, 4, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Filtro de aceite
    add_offer('900705005-5', 'FA-5510', 28000, 8, 8000, 3, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Filtro de aire
    add_offer('900705005-5', 'FA-4400', 41000, 16, 10000, 6, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Filtro de aire de motor
    add_offer('900705005-5', 'BKR6E', 14500, 35, 10000, 6, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Bujía NGK BKR6E
    add_offer('900705005-5', 'BI-7742', 23000, 14, 8000, 6, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Bujía de iridio
    add_offer('900705005-5', 'BT-1245', 290500, 22, 15000, 12, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Batería 12V 45Ah
    add_offer('900705005-5', 'BT-1260', 356000, 9, 15000, 12, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Batería Bosch S4 12 V 60 Ah
    add_offer('900705005-5', 'AL-9001', 369000, 30, 14000, 6, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Alternador reacondicionado
    add_offer('900705005-5', 'MA-8801', 350000, 6, 11000, 12, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Motor de arranque
    add_offer('900705005-5', 'BO-4401', 88000, 18, 10000, 12, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Bobina de encendido
    add_offer('900705005-5', 'PH-H4-12342', 24500, 12, 8000, 12, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Bombillo H4 Philips 12 V 60/55 W
    add_offer('900705005-5', 'AD-9021', 137000, 25, 20000, 12, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Amortiguador delantero
    add_offer('900705005-5', 'AT-9130', 189000, 8, 14000, 12, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Amortiguador trasero
    add_offer('900705005-5', 'CR-8800', 84000, 16, 8000, 12, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Cojinete de rueda (Balero)
    add_offer('900705005-5', 'BC-9910', 151500, 35, 15000, 12, 'NUEVO',
              'Autopartes 12 de Octubre: Producto nuevo, sin uso. Retiro en la tienda del barrio 12 de Octubre o envío a toda la ciudad.');  -- Brazo de control de suspensión (Tijera)
    -- Llantas, Rines y Motos del Valle
    add_offer('900706006-6', 'MP4-2055516', 531500, 10, 8000, 14, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Llanta Michelin Primacy 4
    add_offer('900706006-6', 'BT5-1956515', 386500, 6, 22000, 9, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Llanta Bridgestone Turanza T005
    add_offer('900706006-6', 'GY-1856515', 299000, 18, 9000, 12, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Llanta Goodyear Assurance 185/65 R15
    add_offer('900706006-6', 'PI-1756514', 262500, 4, 15000, 12, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Llanta Pirelli Cinturato P1 175/65 R14
    add_offer('900706006-6', 'MI-1955516', 389000, 12, 24000, 12, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Llanta Michelin Energy XM2+ 195/55 R16
    add_offer('900706006-6', 'BR-2656517', 679000, 8, 14000, 12, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Llanta Bridgestone Dueler H/T 265/65 R17
    add_offer('900706006-6', 'RA-17-5114', 640000, 20, 32000, 9, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Rin de aleación 17 pulgadas
    add_offer('900706006-6', 'RA-15-4101', 294500, 5, 24000, 6, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Rin de aleación 15 pulgadas
    add_offer('900706006-6', 'RA-16-5108', 318000, 15, 9000, 6, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Rin de aleación 16 pulgadas
    add_offer('900706006-6', 'RA-14-4100', 160500, 9, 15000, 6, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Rin de acero 14 pulgadas
    add_offer('900706006-6', 'RA-15-4100', 198500, 10, 18000, 4, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Rin de acero 15 pulgadas
    add_offer('900706006-6', 'PI-M1107017', 180500, 6, 22000, 12, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Llanta Pirelli Sport Demon 110/70-17 para motocicleta
    add_offer('900706006-6', 'PF-M150', 29000, 18, 15000, 6, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Pastillas de freno para motocicleta
    add_offer('900706006-6', 'CR8E', 15500, 4, 15000, 6, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Bujía NGK CR8E para motocicleta
    add_offer('900706006-6', 'KA-4281', 65000, 12, 12000, 12, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Kit de arrastre 428H para motocicleta
    add_offer('900706006-6', 'MT-150-M', 1392000, 8, 40000, 6, 'NUEVO',
              'Llantas, Rines y Motos del Valle: Producto nuevo, sin uso. Retiro en la tienda de Cañaguate o envío a toda la ciudad.');  -- Motor 150cc para motocicleta

    COMMIT;
END;
/

-- ---------------------------------------------------------------------
-- Revisión: con los datos de 02 a 13 deben salir 6 talleres, 6 almacenes,
-- 22 servicios (6 + 16) y cada uno con una tarifa vigente.
-- ---------------------------------------------------------------------
SELECT 'Talleres' AS CONCEPTO, COUNT(*) AS FILAS, 6 AS ESPERADAS FROM WORKSHOPS
UNION ALL SELECT 'Almacenes', COUNT(*), 6 FROM SUPPLIERS
UNION ALL SELECT 'Socios activos', COUNT(*), 12 FROM PARTNERS WHERE STATUS = 'ACTIVO'
UNION ALL SELECT 'Servicios', COUNT(*), 22 FROM SERVICES
UNION ALL SELECT 'Servicios con tarifa vigente', COUNT(DISTINCT SERVICE_ID), 22 FROM FEES WHERE STATUS = 'ACTIVO'
UNION ALL SELECT 'Ofertas de Autopartes 12 de Octubre', COUNT(*), 22 FROM INVENTORY I JOIN PARTNERS P ON P.ID = I.SUPPLIER_ID WHERE P.TAX_ID = '900705005-5'
UNION ALL SELECT 'Ofertas de Llantas, Rines y Motos del Valle', COUNT(*), 16 FROM INVENTORY I JOIN PARTNERS P ON P.ID = I.SUPPLIER_ID WHERE P.TAX_ID = '900706006-6';
