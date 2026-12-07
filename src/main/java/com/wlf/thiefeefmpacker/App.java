package com.wlf.thiefeefmpacker;

import atlantafx.base.theme.Dracula;
import atlantafx.base.theme.ThemeManager;
import atlantafx.base.theme.ThemeOption;
import com.dlsc.gemsfx.util.ControlsFXAtlantaFX;
import com.dlsc.gemsfx.util.GemsFXAtlantaFX;
import com.wlf.thiefeefmpacker.utils.Utils;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.image.Image;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.controlsfx.dialog.ExceptionDialog;

import java.io.IOException;

public class App extends Application {
    private static Stage MAINSTAGE;
    private static Scene MAINSCENE;
    public static Image APP_ICON = Utils.getImageResource("icon.png");

    private static final ThemeOption.Key<Boolean> THEME_INTEGRATIONS =
            new ThemeOption.Key<>("app.theme.integrations", Boolean.class);

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource("mainView.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 800, 600);
        stage.setTitle("Thief Remastered FM Packer");
        stage.setScene(scene);
        stage.getIcons().add(APP_ICON);

        MAINSCENE = scene;
        MAINSTAGE = stage;

        //ThemeManager.instance().setOption(THEME_INTEGRATIONS, Boolean.TRUE);
        ThemeManager.instance().setTheme(new Dracula());
        ControlsFXAtlantaFX.applyTo(scene);
        GemsFXAtlantaFX.applyTo(scene);

        stage.show();
    }

    public static void showErrorMessage(Throwable exception) {
        ExceptionDialog dialog = new ExceptionDialog(exception);
        dialog.setTitle("Exception occurred");
        dialog.setHeaderText("An uncaught exception occurred " + exception.getCause());
        dialog.initOwner(MAINSTAGE);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.showAndWait();
    }

    public static Alert createAlert(Alert.AlertType alertType) {
        return createAlert(alertType, "");
    }

    public static Alert createAlert(Alert.AlertType alertType, String contentText) {
        return createAlert(alertType, contentText, ButtonType.OK);
    }

    public static Alert createAlert(Alert.AlertType alertType, String contentText, ButtonType... buttons) {
        Alert alert = new Alert(alertType, contentText, buttons);
        alert.initModality(Modality.APPLICATION_MODAL);
        ((Stage) alert.getDialogPane().getScene().getWindow()).getIcons().add(APP_ICON);
        Window ownerWindow = getFocusedWindow();
        if (ownerWindow != null) {
            alert.initOwner(ownerWindow);
            centerDialogInStage(alert, ownerWindow);
            // controlsFX doesn't apply atlanta styles everywhere, so we manually need to override some
            MAINSCENE.getStylesheets().add(App.class.getResource("/com/wlf/common/themes/controlsfx-override.css").toExternalForm());
        }

        return alert;
    }

    public static Window getFocusedWindow() {
        return Window.getWindows().stream()
                .filter(Window::isFocused)
                .findFirst()
                .orElse(MAINSTAGE);
    }

    public static void centerDialogInStage(Dialog<?> dialog, Window ownerWindow) {
        dialog.setOnShown(event -> {
            double centerXPosition = ownerWindow.getX() + ownerWindow.getWidth() / 2d;
            double centerYPosition = ownerWindow.getY() + ownerWindow.getHeight() / 2d;
            Window dialogWindow = dialog.getDialogPane().getScene().getWindow();
            dialogWindow.setX(centerXPosition - dialogWindow.getWidth() / 2d);
            dialogWindow.setY(centerYPosition - dialogWindow.getHeight() / 2d);
        });
    }
}
