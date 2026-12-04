package com.wlf.thiefeefmpacker;

import com.wlf.thiefeefmpacker.utils.DirectoryUtils;
import com.wlf.thiefeefmpacker.utils.FilebrowserUtils;
import com.wlf.thiefeefmpacker.utils.GuiUtils;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.scene.input.DragEvent;

public class BaseController {

    @FXML
    protected void browseForDirectory(TextField textField) {
        DirectoryUtils.browseForDirectory((dir) -> {
            if (dir != null) {
                textField.setText(dir.getAbsolutePath());
            }
        });
    }

    @FXML
    protected void browseForFile(TextField textField) {
        FilebrowserUtils.browseForFile(System.getProperty("user.home"), (file) -> {
            if (file != null) {
                textField.setText(file.getAbsolutePath());
            }
        });
    }

    @FXML
    protected void onTextFieldDrop(DragEvent dragEvent) {
        GuiUtils.onTextFieldDrop(dragEvent);
    }

    @FXML
    protected void onDirectoryDragOver(DragEvent dragEvent) {
        DirectoryUtils.onDirectoryDragOver(dragEvent);
    }
}
