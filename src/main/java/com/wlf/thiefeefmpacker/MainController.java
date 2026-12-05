package com.wlf.thiefeefmpacker;

import com.wlf.thiefeefmpacker.utils.IOUtils;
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
        clearAll();

        Path inputPath = Path.of(tfInput.getText());
        if (inputPath.toString().toLowerCase().endsWith(".zip")) {
            try {
                Path newInputPath = Path.of(new File("tmp").getAbsolutePath(), inputPath.getFileName().toString().replace(".zip", ""));
                IOUtils.unzipFile(inputPath, newInputPath);
                inputPath = newInputPath;
            } catch (IOException e) {
                App.showErrorMessage(e);
            }
        }

        buildFileTree(inputPath);
        readMetaData(inputPath);
        listMissionFiles();
        listStringFiles();
    }

    private void clearAll() {
        tvOtherFiles.setRoot(null);
        missionFiles.clear();
        stringFiles.clear();
        fileNodes.clear();
        currentFM.get().clear();
        taFileContent.clear();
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
                    ivCampaignImage.setImage(campaignImage);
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
