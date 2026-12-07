package ma.dentalsoft;

import javax.swing.*;
import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.ui.modules.authentication.controller.api.LoginController;
import ma.dentalsoft.ui.view.palette.alert.Alert;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            var context = ApplicationContext.getInstance();
            if (!context.isReady()) {
                Alert.error(null,
                        "DentalSoft ne peut pas démarrer.\n\n"
                                + context.getInitializationError()
                                + "\n\nCorrigez application.properties, puis relancez l’application.");
                return;
            }
            context.getBean(LoginController.class).showLoginView();
        });
    }
}
