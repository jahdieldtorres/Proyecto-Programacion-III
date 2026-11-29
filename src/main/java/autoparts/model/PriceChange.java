package autoparts.model;

import java.time.LocalDateTime;

/**
 * Un cambio de precio de una oferta: de qué precio a qué precio y cuándo.
 * Lo guarda solo la base de datos (disparador TRG_INVENTORY_PRICE) en la tabla
 * PRICE_HISTORY cada vez que cambia el precio de un inventario.
 *
 * @param date     fecha y hora del cambio
 * @param oldPrice precio anterior, en pesos
 * @param newPrice precio nuevo, en pesos
 *
 * @author Héctor Guevara
 */
public record PriceChange(LocalDateTime date, int oldPrice, int newPrice) {
}
