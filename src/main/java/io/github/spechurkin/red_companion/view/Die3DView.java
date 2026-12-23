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
    private static final double VIEW_SIZE = 84;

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
        sceneRoot.getChildren().add(new AmbientLight(Color.color(0.46, 0.52, 0.57)));
        var keyLight = new PointLight(Color.WHITE);
        keyLight.setTranslateX(12);
        keyLight.setTranslateY(-28);
        keyLight.setTranslateZ(-75);
        sceneRoot.getChildren().add(keyLight);

        var subScene = new SubScene(sceneRoot, VIEW_SIZE, VIEW_SIZE, true, SceneAntialiasing.BALANCED);
        subScene.setFill(Color.TRANSPARENT);
        var camera = new PerspectiveCamera(true);
        camera.setNearClip(0.1);
        camera.setFarClip(1_000);
        camera.setTranslateX(VIEW_SIZE / 2);
        camera.setTranslateY(VIEW_SIZE / 2);
        camera.setTranslateZ(-175);
        subScene.setCamera(camera);

        var valueLabel = new Label(Integer.toString(die.value()));
        valueLabel.getStyleClass().add("die-result-badge");
        valueLabel.setOpacity(0);

        getChildren().addAll(subScene, valueLabel);
        if (die.sign() < 0) {
            var signLabel = new Label("−");
            signLabel.getStyleClass().add("die-sign-badge");
            StackPane.setAlignment(signLabel, Pos.TOP_LEFT);
            getChildren().add(signLabel);
        }

        playRollAnimation(dieModel, valueLabel, die.value(), index);
    }

    private static Group createD6() {
        var material = material("#00dff8");
        var solid = new Box(46, 46, 46);
        solid.setMaterial(material);

        var outline = new Box(46.5, 46.5, 46.5);
        outline.setMaterial(new PhongMaterial(Color.web("#d9fbff")));
        outline.setDrawMode(DrawMode.LINE);
        outline.setCullFace(CullFace.NONE);
        return new Group(solid, outline);
    }

    private static Group createD10() {
        TriangleMesh mesh = d10Mesh();
        var solid = new MeshView(mesh);
        solid.setMaterial(material("#f5e82f"));
        solid.setCullFace(CullFace.NONE);

        var outline = new MeshView(mesh);
        outline.setMaterial(new PhongMaterial(Color.web("#fffbd0")));
        outline.setDrawMode(DrawMode.LINE);
        outline.setCullFace(CullFace.NONE);
        outline.setScaleX(1.006);
        outline.setScaleY(1.006);
        outline.setScaleZ(1.006);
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

    private static PhongMaterial material(String color) {
        var material = new PhongMaterial(Color.web(color));
        material.setSpecularColor(Color.WHITE);
        material.setSpecularPower(72);
        return material;
    }

    private static void playRollAnimation(Group die, Label valueLabel, int result, int index) {
        var rotateX = new Rotate(-18, Rotate.X_AXIS);
        var rotateY = new Rotate(22, Rotate.Y_AXIS);
        var rotateZ = new Rotate(0, Rotate.Z_AXIS);
        die.getTransforms().addAll(rotateX, rotateY, rotateZ);

        var timeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(rotateX.angleProperty(), -18),
                        new KeyValue(rotateY.angleProperty(), 22),
                        new KeyValue(rotateZ.angleProperty(), 0),
                        new KeyValue(die.scaleXProperty(), 0.72),
                        new KeyValue(die.scaleYProperty(), 0.72),
                        new KeyValue(die.scaleZProperty(), 0.72),
                        new KeyValue(valueLabel.opacityProperty(), 0)
                ),
                new KeyFrame(Duration.millis(720),
                        new KeyValue(valueLabel.opacityProperty(), 0)
                ),
                new KeyFrame(Duration.millis(920),
                        new KeyValue(rotateX.angleProperty(), 720 + result * 23, Interpolator.EASE_OUT),
                        new KeyValue(rotateY.angleProperty(), 900 + result * 31, Interpolator.EASE_OUT),
                        new KeyValue(rotateZ.angleProperty(), 360 + result * 17, Interpolator.EASE_OUT),
                        new KeyValue(die.scaleXProperty(), 1, Interpolator.EASE_OUT),
                        new KeyValue(die.scaleYProperty(), 1, Interpolator.EASE_OUT),
                        new KeyValue(die.scaleZProperty(), 1, Interpolator.EASE_OUT),
                        new KeyValue(valueLabel.opacityProperty(), 1, Interpolator.EASE_OUT)
                )
        );
        var delay = new PauseTransition(Duration.millis(index * 55L));
        new SequentialTransition(delay, timeline).play();
    }
}
