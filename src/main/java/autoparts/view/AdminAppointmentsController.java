package autoparts.view;

import autoparts.AppServices;
import autoparts.exception.InvalidDataException;
import autoparts.exception.PersistenceException;
import autoparts.model.Appointment;
import autoparts.model.AppointmentStatus;
import autoparts.model.Partner;
import autoparts.model.User;
import autoparts.model.WorkshopService;
import autoparts.service.Session;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Controlador de Citas del menú Administrar (AdminAppointments.fxml).
 *
 * Lista las citas de todos los clientes con el servicio, el taller, el
 * cliente, la fecha y el estado, y deja al administrador confirmar las
 * pendientes o cancelar las que todavía no han pasado. Solo llama a servicios
 * a través de AppServices.
 *
 * @author Héctor Guevara
 */
public class AdminAppointmentsController {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy · HH:mm", Locale.of("es", "CO"));

    private static final String ALL = "Todas";
    private static final String PENDING = "Pendientes";
    private static final String CONFIRMED = "Confirmadas";
    private static final String CANCELLED = "Canceladas";

    @FXML
    private Label lblCount;
    @FXML
    private Label lblMessage;
    @FXML
    private VBox listBox;
    @FXML
    private VBox emptyBox;
    @FXML
    private ComboBox<String> cmbFilter;

    /** Nombres de clientes por id, para no volver a leerlos en cada tarjeta. */
    private final Map<Integer, String> userNames = new HashMap<>();

    /**
     * JavaFX llama este método automáticamente al cargar la pantalla.
     */
    @FXML
    private void initialize() {
        cmbFilter.getSelectionModel().select(ALL);
        load();
    }

    /**
     * Lee todas las citas, aplica el filtro de estado y dibuja una tarjeta
     * por cada una.
     */
    @FXML
    void load() {
        lblMessage.setText("");
        listBox.getChildren().clear();
        try {
            loadUserNames();
            List<Appointment> appointments = AppServices.appointments().findAll(Session.getUser());
            int shown = 0;
            for (Appointment appointment : appointments) {
                if (matchesFilter(appointment)) {
                    listBox.getChildren().add(appointmentCard(appointment));
                    shown++;
                }
            }
            boolean empty = shown == 0;
            emptyBox.setVisible(empty);
            emptyBox.setManaged(empty);
            lblCount.setText(empty ? "" : shown == 1 ? "1 cita" : shown + " citas");
        } catch (InvalidDataException | PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
    }

    private void loadUserNames() {
        userNames.clear();
        for (User user : AppServices.users().search("", null)) {
            userNames.put(user.getId(), user.getName());
        }
    }

    private boolean matchesFilter(Appointment appointment) {
        String filter = cmbFilter.getValue();
        if (filter == null || ALL.equals(filter)) {
            return true;
        }
        return switch (filter) {
            case PENDING -> appointment.getStatus() == AppointmentStatus.PENDIENTE;
            case CONFIRMED -> appointment.getStatus() == AppointmentStatus.CONFIRMADA;
            case CANCELLED -> appointment.getStatus() == AppointmentStatus.CANCELADA;
            default -> true;
        };
    }

    /**
     * Tarjeta de una cita: servicio, taller, cliente y fecha a la izquierda;
     * estado y botones Confirmar y Cancelar a la derecha.
     */
    private HBox appointmentCard(Appointment appointment) {
        String serviceName = "Servicio #" + appointment.getServiceId();
        String workshopName = "";
        try {
            WorkshopService service = AppServices.serviceCatalog().findById(appointment.getServiceId()).orElse(null);
            if (service != null) {
                serviceName = service.getName();
                workshopName = AppServices.partners().findById(service.getWorkshopId())
                        .map(Partner::getCompanyName).orElse("");
            }
        } catch (PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
        String clientName = userNames.getOrDefault(appointment.getUserId(), "Cliente #" + appointment.getUserId());

        Label name = new Label(serviceName);
        name.getStyleClass().add("offer-supplier");
        Label workshop = new Label(workshopName);
        workshop.getStyleClass().add("secondary-text");
        Label client = new Label("Cliente: " + clientName);
        Label date = new Label(capitalize(appointment.getDateTime().format(DATE_FORMAT)));
        VBox left = new VBox(4, name, workshop, client, date);

        Label status = new Label(statusText(appointment.getStatus()));
        status.getStyleClass().add(statusStyle(appointment.getStatus()));
        VBox right = new VBox(8, status);
        right.setAlignment(Pos.CENTER_RIGHT);

        boolean upcoming = appointment.getDateTime().isAfter(LocalDateTime.now());
        if (appointment.getStatus() == AppointmentStatus.PENDIENTE && upcoming) {
            Button confirm = new Button("Confirmar");
            confirm.getStyleClass().add("primary-button");
            confirm.setOnAction(event -> confirm(appointment));
            right.getChildren().add(confirm);
        }
        if (appointment.getStatus() != AppointmentStatus.CANCELADA && upcoming) {
            Button cancel = new Button("Cancelar cita");
            cancel.getStyleClass().add("secondary-button");
            cancel.setOnAction(event -> cancel(appointment));
            right.getChildren().add(cancel);
        }

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox card = new HBox(16, left, space, right);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("card");
        return card;
    }

    private void confirm(Appointment appointment) {
        try {
            AppServices.appointments().confirm(Session.getUser(), appointment.getId());
            load();
        } catch (InvalidDataException | PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
    }

    private void cancel(Appointment appointment) {
        try {
            AppServices.appointments().cancelAsAdmin(Session.getUser(), appointment.getId());
            load();
        } catch (InvalidDataException | PersistenceException e) {
            lblMessage.setText(e.getMessage());
        }
    }

    private String statusText(AppointmentStatus status) {
        return switch (status) {
            case PENDIENTE -> "Pendiente";
            case CONFIRMADA -> "Confirmada";
            case CANCELADA -> "Cancelada";
        };
    }

    private String statusStyle(AppointmentStatus status) {
        return switch (status) {
            case PENDIENTE -> "badge-amber";
            case CONFIRMADA -> "badge-green";
            case CANCELADA -> "badge-gray";
        };
    }

    /** Pone la primera letra en mayúscula ("lunes 1 de..." → "Lunes 1 de..."). */
    private String capitalize(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
