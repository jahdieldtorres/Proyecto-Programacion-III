package autoparts.dao;

import autoparts.model.Appointment;
import autoparts.model.AppointmentStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Operaciones para guardar y consultar las citas de los clientes con los
 * talleres.
 *
 * AppointmentService depende de esta interfaz y no de cómo se guardan los
 * datos. Hoy la implementa AppointmentOracleDAO.
 *
 * @author Héctor Guevara
 */
public interface AppointmentDAO {

    /**
     * Guarda una cita nueva y le asigna al objeto el identificador que generó la base.
     *
     * @param appointment cita a guardar
     */
    void save(Appointment appointment);

    /**
     * Busca una cita por su identificador.
     *
     * @param id identificador de la cita
     * @return la cita, o vacío si no existe
     */
    Optional<Appointment> findById(int id);

    /**
     * Devuelve las citas de un cliente, de la más próxima a la más antigua.
     *
     * @param userId identificador del cliente
     * @return lista de citas del cliente
     */
    List<Appointment> findByUser(int userId);

    /**
     * Cambia el estado de una cita.
     *
     * @param id     identificador de la cita
     * @param status estado nuevo
     * @return true si la cita existía y se actualizó
     */
    boolean updateStatus(int id, AppointmentStatus status);

    /**
     * Devuelve todas las citas de todos los clientes, de la más próxima a la
     * más antigua. Lo usa el administrador.
     *
     * @return lista de todas las citas
     */
    List<Appointment> findAll();

    /**
     * Cuenta las citas no canceladas que un taller tiene a una fecha y hora
     * (de cualquiera de sus servicios y de cualquier cliente).
     *
     * @param workshopId identificador del taller
     * @param dateTime   fecha y hora de la cita
     * @return número de citas vigentes a esa hora (0 si el taller está libre)
     */
    int countActiveAtWorkshop(int workshopId, LocalDateTime dateTime);

    /**
     * Devuelve cuántas bahías tiene un taller, es decir, cuántos carros puede
     * atender a la vez.
     *
     * @param workshopId identificador del taller
     * @return número de bahías del taller
     */
    int bayCount(int workshopId);
}
