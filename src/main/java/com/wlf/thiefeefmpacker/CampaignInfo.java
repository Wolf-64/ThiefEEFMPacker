package com.wlf.thiefeefmpacker;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.beans.property.MapProperty;
import javafx.beans.property.SimpleMapProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableMap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class CampaignInfo {
    private final static ObjectMapper MAPPER = new ObjectMapper();
    public final static String FILENAME = "campaigninfo.json";
    public final static String IMAGE_FILENAME = "campaignimage.png";

    private final StringProperty title = new SimpleStringProperty();
    private final StringProperty version = new SimpleStringProperty();
    private final MapProperty<String, String> description = new SimpleMapProperty<>(FXCollections.observableHashMap());
    private final StringProperty author = new SimpleStringProperty();
    @JsonProperty("mod_hd") @JsonAlias("mod_hd")
    private final StringProperty modHD = new SimpleStringProperty();
    private ObservableList<String> requirements = FXCollections.observableArrayList();


    public static CampaignInfo loadFromFile(Path filePath) throws IOException {
        return MAPPER.readValue(Files.readString(filePath), CampaignInfo.class);
    }

    public void writeFile(Path filePath) throws IOException {
        MAPPER.writer().withDefaultPrettyPrinter().writeValue(filePath.toFile(), this);
    }


    public void copyFrom(CampaignInfo info) {
        this.title.set(info.getTitle());
        this.version.set(info.getVersion());
        this.getDescription().clear();
        this.getDescription().putAll(info.getDescription());
        this.author.set(info.getAuthor());
        this.modHD.set(info.getModHD());
        this.getRequirements().clear();
        this.getRequirements().addAll(info.getRequirements());
    }

    public void clear() {
        this.title.set(null);
        this.version.set(null);
        this.author.set(null);
        this.modHD.set(null);
        this.getDescription().clear();
        this.getRequirements().clear();
    }

    // ------- FX Boilerplate --------

    public String getTitle() {
        return title.get();
    }

    public StringProperty titleProperty() {
        return title;
    }

    public void setTitle(String title) {
        this.title.set(title);
    }

    public String getVersion() {
        return version.get();
    }

    public StringProperty versionProperty() {
        return version;
    }

    public void setVersion(String version) {
        this.version.set(version);
    }

    public ObservableMap<String, String> getDescription() { return description.get(); }
    public MapProperty<String, String> descriptionProperty() { return description; }

    public void setDescription(Map<String, String> map) {
        description.set(FXCollections.observableMap(map == null ? Map.of() : map));
    }

    public String getAuthor() {
        return author.get();
    }

    public StringProperty authorProperty() {
        return author;
    }

    public void setAuthor(String author) {
        this.author.set(author);
    }

    public String getModHD() {
        return modHD.get();
    }

    public StringProperty modHDProperty() {
        return modHD;
    }

    public void setModHD(String modHD) {
        this.modHD.set(modHD);
    }

    public List<String> getRequirements() { return requirements; }
    public ObservableList<String> getRequirementsList() { return requirements; }

    public void setRequirements(List<String> list) {
        requirements.setAll(list == null ? List.of() : list);
    }
}
