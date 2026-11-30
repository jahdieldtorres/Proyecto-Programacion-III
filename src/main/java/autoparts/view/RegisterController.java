package autoparts.view;

import autoparts.AppServices;
import autoparts.exception.InvalidDataException;
import autoparts.exception.PersistenceException;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controlador de la pantalla de registro de clientes (Register.fxml).
 *
 * Pide los datos de la cuenta, la dirección de entrega (barrio y dirección)
 * y la aceptación de los términos y del tratamiento de datos personales.
 *
 * @author Jahdiel Torres
 */
public class RegisterController {

    private static final String TERMS = """
            Al crear tu cuenta autorizas a ORIGEN a guardar y usar tu nombre, tu correo y tu \
            dirección solo para gestionar tus pedidos y coordinar la entrega con los almacenes \
            aliados, según la Ley 1581 de 2012 de protección de datos personales.

            ORIGEN no vende ni comparte tus datos con terceros para otros fines. Puedes pedir \
            que se actualicen o se borren escribiendo al administrador.""";

    @FXML
    private TextField txtName;
    @FXML
    private TextField txtEmail;
    @FXML
    private PasswordField txtPassword;
    @FXML
    private PasswordField txtConfirmation;
    @FXML
    private TextField txtNeighborhood;
    @FXML
    private TextField txtAddress;
    @FXML
    private CheckBox chkTerms;
    @FXML
    private Label lblMessage;
    @FXML
    private Label lblSuccess;

    /**
     * Valida la dirección, crea la cuenta y guarda su dirección como principal.
     * La dirección se valida primero para no crear una cuenta sin dirección.
     */
    @FXML
    private void register() {
        lblMessage.setText("");
        lblSuccess.setText("");
        try {
            AppServices.addresses().validate(txtNeighborhood.getText(), txtAddress.getText());
            int userId = AppServices.users().register(txtName.getText(), txtEmail.getText(),
                    txtPassword.getText(), txtConfirmation.getText(), chkTerms.isSelected());
            AppServices.addresses().add(userId, txtNeighborhood.getText(), txtAddress.getText());
            lblSuccess.setText("Cuenta creada. Ya puedes iniciar sesión.");
            txtPassword.clear();
            txtConfirmation.clear();
        } catch (InvalidDataException e) {
            lblMessage.setText(e.getMessage());
        } catch (PersistenceException e) {
            lblMessage.setText("No se pudo guardar la cuenta. Intenta de nuevo.");
        }
    }

    /**
     * Muestra el texto de los términos y del tratamiento de datos.
     */
    @FXML
    private void showTerms() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Términos y tratamiento de datos");
        alert.setHeaderText("Términos y tratamiento de datos personales");
        alert.setContentText(TERMS);
        alert.showAndWait();
    }

    @FXML
    private void backToLogin() {
        Navigator.goTo(Navigator.LOGIN);
    }
}
