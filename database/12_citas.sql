-- =====================================================================
-- ORIGEN · Script 12 · Tabla de citas con los talleres
-- Programación de Computadores III · Universidad Popular del Cesar
-- Motor: Oracle Autonomous Database (Always Free)
-- @author Héctor Guevara
--
-- Cómo correrlo: Database Actions → SQL → pegar todo → "Ejecutar script" (F5).
-- Va de último en el orden de los scripts. Después de correrlo, volver a
-- correr 06d_paquetes_citas.sql (el paquete PKG_APPOINTMENTS usa esta tabla).
-- =====================================================================

CREATE TABLE APPOINTMENTS (
    ID                NUMBER GENERATED ALWAYS AS IDENTITY,
    USER_ID           NUMBER NOT NULL,
    SERVICE_ID        NUMBER NOT NULL,
    APPOINTMENT_DATE  DATE NOT NULL,                 -- fecha y hora de la cita
    STATUS            VARCHAR2(12) DEFAULT 'PENDIENTE' NOT NULL,
    CONSTRAINT PK_APPOINTMENTS PRIMARY KEY (ID),
    CONSTRAINT FK_APPOINTMENTS_USER FOREIGN KEY (USER_ID) REFERENCES USERS (ID),
    CONSTRAINT FK_APPOINTMENTS_SERVICE FOREIGN KEY (SERVICE_ID) REFERENCES SERVICES (ID),
    CONSTRAINT CK_APPOINTMENTS_STATUS CHECK (STATUS IN ('PENDIENTE', 'CONFIRMADA', 'CANCELADA'))
);

CREATE INDEX IX_APPOINTMENTS_USER     ON APPOINTMENTS (USER_ID);
CREATE INDEX IX_APPOINTMENTS_SERVICE  ON APPOINTMENTS (SERVICE_ID);
