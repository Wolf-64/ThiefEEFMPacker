package com.wlf.thiefeefmpacker;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import lombok.Getter;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

public class MainController extends BaseController {

    @FXML
    private TextField tfInput;

    @FXML
    private TextField tfTitle, tfAuthor, tfVersion, tfOutput;
    @FXML
    private TextArea taDescription, taFileContent;
    @FXML
    private ListView<FileModel> lvMissions, lvStrings;
    @FXML
    private TreeView<FileModel> tvOtherFiles;
    @FXML
    private ImageView ivCampaignImage;

    private final ObjectProperty<CampaignInfo> currentFM = new SimpleObjectProperty<>(new CampaignInfo());

    private Image campaignImage;

    @Getter
    private final ObservableList<FileModel> missionFiles = FXCollections.observableArrayList();
    @Getter
    private final ObservableList<FileModel> stringFiles = FXCollections.observableArrayList();

    private final List<File> files = new ArrayList<>();
    private final List<File> directories = new ArrayList<>();
    private final Map<Path, TreeItem<FileModel>> fileNodes = new HashMap<>();

    @FXML
    private void initialize() {
        tfTitle.textProperty().bindBidirectional(getCurrentFM().titleProperty());
        tfVersion.textProperty().bindBidirectional(getCurrentFM().versionProperty());
        tfAuthor.textProperty().bindBidirectional(getCurrentFM().authorProperty());
        getCurrentFM().descriptionProperty().addListener((obs, oldV, newV) ->
                taDescription.setText(newV.get("en")));
        lvStrings.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            readFileAndDisplayContents(newValue.getFile().toPath());
        });
    }

    @FXML
    private void onLoadZip() {
        browseForFile(tfInput);
        onInputConfirmed();
    }

    @FXML
    private void onReadDirectory() {
        browseForDirectory(tfInput);
        onInputConfirmed();
    }

    @FXML
    private void onInputConfirmed() {
        tvOtherFiles.setRoot(null);
        missionFiles.clear();
        stringFiles.clear();
        fileNodes.clear();

        Path inputPath = Path.of(tfInput.getText());
        buildFileTree(inputPath);
        readMetaData(inputPath);
        listMissionFiles();
        listStringFiles();
    }

    @FXML
    private void onChooseOutputPath() {
        browseForDirectory(tfOutput);
    }

    @FXML
    private void onPack() {
        Path outputDir = Path.of(tfOutput.getText());
        if (!Files.exists(outputDir)) {
            try {
                Files.createDirectory(outputDir);
                Path metaJson = Path.of(outputDir.toString(), CampaignInfo.FILENAME);
                currentFM.get().writeFile(metaJson);
            } catch (IOException e) {
                App.showErrorMessage(e);
            }

        }
    }

    private void buildFileTree(Path inputPath) {
        if (Files.isDirectory(inputPath)) {
            TreeItem<FileModel> root = new TreeItem<>(new FileModel(inputPath.toFile()));
            fileNodes.put(inputPath, root);
            tvOtherFiles.setRoot(root);

            try (Stream<Path> stream = Files.walk(inputPath)) {
                stream.filter(p -> !p.equals(inputPath)).forEach(p -> {
                    TreeItem<FileModel> item = new TreeItem<>(new FileModel(p.toFile()));
                    fileNodes.put(p, item);
                    fileNodes.get(p.getParent()).getChildren().add(item);
                });
            } catch (IOException e) {
                App.showErrorMessage(e);
            }
        }
    }

    private void readMetaData(Path inputPath) {
        Path campaignInfoPath = Path.of(inputPath.toString(), CampaignInfo.FILENAME);
        if (fileNodes.containsKey(campaignInfoPath)) {
            try {
                CampaignInfo info = CampaignInfo.loadFromFile(campaignInfoPath);
                getCurrentFM().copyFrom(info);
            } catch (IOException e) {
                App.showErrorMessage(e);
            }
        }
        Path campaignImagePath = Path.of(inputPath.toString(), CampaignInfo.IMAGE_FILENAME);
        if (fileNodes.containsKey(campaignImagePath)) {
            try {
                try (InputStream imageStream = new FileInputStream(campaignImagePath.toString())) {
                    campaignImage = new Image(imageStream);
                    ivCampaignImage.setImage(campaignImage);
                }
            } catch (IOException e) {
                App.showErrorMessage(e);
            }
        }
    }
    private void listMissionFiles() {
        var foundMissionFiles = fileNodes.keySet().stream()
                .filter(path -> path.getFileName().toString().toLowerCase().endsWith(".mis"))
                .toList();
        foundMissionFiles.stream()
                .map(path -> new FileModel(path.toFile()))
                .forEach(missionFiles::add);
    }

    private void listStringFiles() {
        var stringsDir = fileNodes.keySet().stream()
                .filter(path -> path.getFileName().toString().equalsIgnoreCase("strings"))
                .findFirst().orElse(null);
        if (stringsDir != null) {
            File[] foundStringFiles = stringsDir.toFile().listFiles(pathname -> pathname.getName().toLowerCase().endsWith(".str"));
            if (foundStringFiles != null) {
                Arrays.stream(foundStringFiles)
                        .map(FileModel::new)
                        .forEach(stringFiles::add);
            }
        }
    }

    private void readFileAndDisplayContents(Path filePath) {
        try {
            taFileContent.setText(Files.readString(filePath));
        } catch (IOException e) {
            App.showErrorMessage(e);
        }
    }

    // --- FX Boilerplate ---

    public CampaignInfo getCurrentFM() {
        return currentFM.get();
    }

    public ObjectProperty<CampaignInfo> currentFMProperty() {
        return currentFM;
    }

    public void setCurrentFM(CampaignInfo currentFM) {
        this.currentFM.set(currentFM);
    }
}
