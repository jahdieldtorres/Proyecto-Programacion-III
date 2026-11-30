package autoparts.model;

import java.time.LocalDate;

/**
 * Un cambio de precio de una oferta: qué día pasó y de cuánto a cuánto. Lo
 * guarda solo el disparador TRG_INVENTORY_PRICE en la tabla PRICE_HISTORY
 * cada vez que cambia el precio de un inventario.
 *
 * @param date     día en que cambió el precio
 * @param oldPrice precio anterior, en pesos
 * @param newPrice precio nuevo, en pesos
 *
 * @author Héctor Guevara
 */
public record PriceChange(LocalDate date, int oldPrice, int newPrice) {
}
