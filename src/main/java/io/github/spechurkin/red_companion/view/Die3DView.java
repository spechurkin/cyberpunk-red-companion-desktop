package io.github.spechurkin.red_companion.view;

import io.github.spechurkin.red_companion.model.DieType;
import io.github.spechurkin.red_companion.model.RolledDie;
import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.*;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.*;
import javafx.scene.transform.Rotate;
import javafx.util.Duration;

public final class Die3DView extends StackPane {
    private static final double VIEW_SIZE = 96;

    public Die3DView(RolledDie die, int index) {
        setAlignment(Pos.CENTER);
        setMinSize(VIEW_SIZE, VIEW_SIZE);
        setPrefSize(VIEW_SIZE, VIEW_SIZE);
        setMaxSize(VIEW_SIZE, VIEW_SIZE);
        setMouseTransparent(true);

        Group dieModel = die.type() == DieType.D6 ? createD6() : createD10();
        dieModel.setTranslateX(VIEW_SIZE / 2);
        dieModel.setTranslateY(VIEW_SIZE / 2);
        dieModel.setDepthTest(DepthTest.ENABLE);

        var sceneRoot = new Group(dieModel);
        sceneRoot.getChildren().add(new AmbientLight(Color.color(0.42, 0.40, 0.40)));
        var keyLight = new PointLight(Color.web("#fff6f4"));
        keyLight.setTranslateX(14);
        keyLight.setTranslateY(-28);
        keyLight.setTranslateZ(-80);
        sceneRoot.getChildren().add(keyLight);

        var subScene = new SubScene(sceneRoot, VIEW_SIZE, VIEW_SIZE, true, SceneAntialiasing.BALANCED);
        subScene.setFill(Color.TRANSPARENT);
        var camera = new PerspectiveCamera(true);
        camera.setNearClip(0.1);
        camera.setFarClip(1_000);
        camera.setTranslateX(VIEW_SIZE / 2);
        camera.setTranslateY(VIEW_SIZE / 2);
        camera.setTranslateZ(-192);
        subScene.setCamera(camera);

        var valueLabel = new Label(Integer.toString(die.value()));
        valueLabel.getStyleClass().add("die-result-badge");
        valueLabel.setOpacity(0);

        getChildren().addAll(subScene, valueLabel);
        if (die.sign() < 0) {
            var signLabel = new Label("-");
            signLabel.getStyleClass().add("die-sign-badge");
            StackPane.setAlignment(signLabel, Pos.TOP_LEFT);
            getChildren().add(signLabel);
        }

        Transition rollAnimation = playRollAnimation(dieModel, valueLabel, die.value(), index);
        sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (oldScene != null && newScene == null) {
                rollAnimation.stop();
            }
        });
    }

    private static Group createD6() {
        var mode = ThemeService.activeMode();
        var solid = new Box(44, 44, 44);
        solid.setMaterial(material(mode.d6Fill(), "#ffffff", 42));

        var outline = new Box(44.6, 44.6, 44.6);
        outline.setMaterial(new PhongMaterial(Color.web(mode.d6Edge())));
        outline.setDrawMode(DrawMode.LINE);
        outline.setCullFace(CullFace.NONE);
        return new Group(solid, outline);
    }

    private static Group createD10() {
        var mode = ThemeService.activeMode();
        TriangleMesh mesh = d10Mesh();
        var solid = new MeshView(mesh);
        solid.setMaterial(material(mode.d10Fill(), "#ffffff", 56));
        solid.setCullFace(CullFace.NONE);

        var outline = new MeshView(mesh);
        outline.setMaterial(new PhongMaterial(Color.web(mode.d10Edge())));
        outline.setDrawMode(DrawMode.LINE);
        outline.setCullFace(CullFace.NONE);
        outline.setScaleX(1.012);
        outline.setScaleY(1.012);
        outline.setScaleZ(1.012);
        return new Group(solid, outline);
    }

    private static TriangleMesh d10Mesh() {
        var mesh = new TriangleMesh();
        mesh.getTexCoords().addAll(0, 0);
        mesh.getPoints().addAll(0, -34, 0, 0, 34, 0);

        double radius = 27;
        for (int index = 0; index < 10; index++) {
            double angle = Math.toRadians(-90 + index * 36);
            float x = (float) (Math.cos(angle) * radius);
            float y = index % 2 == 0 ? -5 : 5;
            float z = (float) (Math.sin(angle) * radius);
            mesh.getPoints().addAll(x, y, z);
        }

        int smoothingGroup = 1;
        for (int index = 0; index < 10; index += 2) {
            int previous = 2 + (index + 9) % 10;
            int current = 2 + index;
            int next = 2 + (index + 1) % 10;
            mesh.getFaces().addAll(0, 0, previous, 0, current, 0);
            mesh.getFaces().addAll(0, 0, current, 0, next, 0);
            mesh.getFaceSmoothingGroups().addAll(smoothingGroup, smoothingGroup);
            smoothingGroup <<= 1;
        }
        for (int index = 1; index < 10; index += 2) {
            int previous = 2 + (index + 9) % 10;
            int current = 2 + index;
            int next = 2 + (index + 1) % 10;
            mesh.getFaces().addAll(1, 0, next, 0, current, 0);
            mesh.getFaces().addAll(1, 0, current, 0, previous, 0);
            mesh.getFaceSmoothingGroups().addAll(smoothingGroup, smoothingGroup);
            smoothingGroup <<= 1;
        }
        return mesh;
    }

    private static PhongMaterial material(String baseColor, String specularColor, double specularPower) {
        var material = new PhongMaterial(Color.web(baseColor));
        material.setSpecularColor(Color.web(specularColor));
        material.setSpecularPower(specularPower);
        return material;
    }

    private static Transition playRollAnimation(Group die, Label valueLabel, int result, int index) {
        var rotateX = new Rotate(-18, Rotate.X_AXIS);
        var rotateY = new Rotate(22, Rotate.Y_AXIS);
        var rotateZ = new Rotate(0, Rotate.Z_AXIS);
        die.getTransforms().addAll(rotateX, rotateY, rotateZ);

        var timeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(rotateX.angleProperty(), -18),
                        new KeyValue(rotateY.angleProperty(), 22),
                        new KeyValue(rotateZ.angleProperty(), 0),
                        new KeyValue(die.scaleXProperty(), 0.78),
                        new KeyValue(die.scaleYProperty(), 0.78),
                        new KeyValue(die.scaleZProperty(), 0.78),
                        new KeyValue(valueLabel.opacityProperty(), 0)
                ),
                new KeyFrame(Duration.millis(520),
                        new KeyValue(valueLabel.opacityProperty(), 0)
                ),
                new KeyFrame(Duration.millis(680),
                        new KeyValue(rotateX.angleProperty(), 540 + result * 23, Interpolator.EASE_OUT),
                        new KeyValue(rotateY.angleProperty(), 720 + result * 31, Interpolator.EASE_OUT),
                        new KeyValue(rotateZ.angleProperty(), 360 + result * 17, Interpolator.EASE_OUT),
                        new KeyValue(die.scaleXProperty(), 1, Interpolator.EASE_OUT),
                        new KeyValue(die.scaleYProperty(), 1, Interpolator.EASE_OUT),
                        new KeyValue(die.scaleZProperty(), 1, Interpolator.EASE_OUT),
                        new KeyValue(valueLabel.opacityProperty(), 1, Interpolator.EASE_OUT)
                )
        );
        var delay = new PauseTransition(Duration.millis(index * 45L));
        var transition = new SequentialTransition(delay, timeline);
        transition.play();
        return transition;
    }
}
