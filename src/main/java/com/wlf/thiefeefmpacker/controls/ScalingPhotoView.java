package com.wlf.thiefeefmpacker.controls;

import com.dlsc.gemsfx.util.AccessibilityUtil;
import com.dlsc.gemsfx.util.ResourceBundleManager;
import javafx.beans.property.*;
import javafx.css.*;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.Skin;
import javafx.scene.image.Image;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.text.TextAlignment;
import javafx.stage.FileChooser;
import lombok.Getter;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign.MaterialDesign;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.*;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ScalingPhotoView extends Control {

    private final Logger LOG = Logger.getLogger(ScalingPhotoView.class.getName());

    private static final PseudoClass EMPTY_PSEUDO_CLASS = PseudoClass.getPseudoClass("empty");

    private static final String[] SUPPORTED_EXTENSIONS = {".bmp", ".png", ".gif", ".jpg", ".jpeg"};

    private FileChooser fileChooser;
    @Getter
    private File photoFile;

    /**
     * Constructs a new photo view.
     */
    public ScalingPhotoView() {
        getStyleClass().add("photo-view");
        AccessibilityUtil.setRole(this, AccessibleRole.IMAGE_VIEW, ResourceBundleManager.getString(ResourceBundleManager.BundleType.PHOTO_VIEW, "accessible.role-description", "photo"));

        setFocusTraversable(true);

        pseudoClassStateChanged(EMPTY_PSEUDO_CLASS, true);

        photo.addListener(it -> {
            requestLayout();
            pseudoClassStateChanged(EMPTY_PSEUDO_CLASS, getPhoto() == null);
        });

        FontIcon fontIcon = new FontIcon(MaterialDesign.MDI_UPLOAD);
        fontIcon.getStyleClass().add("upload-icon");

        Label placeholder = new Label(ResourceBundleManager.getString(ResourceBundleManager.BundleType.PHOTO_VIEW, "placeholder.drop-or-click", "DROP IMAGE FILE\nOR CLICK TO ADD"));
        placeholder.setTextAlignment(TextAlignment.CENTER);
        placeholder.setGraphic(fontIcon);
        placeholder.setContentDisplay(ContentDisplay.TOP);
        placeholder.getStyleClass().add("placeholder");
        setPlaceholder(placeholder);

        setPhotoSupplier(() -> {
            if (fileChooser == null) {
                fileChooser = new FileChooser();
                fileChooser.setTitle(ResourceBundleManager.getString(ResourceBundleManager.BundleType.PHOTO_VIEW, "file-chooser.title.load-image", "Load Image File"));

                FileChooser.ExtensionFilter imageFileFilter = new FileChooser.ExtensionFilter(ResourceBundleManager.getString(ResourceBundleManager.BundleType.PHOTO_VIEW, "file-chooser.filter.image-files", "Image Files"), "*.png", "*.gif", "*.jpg", "*.jpeg");
                fileChooser.getExtensionFilters().add(imageFileFilter);
                fileChooser.setSelectedExtensionFilter(imageFileFilter);
            }

            File file = fileChooser.showOpenDialog(getScene().getWindow());
            if (file != null) {
                try (FileInputStream stream = new FileInputStream(file)) {
                    Image photo = new Image(stream);
                    photoFile = file;
                    return photo;
                } catch (IOException e) {
                    LOG.log(Level.SEVERE, "error when trying to load selected image file", e);
                }
            }

            return null;
        });

        setOnDragOver(evt -> {
            if (evt.getDragboard().hasFiles()) {
                List<File> files = evt.getDragboard().getFiles();
                if (files == null) {
                    return;
                }
                // check if any of the files has a supported extension
                boolean hasSupportedExtension = files.stream()
                        .anyMatch(file -> Arrays.stream(SUPPORTED_EXTENSIONS)
                                .anyMatch(extension -> file.getName().endsWith(extension)));
                if (hasSupportedExtension) {
                    evt.acceptTransferModes(TransferMode.ANY);
                }
            }
        });

        setOnDragDropped(evt -> {
            if (evt.getDragboard().hasFiles()) {
                Dragboard dragboard = evt.getDragboard();
                List<File> files = dragboard.getFiles();

                if (files != null) {
                    // find the first file that has a supported extension
                    files.stream().filter(file -> Arrays.stream(SUPPORTED_EXTENSIONS)
                                    .anyMatch(extension -> file.getName().endsWith(extension)))
                            .findFirst()
                            .ifPresentOrElse(supportedFile -> {
                                try {
                                    setPhoto(new Image(supportedFile.toURI().toURL().toExternalForm(), true));
                                    evt.setDropCompleted(true);
                                } catch (IOException e) {
                                    LOG.log(Level.SEVERE, "error when trying to use dropped image file", e);
                                    evt.setDropCompleted(false);
                                }
                            }, () -> evt.setDropCompleted(false));
                } else {
                    evt.setDropCompleted(false);
                }
            }
        });

        setOnKeyPressed(evt -> {
            switch (evt.getCode()) {
                case BACK_SPACE:
                case DELETE:
                    setPhoto(null);
                    break;
                case SPACE:
                case ENTER:
                    getPhotoSupplier().get();
            }
        });

        setOnMouseClicked(evt -> requestFocus());
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new ScalingPhotoViewSkin(this);
    }

    @Override
    public String getUserAgentStylesheet() {
        return Objects.requireNonNull(ScalingPhotoView.class.getResource("photo-view.css")).toExternalForm();
    }

    // placeholder support

    private final ObjectProperty<Node> placeholder = new SimpleObjectProperty<>(this, "placeholder");

    public final Node getPlaceholder() {
        return placeholder.get();
    }

    /**
     * A placeholder that will be shown when no photo / image has been specified. The default
     * placeholder prompts the user to "click to add or drop a file".
     *
     * @return the placeholder node
     */
    public final ObjectProperty<Node> placeholderProperty() {
        return placeholder;
    }

    public final void setPlaceholder(Node placeholder) {
        this.placeholder.set(placeholder);
    }

    // photo supplier support, e.g. a file chooser

    private final ObjectProperty<Supplier<Image>> photoSupplier = new SimpleObjectProperty<>(this, "photoSupplier");

    public final Supplier<Image> getPhotoSupplier() {
        return photoSupplier.get();
    }

    /**
     * The photo supplier will be invoked when the user clicks on the control (or hits space oder
     * enter keys). The default photo supplier registered on the control will bring up a file chooser
     * so that the user can select the image file.
     *
     * @return the photo supplier
     */
    public final ObjectProperty<Supplier<Image>> photoSupplierProperty() {
        return photoSupplier;
    }

    public final void setPhotoSupplier(Supplier<Image> photoSupplier) {
        this.photoSupplier.set(photoSupplier);
    }

    // photo support

    private final ObjectProperty<Image> photo = new SimpleObjectProperty<>(this, "image");

    public final Image getPhoto() {
        return photo.get();
    }

    /**
     * Stores the original photo.
     *
     * @return the photo
     */
    public final ObjectProperty<Image> photoProperty() {
        return photo;
    }

    public final void setPhoto(Image photo) {
        this.photo.set(photo);
    }

    private static class StyleableProperties {
        private static final List<CssMetaData<? extends Styleable, ?>> STYLEABLES;

        static {
            final List<CssMetaData<? extends Styleable, ?>> styleables = new ArrayList<>(Control.getClassCssMetaData());
            STYLEABLES = Collections.unmodifiableList(styleables);
        }
    }

    @Override
    protected List<CssMetaData<? extends Styleable, ?>> getControlCssMetaData() {
        return getClassCssMetaData();
    }

    /**
     * Returns the CSS metadata for this class.
     *
     * @return the CSS metadata for this class
     */
    public static List<CssMetaData<? extends Styleable, ?>> getClassCssMetaData() {
        return ScalingPhotoView.StyleableProperties.STYLEABLES;
    }
}
