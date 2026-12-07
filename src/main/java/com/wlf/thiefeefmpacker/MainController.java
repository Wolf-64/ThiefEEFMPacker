package com.wlf.thiefeefmpacker;

import com.wlf.thiefeefmpacker.controls.ScalingPhotoView;
import com.wlf.thiefeefmpacker.utils.FilebrowserUtils;
import com.wlf.thiefeefmpacker.utils.IOUtils;
import javafx.application.Platform;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.stage.FileChooser;
import lombok.Getter;
import org.apache.commons.io.FileUtils;
import org.controlsfx.control.MaskerPane;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
    private ScalingPhotoView pvCampaignImage;

    @FXML
    private MaskerPane loadingPane;

    private final ObjectProperty<CampaignInfo> currentFM = new SimpleObjectProperty<>(new CampaignInfo());

    private Image campaignImage;

    @Getter
    private final ObservableList<FileModel> missionFiles = FXCollections.observableArrayList();
    @Getter
    private final ObservableList<FileModel> stringFiles = FXCollections.observableArrayList();

    private final List<File> files = new ArrayList<>();
    private final List<File> directories = new ArrayList<>();
    private final Map<Path, TreeItem<FileModel>> fileNodes = new HashMap<>();

    private Path workingDir;

    @FXML
    private void initialize() {
        tfTitle.textProperty().bindBidirectional(getCurrentFM().titleProperty());
        tfVersion.textProperty().bindBidirectional(getCurrentFM().versionProperty());
        tfAuthor.textProperty().bindBidirectional(getCurrentFM().authorProperty());
        getCurrentFM().descriptionProperty().addListener((obs, oldV, newV) ->
                taDescription.setText(newV.get("en")));
        lvStrings.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                readFileAndDisplayContents(newValue.getFile().toPath());
            }
        });
        pvCampaignImage.photoProperty().addListener(((observable, oldValue, newValue) -> {
            if (newValue != null) {
                campaignImage = newValue;
            }
        }));
    }

    private void clearAll() {
        tvOtherFiles.setRoot(null);
        missionFiles.clear();
        stringFiles.clear();
        fileNodes.clear();
        currentFM.get().clear();
        taFileContent.clear();
        campaignImage = null;
        pvCampaignImage.setPhoto(null);

        try {
            FileUtils.deleteDirectory(new File("tmp"));
        } catch (IOException e) {
            App.showErrorMessage(e);
        }
    }

    @FXML
    private void onLoadZip() {
        FilebrowserUtils.browseForFile(System.getProperty("user.home"), (file) -> {
            if (file != null) {
                tfInput.setText(file.getAbsolutePath());
            }
        }, new FileChooser.ExtensionFilter("ZIP archives", "*.zip"));
        onInputConfirmed();
    }

    @FXML
    private void onReadDirectory() {
        browseForDirectory(tfInput);
        onInputConfirmed();
    }

    @FXML
    private void onInputConfirmed() {
        clearAll();
        loadingPane.setVisible(true);

        Task<Void> loadingTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                Path inputPath = Path.of(tfInput.getText());
                if (inputPath.toString().toLowerCase().endsWith(".zip")) {
                    if (IOUtils.verifyFMZip(inputPath)) {
                        workingDir = Path.of(new File("tmp").getAbsolutePath(), inputPath.getFileName().toString().replace(".zip", ""));
                        IOUtils.unzipFile(inputPath, workingDir);
                        inputPath = workingDir;
                        buildFileTree(inputPath);
                        readMetaData(inputPath);
                        listStringFiles();
                        listMissionFiles();
                    } else {
                        throw new IOException("Archive does not contain valid mission files.");
                    }
                } else {
                    workingDir = inputPath;
                }

                return null;
            }
        };
        loadingTask.setOnFailed((wse) -> {
            App.showErrorMessage(wse.getSource().getException());
            tfInput.clear();
            loadingPane.setVisible(false);
        });
        loadingTask.setOnSucceeded((wse) -> {
            loadingPane.setVisible(false);
            if (tfOutput.getText().isEmpty()) {
                tfOutput.setText(workingDir.toString().replace(".zip", "") + ".kpf");
            } else if (!tfOutput.getText().endsWith(".kpf")) {
                tfOutput.setText(Path.of(tfOutput.getText(), currentFM.get().getTitle() +  ".kpf").toString());
            } else {
                tfOutput.setText(Path.of(Path.of(tfOutput.getText()).getParent().toString(), currentFM.get().getTitle() +  ".kpf").toString());
            }
        });
        new Thread(loadingTask).start();
    }

    @FXML
    private void onChooseOutputPath() {
        browseForDirectory(tfOutput);
        if(currentFM.get().getTitle() != null && !tfOutput.getText().endsWith(".kpf")) {
            tfOutput.setText(Path.of(tfOutput.getText(), currentFM.get().getTitle() +  ".kpf").toString());
        }
    }

    @FXML
    private void onPack() {
        if (workingDir == null || missionFiles.isEmpty() || currentFM.get().getTitle() == null || currentFM.get().getTitle().isEmpty()) {
            App.showErrorMessage(new Exception("No valid FM to export."));
            return;
        }
        if (!tfOutput.getText().endsWith(".kpf")) {
            App.showErrorMessage(new Exception("Target file name must end with '.kpf'"));
            return;
        }

        Path outputDir = Path.of(tfOutput.getText());
        Path metaJson = Path.of(workingDir.toString(), CampaignInfo.FILENAME);
        Path metaImage = Path.of(workingDir.toString(), CampaignInfo.IMAGE_FILENAME);
        try {
            currentFM.get().writeFile(metaJson);
            BufferedImage bufferedImage = ImageIO.read(pvCampaignImage.getPhotoFile());
            ImageIO.write(bufferedImage, "png", metaImage.toFile());
            IOUtils.zipFiles(outputDir, Arrays.stream(workingDir.toFile().listFiles()).map(File::toPath).toList());
        } catch (IllegalArgumentException | IOException e) {
            App.showErrorMessage(e);
        }
    }

    private void buildFileTree(Path inputPath) {
        if (Files.isDirectory(inputPath)) {
            TreeItem<FileModel> root = new TreeItem<>(new FileModel(inputPath.toFile()));
            fileNodes.put(inputPath, root);
            Platform.runLater(() -> tvOtherFiles.setRoot(root));

            try (Stream<Path> stream = Files.walk(inputPath)) {
                stream.filter(p -> !p.equals(inputPath)).forEach(p -> {
                    TreeItem<FileModel> item = new TreeItem<>(new FileModel(p.toFile()));
                    fileNodes.put(p, item);
                    Platform.runLater(() -> fileNodes.get(p.getParent()).getChildren().add(item));
                });
            } catch (IOException e) {
                App.showErrorMessage(e);
            }
        }
    }

    private void readMetaData(Path inputPath) {
        // if a campaigninfo exists, we use it
        Path campaignInfoPath = Path.of(inputPath.toString(), CampaignInfo.FILENAME);
        if (fileNodes.containsKey(campaignInfoPath)) {
            try {
                CampaignInfo info = CampaignInfo.loadFromFile(campaignInfoPath);
                getCurrentFM().copyFrom(info);
            } catch (IOException e) {
                App.showErrorMessage(e);
            }
        }

        // classic FMs usually come with a readme txt with some information about it
        var foundTextFiles = fileNodes.keySet().stream()
                .filter(path -> path.getFileName().toString().toLowerCase().endsWith(".txt"))
                .toList();
        Map<String, String> keyValues = new HashMap<>();
        for (Path file : foundTextFiles) {
            try {
                keyValues.putAll(parseReadme(file));
            } catch (IOException e) {
                App.showErrorMessage(e);
            }
        }

        if (keyValues.containsKey("author")) {
            currentFM.get().setAuthor(keyValues.get("author"));
        }
        if (keyValues.containsKey("title")) {
            currentFM.get().setTitle(keyValues.get("title"));
        } else if (keyValues.containsKey("mission title")) {
            currentFM.get().setTitle(keyValues.get("mission title"));
        }
        if (keyValues.containsKey("description")) {
            currentFM.get().getDescription().put("en", keyValues.get("description"));
        } else if (keyValues.containsKey("briefing")) {
            currentFM.get().getDescription().put("en", keyValues.get("briefing"));
        }

        Path campaignImagePath = Path.of(inputPath.toString(), CampaignInfo.IMAGE_FILENAME);
        if (fileNodes.containsKey(campaignImagePath)) {
            try {
                try (InputStream imageStream = new FileInputStream(campaignImagePath.toString())) {
                    campaignImage = new Image(imageStream);
                    Platform.runLater(() -> pvCampaignImage.setPhoto(campaignImage));
                }
            } catch (IOException e) {
                App.showErrorMessage(e);
            }
        }
    }

    private static final Pattern KEY_LINE = Pattern.compile(
            "^[\\t ]{0,24}([A-Za-z][A-Za-z0-9 .'&/\\-]{0,30}?)\\s*:\\s*(.*)$");

    private Map<String, String> parseReadme(Path path) throws IOException {
        Map<String, String> result = new LinkedHashMap<>();
        String currentKey = null;
        StringBuilder value = new StringBuilder();

        List<String> text = null;
        try {
            text = Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (MalformedInputException e) {
            text = Files.readAllLines(path, Charset.forName("windows-1252"));
        }

        for (String line : text) {
            Matcher m = KEY_LINE.matcher(line);
            if (m.matches()) {
                // save previous entry, start a new one
                if (currentKey != null) {
                    result.put(currentKey.toLowerCase(), value.toString().trim());
                }
                currentKey = m.group(1).toLowerCase(); // "mission title" normalized? trim inner space if needed
                value = new StringBuilder(m.group(2));
            } else if (currentKey != null) {
                // continuation line -> belongs to the current value
                value.append(' ').append(line.trim());
            }
        }
        if (currentKey != null) {
            result.put(currentKey, value.toString().trim());
        }
        return result;
    }

    private void listMissionFiles() {
        var foundMissionFiles = fileNodes.keySet().stream()
                .filter(path -> path.getFileName().toString().toLowerCase().endsWith(".mis"))
                .toList();
        foundMissionFiles.stream()
                .map(path -> new FileModel(path.toFile()))
                .forEach(mis -> Platform.runLater(() -> missionFiles.add(mis)));
    }

    private void listStringFiles() {
        var stringsDir = fileNodes.keySet().stream()
                .filter(path -> path.getFileName().toString().equalsIgnoreCase("strings"))
                .findFirst().orElse(null);
        if (stringsDir == null) {
            // we got no string files, add the minimum
            try {
                Files.createDirectory(Path.of(workingDir.toString(), "strings"));
            } catch (IOException e) {
                App.showErrorMessage(e);
            }
            Path missflag = Path.of(workingDir.toString(), "strings", "missflag.str");
            Path titles = Path.of(workingDir.toString(), "strings", "titles.str");

            List<String> missflagLines = new ArrayList<>();
            List<String> titlesLines = new ArrayList<>();
            String missPrefix = "miss_";
            String titlePrefix = "title_";
            for (int i = 1; i < 20; i++) {
                missflagLines.add(missPrefix + i + ": \"skip\"");
                titlesLines.add(titlePrefix + i + ": \"none\"");
            }

            File[] missions = workingDir.toFile().listFiles(pathname -> pathname.getName().toLowerCase().endsWith(".mis"));
            if (missions != null) {
                int index = 20;
                for (int i = 0; i < missions.length; i++) {
                    try {
                        var missionFile = missions[i];
                        Files.move(missionFile.toPath(), Path.of(missionFile.getParent(), "miss" + index + ".mis"));
                        if (missions.length == 1) {
                            titlesLines.add(titlePrefix + index + ": \"" + currentFM.get().getTitle() + "\"");
                        } else {
                            titlesLines.add(titlePrefix + index + ": \"" + currentFM.get().getTitle() + " (" + i + ")\"");
                        }
                        if (i == missions.length - 1) {
                            missflagLines.add(missPrefix + index + ": \"no_briefing, no_loadout, end\"");
                        } else {
                            missflagLines.add(missPrefix + index + ": \"no_briefing, no_loadout\"");
                        }
                    } catch (IOException e) {
                        App.showErrorMessage(e);
                    }
                    index++;
                }
            }

            try {
                Files.writeString(missflag, String.join(System.lineSeparator(), missflagLines));
                Files.writeString(titles, String.join(System.lineSeparator(), titlesLines));

                // clear already listed files and do it over
                Platform.runLater(() -> {
                    fileNodes.clear();
                    missionFiles.clear();
                    stringFiles.clear();
                });
                buildFileTree(workingDir);

                Platform.runLater(() -> {
                    stringFiles.add(new FileModel(missflag.toFile()));
                    stringFiles.add(new FileModel(titles.toFile()));
                });
            } catch (IOException e) {
                App.showErrorMessage(e);
            }
        } else {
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
