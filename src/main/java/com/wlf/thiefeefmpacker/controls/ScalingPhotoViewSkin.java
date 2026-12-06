package com.wlf.thiefeefmpacker.controls;

import com.dlsc.gemsfx.skins.GemsSkinBase;
import javafx.beans.InvalidationListener;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.InnerShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

import java.util.function.Supplier;

public class ScalingPhotoViewSkin extends GemsSkinBase<ScalingPhotoView> {

    /**
     * Creates a skin for the given photo view.
     *
     * @param view the photo view rendered by this skin
     */
    public ScalingPhotoViewSkin(ScalingPhotoView view) {
        super(view);

        ScalingPhotoViewSkin.ImageBox imageBox = new ScalingPhotoViewSkin.ImageBox(view);
        imageBox.getStyleClass().add("image-box");
        VBox.setVgrow(imageBox, Priority.ALWAYS);

        VBox controlsWrapper = new VBox(imageBox);
        controlsWrapper.getStyleClass().add("box");
        controlsWrapper.setAlignment(Pos.TOP_CENTER);

        controlsWrapper.setOnMouseClicked(evt -> {
            if (view.getPhoto() == null) {
                Supplier<Image> imageSupplier = view.getPhotoSupplier();
                if (imageSupplier != null) {
                    view.setPhoto(imageSupplier.get());
                }
            }
        });

        getChildren().setAll(controlsWrapper);
    }

    /**
     * Displays and clips the photo shown by the enclosing {@link ScalingPhotoViewSkin}.
     * <p>
     * The image box owns the image view, border shape, placeholder handling and drag translation.
     */
    public class ImageBox extends StackPane {

        private final ImageView imageView;
        private final Rectangle rectangle;

        private InvalidationListener layoutProgressListener;
        private ChangeListener<Image> photoChangeListenerForLayout;

        /**
         * Creates an image box for the given photo view.
         *
         * @param view the photo view supplying image, clip, zoom, translation, and cropping state
         */
        public ImageBox(ScalingPhotoView view) {
            imageView = new ImageView();
            imageView.setPreserveRatio(true);
            imageView.imageProperty().bind(view.photoProperty());
            imageView.setManaged(false);

            layoutProgressListener = it2 -> {
                if (imageView.getImage() != null && imageView.getImage().getProgress() == 1.0) {
                    requestLayout();
                }
            };
            photoChangeListenerForLayout = (obs, oldPhoto, newPhoto) -> {
                if (oldPhoto != null) {
                    oldPhoto.progressProperty().removeListener(layoutProgressListener);
                }
                if (newPhoto != null) {
                    if (newPhoto.isBackgroundLoading()) {
                        newPhoto.progressProperty().addListener(layoutProgressListener);
                    } else {
                        requestLayout();
                    }
                } else {
                    requestLayout();
                }
            };

            register(view.photoProperty(), photoChangeListenerForLayout);
            // Apply initial photo state
            Image initialPhoto = view.getPhoto();
            if (initialPhoto != null && initialPhoto.isBackgroundLoading()) {
                initialPhoto.progressProperty().addListener(layoutProgressListener);
            }

            rectangle = new Rectangle();
            rectangle.getStyleClass().add("border-rectangle");
            rectangle.setManaged(false);
            rectangle.widthProperty().bind(widthProperty());
            rectangle.heightProperty().bind(heightProperty());
            rectangle.layoutXProperty().bind(widthProperty().divide(2).subtract(rectangle.widthProperty().divide(2)));
            rectangle.layoutYProperty().bind(heightProperty().divide(2).subtract(rectangle.heightProperty().divide(2)));
            rectangle.setEffect(new DropShadow());
            rectangle.setMouseTransparent(true);

            register(view.placeholderProperty(), (obs, oldPlaceholder, newPlaceholder) -> updatePlaceholder(oldPlaceholder, newPlaceholder));

            getChildren().add(rectangle);
            updateRectangleClip();
            updatePlaceholder(null, view.getPlaceholder());
        }

        private void updatePlaceholder(Node oldPlaceholder, Node newPlaceholder) {
            ScalingPhotoView view = getSkinnable();

            if (oldPlaceholder != null) {
                getChildren().remove(oldPlaceholder);
                oldPlaceholder.visibleProperty().unbind();
            }

            if (newPlaceholder != null) {
                getChildren().setAll(imageView, newPlaceholder, rectangle);
                newPlaceholder.visibleProperty().bind(view.photoSupplierProperty().isNotNull().and(view.photoProperty().isNull()));
            } else {
                getChildren().setAll(imageView, rectangle);
            }
        }

        @Override
        protected void layoutChildren() {
            super.layoutChildren();

            double mw = getWidth() / 2;
            double mh = getHeight() / 2;

            Image image = imageView.getImage();

            if (image != null) {
                double iw = image.getWidth();
                double ih = image.getHeight();

                double sx;
                double sy;

                sx = rectangle.getWidth() / iw;
                sy = rectangle.getHeight() / ih;

                double s = Math.max(sx, sy);

                double pw = s * iw;
                double ph = s * ih;

                imageView.setFitWidth(pw);
                imageView.setFitHeight(ph);

                imageView.resizeRelocate(mw - pw / 2, mh - ph / 2, pw, ph);
            }
        }

        private void updateRectangleClip() {
            Rectangle clip = new Rectangle();
            clip.widthProperty().bind(rectangle.widthProperty());
            clip.heightProperty().bind(rectangle.heightProperty());
            clip.layoutXProperty().bind(rectangle.layoutXProperty());
            clip.layoutYProperty().bind(rectangle.layoutYProperty());
            clip.setEffect(new InnerShadow());
            setClip(clip);
        }
    }
}