package io.github.spechurkin.red_companion.controller;

import io.github.spechurkin.red_companion.model.*;
import io.github.spechurkin.red_companion.model.CharacterData;
import io.github.spechurkin.red_companion.service.*;
import io.github.spechurkin.red_companion.view.Die3DView;
import io.github.spechurkin.red_companion.view.RichTextDocument;
import io.github.spechurkin.red_companion.view.ThemeService;
import io.github.spechurkin.red_companion.view.ThemeService.ThemeMode;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.InputMethodEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.web.HTMLEditor;
import javafx.scene.web.WebView;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import javafx.util.converter.IntegerStringConverter;
import org.w3c.dom.Document;
import org.w3c.dom.events.EventTarget;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Collator;
import java.util.*;
import java.util.function.Function;

public final class MainController implements Initializable {
    private static final long MAX_AVATAR_FILE_SIZE = 10L * 1024 * 1024;
    private static final String ALL_CYBERWARE = "Все киберимпланты";
    private static final List<String> ROLES = List.of(
            "Рокербой", "Соло", "Нетраннер", "Техник", "Медтех",
            "Медиа", "Законник", "Менеджер", "Кочевник", "Фиксер"
    );
    private ResourceBundle resources;
    private final CharacterStore store = new CharacterStore();
    private final ObservableList<CharacterData> characters = FXCollections.observableArrayList();
    private final ObservableList<SkillRow> skills = FXCollections.observableArrayList();
    private final ObservableList<WeaponEntry> weapons = FXCollections.observableArrayList();
    private final ObservableList<OwnedItem> inventory = FXCollections.observableArrayList();
    private final ObservableList<CyberwareEntry> cyberware = FXCollections.observableArrayList();
    private final ObservableList<CatalogItem> catalog = FXCollections.observableArrayList();
    private final List<RoleControl> roleControls = new ArrayList<>();
    private final PauseTransition autoSave = new PauseTransition(Duration.millis(650));
    private final PauseTransition diceOverlayHide = new PauseTransition(Duration.seconds(4.6));
    private final DiceRoller diceRoller = new DiceRoller();
    private final PdfExportService pdfExportService = new PdfExportService();
    @FXML
    private BorderPane root;
    @FXML
    private ListView<CharacterData> characterList;
    @FXML
    private Label characterCountLabel;
    @FXML
    private ImageView avatarImageView;
    @FXML
    private Label avatarPlaceholderLabel;
    @FXML
    private TextField characterNameField;
    @FXML
    private TextField handleField;
    @FXML
    private FlowPane rolesPane;
    @FXML
    private Button addRoleButton;
    @FXML
    private Label saveIndicatorLabel;
    @FXML
    private Label saveStateTextLabel;
    @FXML
    private ImageView wordmarkImageView;
    @FXML
    private ImageView ecgImageView;
    @FXML
    private ComboBox<ThemeMode> themeComboBox;
    @FXML
    private Label statusLabel;
    @FXML
    private StackPane diceOverlay;
    @FXML
    private FlowPane dicePane;
    @FXML
    private Label diceRollTitleLabel;
    @FXML
    private Label diceRollBreakdownLabel;
    @FXML
    private Label diceRollTotalLabel;
    @FXML
    private TabPane mainTabs;
    @FXML
    private Label currentHpHeroLabel;
    @FXML
    private Label hpMaxHeroLabel;
    @FXML
    private ProgressBar hpHeroProgress;
    @FXML
    private Label humanityHeroLabel;
    @FXML
    private Label humanityMaxHeroLabel;
    @FXML
    private ProgressBar humanityHeroProgress;
    @FXML
    private Label cashHeroLabel;
    @FXML
    private Label improvementHeroLabel;
    @FXML
    private Spinner<Integer> cashSpinner;
    @FXML
    private Spinner<Integer> improvementSpinner;
    @FXML
    private HTMLEditor biographyEditor;
    @FXML
    private Spinner<Integer> intSpinner;
    @FXML
    private Spinner<Integer> refSpinner;
    @FXML
    private Spinner<Integer> dexSpinner;
    @FXML
    private Spinner<Integer> techSpinner;
    @FXML
    private Spinner<Integer> coolSpinner;
    @FXML
    private Spinner<Integer> willSpinner;
    @FXML
    private Spinner<Integer> luckSpinner;
    @FXML
    private Spinner<Integer> moveSpinner;
    @FXML
    private Spinner<Integer> bodySpinner;
    @FXML
    private Spinner<Integer> empSpinner;
    @FXML
    private TextField skillSearchField;
    @FXML
    private CheckBox onlyBasicSkillsCheck;
    @FXML
    private ComboBox<SkillDefinition> skillSpecializationTypeCombo;
    @FXML
    private TextField skillSpecializationNameField;
    @FXML
    private Button addSkillSpecializationButton;
    @FXML
    private Label skillSpecializationErrorLabel;
    @FXML
    private TableView<SkillRow> skillTable;
    @FXML
    private TableColumn<SkillRow, SkillDefinition> skillNameColumn;
    @FXML
    private TableColumn<SkillRow, String> skillGroupColumn;
    @FXML
    private TableColumn<SkillRow, String> skillStatColumn;
    @FXML
    private TableColumn<SkillRow, Integer> skillLevelColumn;
    @FXML
    private TableColumn<SkillRow, Integer> skillBaseColumn;
    @FXML
    private TableColumn<SkillRow, Void> skillRollColumn;
    @FXML
    private TableColumn<SkillRow, Void> skillRemoveColumn;
    @FXML
    private Label hpSummaryLabel;
    @FXML
    private ProgressBar hpProgress;
    @FXML
    private Spinner<Integer> currentHpSpinner;
    @FXML
    private Label woundedLabel;
    @FXML
    private Label deathSaveLabel;
    @FXML
    private Spinner<Integer> armorHeadSpinner;
    @FXML
    private Spinner<Integer> armorBodySpinner;
    @FXML
    private Label armorStatusLabel;
    @FXML
    private TableView<WeaponEntry> weaponTable;
    @FXML
    private TableColumn<WeaponEntry, String> weaponNameColumn;
    @FXML
    private TableColumn<WeaponEntry, String> weaponSkillColumn;
    @FXML
    private TableColumn<WeaponEntry, String> weaponDamageColumn;
    @FXML
    private TableColumn<WeaponEntry, String> weaponMagazineColumn;
    @FXML
    private TableColumn<WeaponEntry, Integer> weaponRofColumn;
    @FXML
    private TableColumn<WeaponEntry, String> weaponSourceColumn;
    @FXML
    private TableView<OwnedItem> inventoryTable;
    @FXML
    private TableColumn<OwnedItem, Boolean> inventoryEquippedColumn;
    @FXML
    private TableColumn<OwnedItem, String> inventoryNameColumn;
    @FXML
    private TableColumn<OwnedItem, String> inventoryCategoryColumn;
    @FXML
    private TableColumn<OwnedItem, Integer> inventoryQuantityColumn;
    @FXML
    private TableColumn<OwnedItem, String> inventoryPriceColumn;
    @FXML
    private TableColumn<OwnedItem, String> inventorySourceColumn;
    @FXML
    private Label humanitySummaryLabel;
    @FXML
    private ProgressBar humanityProgress;
    @FXML
    private Spinner<Integer> currentHumanitySpinner;
    @FXML
    private TableView<CyberwareEntry> cyberwareTable;
    @FXML
    private TableColumn<CyberwareEntry, Boolean> cyberwareInstalledColumn;
    @FXML
    private TableColumn<CyberwareEntry, String> cyberwareNameColumn;
    @FXML
    private TableColumn<CyberwareEntry, String> cyberwareCategoryColumn;
    @FXML
    private TableColumn<CyberwareEntry, Integer> cyberwareHumanityColumn;
    @FXML
    private TableColumn<CyberwareEntry, String> cyberwarePriceColumn;
    @FXML
    private TableColumn<CyberwareEntry, String> cyberwareSourceColumn;
    @FXML
    private TextField catalogSearchField;
    @FXML
    private ComboBox<String> catalogSourceCombo;
    @FXML
    private ComboBox<String> catalogCategoryCombo;
    @FXML
    private Label catalogCountLabel;
    @FXML
    private Button addCatalogButton;
    @FXML
    private TableView<CatalogItem> catalogTable;
    @FXML
    private TableColumn<CatalogItem, String> catalogNameColumn;
    @FXML
    private TableColumn<CatalogItem, String> catalogCategoryColumn;
    @FXML
    private TableColumn<CatalogItem, Integer> catalogPriceColumn;
    @FXML
    private TableColumn<CatalogItem, String> catalogStatsColumn;
    @FXML
    private TableColumn<CatalogItem, CatalogItem> catalogSourceColumn;
    @FXML
    private Label catalogDetailsNameLabel;
    @FXML
    private Label catalogDetailsCategoryLabel;
    @FXML
    private Label catalogDetailsStatsLabel;
    @FXML
    private Label catalogDetailsLabel;
    @FXML
    private Label catalogDetailsSourceLabel;
    @FXML
    private HTMLEditor notesEditor;
    private FilteredList<SkillRow> filteredSkills;
    private FilteredList<CatalogItem> filteredCatalog;
    private CharacterData currentCharacter;
    private boolean loading;

    private static void listenToRichTextDocument(Document document, Runnable changed) {
        if (document instanceof EventTarget target) {
            target.addEventListener("input", event -> changed.run(), false);
            target.addEventListener("change", event -> changed.run(), false);
        }
    }

    private static Image decodeAvatar(byte[] avatar) {
        var image = new Image(new ByteArrayInputStream(avatar), 512, 512, true, true);
        if (image.isError() || image.getWidth() <= 0 || image.getHeight() <= 0) {
            throw new IllegalArgumentException("Файл не удалось распознать как изображение.");
        }
        return image;
    }

    private static <T> void textColumn(TableColumn<T, String> column, java.util.function.Function<T, String> mapper) {
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(mapper.apply(data.getValue())));
    }

    static Comparator<CatalogItem> catalogSourceComparator(Collator collator) {
        return Comparator.comparing(CatalogItem::source, collator).thenComparingInt(CatalogItem::page);
    }

    static Comparator<CatalogItem> catalogSortComparator(
            Comparator<CatalogItem> tableComparator,
            boolean priceSort,
            boolean statsSort
    ) {
        if (tableComparator == null) {
            return null;
        }
        // Keep entries without price or stats at the bottom in both ASC and DESC orders.
        if (priceSort) {
            return Comparator.<CatalogItem, Boolean>comparing(item -> item.price() <= 0)
                    .thenComparing(tableComparator);
        }
        if (statsSort) {
            return Comparator.<CatalogItem, Boolean>comparing(item -> "-".equals(catalogStats(item)))
                    .thenComparing(tableComparator);
        }
        return tableComparator;
    }

    private static String catalogStats(CatalogItem item) {
        var values = new java.util.ArrayList<String>();
        if (!item.damage().isBlank()) values.add("урон " + item.damage());
        if (!item.magazine().isBlank()) values.add("магазин " + item.magazine());
        if (item.rateOfFire() > 0) values.add("СКА " + item.rateOfFire());
        if (item.stoppingPower() > 0) values.add("ОС " + item.stoppingPower());
        if (item.humanityLoss() > 0) values.add("ПЧ " + item.humanityLoss());
        return values.isEmpty() ? "-" : String.join(" · ", values);
    }

    private static String money(int value) {
        return String.format("%,d eb", value).replace(',', ' ');
    }

    private static double ratio(int value, int maximum) {
        return maximum <= 0 ? 0 : Math.max(0, Math.min(1, value / (double) maximum));
    }

    private static String normalized(String value) {
        return value == null ? "" : value.toLowerCase(Locale.forLanguageTag("ru")).strip();
    }

    private static ObservableList<String> withAll(String allLabel, List<String> values) {
        var result = FXCollections.observableArrayList(allLabel);
        result.addAll(values);
        return result;
    }

    private static String pdfFileName(String characterName) {
        String safeName = characterName == null ? "" : characterName
                .replaceAll("[\\\\/:*?\"<>|]", "_")
                .strip()
                .replaceAll("[. ]+$", "");
        return (safeName.isBlank() ? "Персонаж" : safeName) + ".pdf";
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        this.resources = resources;
        setupControls();
        setupTables();
        setupFilters();
        setupListeners();
        loadCatalog();
        loadCharacters();
        if (themeComboBox != null) {
            themeComboBox.setItems(FXCollections.observableArrayList(ThemeMode.values()));
            themeComboBox.getSelectionModel().select(ThemeService.activeMode());
            themeComboBox.setOnAction(event -> applyThemeSelection(themeComboBox.getValue()));
        }
        applyBrandingAssets(ThemeService.activeMode());
        autoSave.setOnFinished(event -> persistNow());
        diceOverlayHide.setOnFinished(event -> {
            if (diceOverlay != null) {
                diceOverlay.setVisible(false);
            }
        });
        Platform.runLater(() -> {
            installKeyboardShortcuts();
            setupRichTextWebViews();
        });
    }

    private void setupControls() {
        integerSpinner(cashSpinner, 0, 10_000_000, 2_550);
        integerSpinner(improvementSpinner, 0, 1_000_000, 0);
        integerSpinner(currentHpSpinner, 0, 100, 40);
        integerSpinner(currentHumanitySpinner, 0, 100, 60);
        integerSpinner(armorHeadSpinner, 0, 30, 0);
        integerSpinner(armorBodySpinner, 0, 30, 0);
        statSpinners().values().forEach(spinner -> integerSpinner(spinner, 1, 20, 6));

        var specializable = SkillRepository.specializable();
        skillSpecializationTypeCombo.setItems(FXCollections.observableArrayList(specializable));
        skillSpecializationTypeCombo.setCellFactory(list -> specializationComboCell());
        skillSpecializationTypeCombo.setButtonCell(specializationComboCell());
        if (!specializable.isEmpty()) {
            skillSpecializationTypeCombo.getSelectionModel().selectFirst();
        }

        characterList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(CharacterData character, boolean empty) {
                super.updateItem(character, empty);
                if (empty || character == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                setText(character.toString());
            }
        });
    }

    private void setupTables() {
        skillTable.getStyleClass().add("skill-table");
        skillTable.setFixedCellSize(46);
        skillNameColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().definition()));
        skillNameColumn.setCellFactory(column -> new TableCell<>() {
            private final Label nameLabel = new Label();
            private final Label multiplierBadge = new Label("×2");
            private final HBox content = new HBox(nameLabel, multiplierBadge);

            {
                nameLabel.getStyleClass().add("skill-name-label");
                nameLabel.setTextOverrun(OverrunStyle.ELLIPSIS);
                multiplierBadge.getStyleClass().add("skill-multiplier-badge");
                content.getStyleClass().add("skill-name-cell-content");
            }

            @Override
            protected void updateItem(SkillDefinition definition, boolean empty) {
                super.updateItem(definition, empty);
                getStyleClass().remove("skill-name-cell-specialized");
                if (empty || definition == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                nameLabel.setText(definition.name());
                boolean doubleCost = definition.multiplier() == 2;
                multiplierBadge.setVisible(doubleCost);
                multiplierBadge.setManaged(doubleCost);
                if (SkillRepository.isSpecialization(definition)) {
                    getStyleClass().add("skill-name-cell-specialized");
                }
                setText(null);
                setGraphic(content);
            }
        });
        skillGroupColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().definition().group()));
        skillStatColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().definition().stat()));
        skillLevelColumn.setCellValueFactory(data -> SkillRepository.isSpecializableParent(data.getValue().definition())
                ? new ReadOnlyObjectWrapper<>(null)
                : data.getValue().levelProperty().asObject());
        skillBaseColumn.setCellValueFactory(data -> SkillRepository.isSpecializableParent(data.getValue().definition())
                ? new ReadOnlyObjectWrapper<>(null)
                : data.getValue().baseProperty().asObject());
        skillLevelColumn.setCellFactory(column -> new TextFieldTableCell<>(new SafeIntegerStringConverter()) {
            private boolean isParentRow() {
                int index = getIndex();
                return index >= 0
                        && index < getTableView().getItems().size()
                        && SkillRepository.isSpecializableParent(getTableView().getItems().get(index).definition());
            }

            @Override
            public void startEdit() {
                if (!isParentRow()) {
                    super.startEdit();
                }
            }

            @Override
            public void updateItem(Integer value, boolean empty) {
                if (empty) {
                    super.updateItem(null, true);
                    setEditable(true);
                    return;
                }
                if (isParentRow()) {
                    super.updateItem(null, false);
                    setText(null);
                    setGraphic(null);
                    setEditable(false);
                    return;
                }
                setEditable(true);
                super.updateItem(value, false);
            }
        });
        skillBaseColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Integer value, boolean empty) {
                super.updateItem(value, empty);
                int index = getIndex();
                if (empty || index < 0 || index >= getTableView().getItems().size()
                        || SkillRepository.isSpecializableParent(getTableView().getItems().get(index).definition())) {
                    setText(null);
                    return;
                }
                setText(value == null ? "" : Integer.toString(value));
            }
        });
        skillLevelColumn.setOnEditCommit(event -> {
            if (SkillRepository.isSpecializableParent(event.getRowValue().definition())) {
                return;
            }
            Integer newValue = event.getNewValue();
            if (newValue == null) {
                statusLabel.setText(message("skills.level.invalid"));
                skillTable.refresh();
                return;
            }
            event.getRowValue().setLevel(newValue);
            skillTable.refresh();
            requestSave("Уровень навыка изменён");
        });
        skillRollColumn.setCellFactory(column -> new TableCell<>() {
            private final Button button = new Button("1D10 + БАЗА");

            {
                button.getStyleClass().add("table-action");
                button.setOnAction(event -> {
                    int index = getIndex();
                    if (index >= 0 && index < getTableView().getItems().size()) {
                        rollSkill(getTableView().getItems().get(index));
                    }
                });
            }

            @Override
            protected void updateItem(Void value, boolean empty) {
                super.updateItem(value, empty);
                int index = getIndex();
                if (empty || index < 0 || index >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                boolean parentRow = SkillRepository.isSpecializableParent(
                        getTableView().getItems().get(index).definition()
                );
                setGraphic(parentRow ? null : button);
            }
        });
        skillRemoveColumn.setCellFactory(column -> new TableCell<>() {
            private final Button button = new Button("×");

            {
                String label = message("skills.specialization.remove");
                button.getStyleClass().addAll("danger-button", "skill-remove-button");
                button.setAccessibleText(label);
                button.setTooltip(new Tooltip(label));
                button.setOnAction(event -> {
                    int index = getIndex();
                    if (index >= 0 && index < getTableView().getItems().size()) {
                        removeSkillSpecialization(getTableView().getItems().get(index));
                    }
                });
                getStyleClass().add("skill-remove-cell");
            }

            @Override
            protected void updateItem(Void value, boolean empty) {
                super.updateItem(value, empty);
                int index = getIndex();
                boolean removable = !empty
                        && index >= 0
                        && index < getTableView().getItems().size()
                        && SkillRepository.isRemovableSpecialization(getTableView().getItems().get(index).definition());
                setGraphic(removable ? button : null);
            }
        });
        skillTable.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(SkillRow row, boolean empty) {
                super.updateItem(row, empty);
                getStyleClass().removeAll("skill-specialization-row", "skill-basic-row");
                if (!empty && row != null) {
                    if (SkillRepository.isSpecialization(row.definition())) {
                        getStyleClass().add("skill-specialization-row");
                    }
                    if (row.definition().basic() && !SkillRepository.isSpecializableParent(row.definition())) {
                        getStyleClass().add("skill-basic-row");
                    }
                }
            }
        });
        skillTable.setEditable(true);

        textColumn(weaponNameColumn, WeaponEntry::getName);
        textColumn(weaponSkillColumn, WeaponEntry::getSkill);
        weaponDamageColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getDamage()));
        weaponDamageColumn.setCellFactory(column -> new TableCell<>() {
            private final Button button = new Button();

            {
                button.getStyleClass().add("table-action");
                button.setMaxWidth(Double.MAX_VALUE);
                button.setOnAction(event -> {
                    int index = getIndex();
                    if (index >= 0 && index < getTableView().getItems().size()) {
                        rollWeaponDamage(getTableView().getItems().get(index));
                    }
                });
            }

            @Override
            protected void updateItem(String damage, boolean empty) {
                super.updateItem(damage, empty);
                if (empty || damage == null || damage.isBlank()) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                if (DiceRoller.d6Counts(damage).isEmpty()) {
                    setText(damage);
                    setGraphic(null);
                    return;
                }
                setText(null);
                button.setText(damage);
                button.setDisable(false);
                setGraphic(button);
            }
        });
        textColumn(weaponMagazineColumn, WeaponEntry::getMagazine);
        weaponRofColumn.setCellValueFactory(data -> new ReadOnlyIntegerWrapper(data.getValue().getRateOfFire()).asObject());
        textColumn(weaponSourceColumn, WeaponEntry::getSource);
        weaponTable.setItems(weapons);

        inventoryEquippedColumn.setCellFactory(column -> booleanCell(
                OwnedItem::isEquipped,
                OwnedItem::setEquipped
        ));
        textColumn(inventoryNameColumn, OwnedItem::getName);
        textColumn(inventoryCategoryColumn, OwnedItem::getCategory);
        inventoryQuantityColumn.setCellValueFactory(data -> new ReadOnlyIntegerWrapper(data.getValue().getQuantity()).asObject());
        inventoryQuantityColumn.setCellFactory(TextFieldTableCell.forTableColumn(new SafeIntegerStringConverter()));
        inventoryQuantityColumn.setOnEditCommit(event -> {
            Integer newValue = event.getNewValue();
            if (newValue == null || newValue <= 0) {
                statusLabel.setText(message("inventory.quantity.invalid"));
                inventoryTable.refresh();
                return;
            }
            event.getRowValue().setQuantity(newValue);
            inventoryTable.refresh();
            requestSave("Количество изменено");
        });
        inventoryPriceColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(money(data.getValue().getPrice())));
        textColumn(inventorySourceColumn, OwnedItem::getSource);
        inventoryTable.setEditable(true);
        inventoryTable.setItems(inventory);

        cyberwareInstalledColumn.setCellFactory(column -> booleanCell(
                CyberwareEntry::isInstalled,
                (item, selected) -> {
                    item.setInstalled(selected);
                    refreshDerivedValues();
                }
        ));
        textColumn(cyberwareNameColumn, CyberwareEntry::getName);
        textColumn(cyberwareCategoryColumn, CyberwareEntry::getCategory);
        cyberwareHumanityColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(data.getValue().getHumanityLoss()).asObject()
        );
        cyberwareHumanityColumn.setCellFactory(column -> new TableCell<>() {
            private final Button button = new Button();

            {
                button.getStyleClass().add("table-action");
                button.setMaxWidth(Double.MAX_VALUE);
                button.setOnAction(event -> {
                    int index = getIndex();
                    if (index >= 0 && index < getTableView().getItems().size()) {
                        rollCyberwareHumanityLoss(getTableView().getItems().get(index));
                    }
                });
            }

            @Override
            protected void updateItem(Integer averageLoss, boolean empty) {
                super.updateItem(averageLoss, empty);
                if (empty || averageLoss == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                String notation = DiceRoller.humanityLossNotation(averageLoss);
                if (notation.isBlank()) {
                    setText(Integer.toString(averageLoss));
                    setGraphic(null);
                    return;
                }
                button.setText(notation.toUpperCase(Locale.ROOT) + " · " + averageLoss);
                setText(null);
                setGraphic(button);
            }
        });
        cyberwarePriceColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(money(data.getValue().getPrice())));
        textColumn(cyberwareSourceColumn, CyberwareEntry::getSource);

        textColumn(catalogNameColumn, CatalogItem::name);
        textColumn(catalogCategoryColumn, CatalogItem::category);
        catalogPriceColumn.setCellValueFactory(data -> new ReadOnlyIntegerWrapper(data.getValue().price()).asObject());
        catalogPriceColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Integer price, boolean empty) {
                super.updateItem(price, empty);
                setText(empty || price == null ? null : (price > 0 ? money(price) : "-"));
            }
        });
        catalogStatsColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(catalogStats(data.getValue())));
        skillLevelColumn.getStyleClass().add("num-cell");
        skillBaseColumn.getStyleClass().add("num-cell");
        weaponRofColumn.getStyleClass().add("num-cell");
        inventoryQuantityColumn.getStyleClass().add("num-cell");
        inventoryPriceColumn.getStyleClass().add("num-cell");
        cyberwarePriceColumn.getStyleClass().add("num-cell");
        catalogPriceColumn.getStyleClass().add("num-cell");
        catalogSourceColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        catalogSourceColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(CatalogItem item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.sourceReference());
            }
        });
    }

    private void setupFilters() {
        filteredSkills = new FilteredList<>(skills, row -> true);
        var russianCollator = Collator.getInstance(Locale.forLanguageTag("ru"));
        skillGroupColumn.setComparator((left, right) -> russianCollator.compare(left, right));
        var ascendingSkills = SkillRepository.nameComparator(russianCollator, false);
        var descendingSkills = SkillRepository.nameComparator(russianCollator, true);
        skillNameColumn.setComparator((left, right) ->
                (skillNameColumn.getSortType() == TableColumn.SortType.DESCENDING ? descendingSkills : ascendingSkills)
                        .compare(left, right));
        skillLevelColumn.setComparator(nullableIntegerComparator(skillLevelColumn));
        skillBaseColumn.setComparator(nullableIntegerComparator(skillBaseColumn));
        cyberwareCategoryColumn.setComparator((left, right) -> russianCollator.compare(left, right));
        cyberwareNameColumn.setComparator((left, right) -> russianCollator.compare(left, right));

        var sortedSkills = new SortedList<>(filteredSkills);
        sortedSkills.comparatorProperty().bind(skillTable.comparatorProperty());
        skillTable.setItems(sortedSkills);
        skillGroupColumn.setSortType(TableColumn.SortType.ASCENDING);
        skillNameColumn.setSortType(TableColumn.SortType.ASCENDING);
        skillTable.getSortOrder().setAll(skillGroupColumn, skillNameColumn);

        var sortedCyberware = new SortedList<>(cyberware);
        sortedCyberware.comparatorProperty().bind(cyberwareTable.comparatorProperty());
        cyberwareTable.setItems(sortedCyberware);
        cyberwareCategoryColumn.setSortType(TableColumn.SortType.ASCENDING);
        cyberwareNameColumn.setSortType(TableColumn.SortType.ASCENDING);
        cyberwareTable.getSortOrder().setAll(cyberwareCategoryColumn, cyberwareNameColumn);

        catalogNameColumn.setComparator(russianCollator::compare);
        catalogCategoryColumn.setComparator(russianCollator::compare);
        catalogStatsColumn.setComparator(russianCollator::compare);
        catalogSourceColumn.setComparator(catalogSourceComparator(russianCollator));

        filteredCatalog = new FilteredList<>(catalog, item -> true);
        var sortedCatalog = new SortedList<>(filteredCatalog);
        sortedCatalog.comparatorProperty().bind(Bindings.createObjectBinding(
                () -> {
                    TableColumn<CatalogItem, ?> primary = catalogTable.getSortOrder().isEmpty()
                            ? null
                            : catalogTable.getSortOrder().getFirst();
                    return catalogSortComparator(
                            catalogTable.getComparator(),
                            primary == catalogPriceColumn,
                            primary == catalogStatsColumn
                    );
                },
                catalogTable.comparatorProperty(),
                catalogTable.getSortOrder()
        ));
        catalogTable.setItems(sortedCatalog);
        catalogCategoryColumn.setSortType(TableColumn.SortType.ASCENDING);
        catalogNameColumn.setSortType(TableColumn.SortType.ASCENDING);
        catalogTable.getSortOrder().setAll(catalogCategoryColumn, catalogNameColumn);
    }

    private void setupListeners() {
        characterList.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            if (oldValue != null && oldValue != newValue) {
                saveFormToCharacter();
            }
            if (newValue != null) {
                loadCharacter(newValue);
            }
        });

        characterNameField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (currentCharacter != null && !loading) {
                currentCharacter.setName(newValue);
                characterList.refresh();
                requestSave("Имя изменено");
            }
        });
        handleField.textProperty().addListener((observable, oldValue, newValue) -> requestSave("Позывной изменён"));
        listen(cashSpinner);
        listen(improvementSpinner);
        listen(currentHpSpinner);
        listen(currentHumanitySpinner);
        listen(armorHeadSpinner);
        listen(armorBodySpinner);
        statSpinners().values().forEach(spinner -> spinner.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (!loading) {
                saveStatsToCharacter();
                refreshSkillBases();
                refreshDerivedValues();
                requestSave("Характеристика изменена");
            }
        }));
        listenRichText(
                biographyEditor,
                CharacterData::getBiography,
                "Личная история изменена"
        );
        listenRichText(notesEditor, CharacterData::getNotes, "Заметки изменены");

        skillSearchField.textProperty().addListener((observable, oldValue, newValue) -> filterSkills());
        onlyBasicSkillsCheck.selectedProperty().addListener((observable, oldValue, newValue) -> filterSkills());
        skillSpecializationNameField.textProperty().addListener((observable, oldValue, newValue) ->
                clearSpecializationError()
        );
        skillSpecializationTypeCombo.valueProperty().addListener((observable, oldValue, newValue) ->
                clearSpecializationError()
        );
        catalogSearchField.textProperty().addListener((observable, oldValue, newValue) -> filterCatalog());
        catalogSourceCombo.valueProperty().addListener((observable, oldValue, newValue) -> filterCatalog());
        catalogCategoryCombo.valueProperty().addListener((observable, oldValue, newValue) -> filterCatalog());
        catalogTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> showCatalogDetails(newValue)
        );
        catalogTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && catalogTable.getSelectionModel().getSelectedItem() != null) {
                addSelectedCatalogItem();
            }
        });
        skillTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && skillTable.getSelectionModel().getSelectedItem() != null) {
                rollSkill(skillTable.getSelectionModel().getSelectedItem());
            }
        });
        skillTable.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.DELETE
                    && skillTable.getEditingCell() == null
                    && !(event.getTarget() instanceof TextInputControl)) {
                removeSkillSpecialization();
                event.consume();
            }
        });
    }

    private void listenRichText(
            HTMLEditor editor,
            Function<CharacterData, String> storedValue,
            String message
    ) {
        Runnable changed = () -> queueRichTextSave(editor, storedValue, message);
        editor.addEventHandler(ActionEvent.ACTION, event -> changed.run());
        editor.addEventHandler(javafx.scene.input.KeyEvent.KEY_RELEASED, event -> changed.run());
        editor.addEventHandler(InputMethodEvent.INPUT_METHOD_TEXT_CHANGED, event -> changed.run());
    }

    private void setupRichTextWebViews() {
        URL stylesheet = ThemeService.richTextStylesheet(ThemeService.activeMode());
        setupRichTextWebView(
                biographyEditor,
                stylesheet,
                CharacterData::getBiography,
                "Личная история изменена"
        );
        setupRichTextWebView(notesEditor, stylesheet, CharacterData::getNotes, "Заметки изменены");
    }

    private void applyThemeSelection(ThemeMode mode) {
        if (mode == null) {
            return;
        }
        if (root.getScene() != null) {
            ThemeService.apply(root.getScene(), mode);
        }
        applyBrandingAssets(mode);
        URL editorSheet = ThemeService.richTextStylesheet(mode);
        applyEditorStylesheet(biographyEditor, editorSheet);
        applyEditorStylesheet(notesEditor, editorSheet);
        statusLabel.setText("Тема: " + mode.label());
    }

    private void applyBrandingAssets(ThemeMode mode) {
        if (wordmarkImageView != null) {
            wordmarkImageView.setImage(ThemeService.wordmark(mode));
        }
        if (ecgImageView != null) {
            ecgImageView.setImage(ThemeService.ecgStrip(mode));
        }
    }

    private void applyEditorStylesheet(HTMLEditor editor, URL stylesheet) {
        if (editor == null || stylesheet == null) {
            return;
        }
        if (editor.getSkin() == null) {
            editor.applyCss();
        }
        if (editor.lookup(".web-view") instanceof WebView webView) {
            webView.getEngine().setUserStyleSheetLocation(stylesheet.toExternalForm());
        }
    }

    private void setSaveIndicator(String stateClass, String text) {
        if (saveIndicatorLabel != null) {
            saveIndicatorLabel.getStyleClass().removeAll("save-state-saved", "save-state-saving", "save-state-error");
            saveIndicatorLabel.getStyleClass().add(stateClass);
        }
        if (saveStateTextLabel != null) {
            saveStateTextLabel.getStyleClass().removeAll("save-state-saved", "save-state-saving", "save-state-error");
            saveStateTextLabel.getStyleClass().add(stateClass);
            saveStateTextLabel.setText(text);
        }
    }

    private void setupRichTextWebView(
            HTMLEditor editor,
            URL stylesheet,
            Function<CharacterData, String> storedValue,
            String message
    ) {
        editor.applyCss();
        if (!(editor.lookup(".web-view") instanceof WebView webView)) {
            return;
        }
        if (stylesheet != null) {
            webView.getEngine().setUserStyleSheetLocation(stylesheet.toExternalForm());
        }

        Runnable changed = () -> queueRichTextSave(editor, storedValue, message);
        webView.getEngine().documentProperty().addListener(
                (observable, oldDocument, newDocument) -> listenToRichTextDocument(newDocument, changed)
        );
        listenToRichTextDocument(webView.getEngine().getDocument(), changed);
    }

    private void queueRichTextSave(
            HTMLEditor editor,
            Function<CharacterData, String> storedValue,
            String message
    ) {
        CharacterData editedCharacter = currentCharacter;
        Platform.runLater(() -> {
            if (loading || editedCharacter == null || currentCharacter != editedCharacter) {
                return;
            }
            if (!Objects.equals(storedValue.apply(editedCharacter), editor.getHtmlText())) {
                requestSave(message);
            }
        });
    }

    private void loadCatalog() {
        catalog.setAll(CatalogRepository.load().stream()
                .sorted(java.util.Comparator.comparing(CatalogItem::category).thenComparing(CatalogItem::name))
                .toList());
        var sources = catalog.stream().map(CatalogItem::source).distinct().sorted().toList();
        var categories = catalog.stream().map(CatalogItem::category).distinct().sorted().toList();
        catalogSourceCombo.setItems(withAll("Все источники", sources));
        catalogCategoryCombo.setItems(withAll("Все категории", categories));
        catalogCategoryCombo.getItems().add(1, ALL_CYBERWARE);
        catalogSourceCombo.getSelectionModel().selectFirst();
        catalogCategoryCombo.getSelectionModel().selectFirst();
        filterCatalog();
    }

    private void loadCharacters() {
        try {
            var loadedCharacters = store.load();
            restoreCyberwareCategories(loadedCharacters);
            characters.setAll(loadedCharacters);
        } catch (IllegalStateException error) {
            showError(message("characters.load.failed"), error.getMessage());
            throw error;
        }
        if (characters.isEmpty()) {
            var character = newCharacter();
            characters.add(character);
        }
        characterList.setItems(characters);
        characterCountLabel.setText(Integer.toString(characters.size()));
        characterList.getSelectionModel().selectFirst();
    }

    private CharacterData newCharacter() {
        CharacterData character = CharacterData.createDefault();
        character.getSkills().putAll(SkillRepository.startingSkills());
        return character;
    }

    @FXML
    private void createCharacter() {
        saveFormToCharacter();
        var character = newCharacter();
        characters.add(character);
        characterList.getSelectionModel().select(character);
        characterCountLabel.setText(Integer.toString(characters.size()));
        persistNow();
        Platform.runLater(characterNameField::requestFocus);
    }

    @FXML
    private void duplicateCharacter() {
        if (currentCharacter == null) {
            return;
        }
        saveFormToCharacter();
        CharacterData copy = copyOf(currentCharacter);
        characters.add(copy);
        characterList.getSelectionModel().select(copy);
        characterCountLabel.setText(Integer.toString(characters.size()));
        persistNow();
    }

    @FXML
    private void deleteCharacter() {
        if (currentCharacter == null) {
            return;
        }
        var alert = new Alert(
                Alert.AlertType.CONFIRMATION,
                "Удалить персонажа «" + currentCharacter.getName() + "»? Это действие нельзя отменить.",
                ButtonType.CANCEL,
                ButtonType.OK
        );
        initDialogOwner(alert);
        alert.setTitle("Удаление персонажа");
        alert.setHeaderText("Подтвердите удаление");
        if (alert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        int index = characterList.getSelectionModel().getSelectedIndex();
        characters.remove(currentCharacter);
        if (characters.isEmpty()) {
            characters.add(newCharacter());
        }
        characterList.getSelectionModel().select(Math.min(index, characters.size() - 1));
        characterCountLabel.setText(Integer.toString(characters.size()));
        persistNow();
    }

    private CharacterData copyOf(CharacterData source) {
        var copy = new CharacterData();
        copy.setName(source.getName() + " (копия)");
        copy.setHandle(source.getHandle());
        copy.setAvatarImage(source.getAvatarImage());
        copy.setRoles(source.getRoles());
        copy.getStats().putAll(source.getStats());
        copy.getSkills().putAll(source.getSkills());
        copy.setCurrentHp(source.getCurrentHp());
        copy.setCurrentHumanity(source.getCurrentHumanity());
        copy.setImprovementPoints(source.getImprovementPoints());
        copy.setCash(source.getCash());
        copy.setArmorHead(source.getArmorHead());
        copy.setArmorBody(source.getArmorBody());
        copy.setBiography(source.getBiography());
        copy.setNotes(source.getNotes());
        source.getWeapons().forEach(item -> {
            var value = new WeaponEntry();
            value.setCatalogId(item.getCatalogId());
            value.setName(item.getName());
            value.setSkill(item.getSkill());
            value.setDamage(item.getDamage());
            value.setMagazine(item.getMagazine());
            value.setRateOfFire(item.getRateOfFire());
            value.setSource(item.getSource());
            copy.getWeapons().add(value);
        });
        source.getInventory().forEach(item -> {
            var value = new OwnedItem();
            value.setCatalogId(item.getCatalogId());
            value.setName(item.getName());
            value.setCategory(item.getCategory());
            value.setQuantity(item.getQuantity());
            value.setEquipped(item.isEquipped());
            value.setSource(item.getSource());
            value.setPrice(item.getPrice());
            value.setNotes(item.getNotes());
            copy.getInventory().add(value);
        });
        source.getCyberware().forEach(item -> {
            var value = new CyberwareEntry();
            value.setCatalogId(item.getCatalogId());
            value.setName(item.getName());
            value.setCategory(item.getCategory());
            value.setSource(item.getSource());
            value.setPrice(item.getPrice());
            value.setHumanityLoss(item.getHumanityLoss());
            value.setInstalled(item.isInstalled());
            value.setNotes(item.getNotes());
            copy.getCyberware().add(value);
        });
        return copy;
    }

    private void restoreCyberwareCategories(List<CharacterData> loadedCharacters) {
        for (CharacterData character : loadedCharacters) {
            var iterator = character.getCyberware().iterator();
            while (iterator.hasNext()) {
                var entry = iterator.next();
                var catalogItem = catalog.stream()
                        .filter(item -> item.id().equals(entry.getCatalogId()))
                        .findFirst()
                        .orElse(null);
                if (catalogItem == null) {
                    continue;
                }
                if (!"chrome-elf4nt".equals(catalogItem.id())) {
                    if (catalogItem.isCyberware()) {
                        entry.setCategory(catalogItem.category());
                    }
                    continue;
                }
                var inventoryItem = character.getInventory().stream()
                        .filter(item -> catalogItem.id().equals(item.getCatalogId()))
                        .findFirst();
                if (inventoryItem.isPresent()) {
                    var item = inventoryItem.get();
                    item.setQuantity(item.getQuantity() + 1);
                    item.setEquipped(item.isEquipped() || entry.isInstalled());
                } else {
                    var item = new OwnedItem(catalogItem);
                    item.setEquipped(entry.isInstalled());
                    item.setNotes(entry.getNotes());
                    character.getInventory().add(item);
                }
                iterator.remove();
            }
        }
    }

    private void loadCharacter(CharacterData character) {
        loading = true;
        currentCharacter = character;
        characterNameField.setText(character.getName());
        handleField.setText(character.getHandle());
        showRoles(character.getRoles());
        setSpinner(cashSpinner, character.getCash());
        setSpinner(improvementSpinner, character.getImprovementPoints());
        character.getStats().forEach((code, value_) -> {
            if (value_ != null) {
                setSpinner(statSpinners().get(code), value_);
            }
        });
        setRangeSpinner(currentHpSpinner, character.maximumHp(), character.getCurrentHp());
        setRangeSpinner(currentHumanitySpinner, character.maximumHumanity(), character.getCurrentHumanity());
        setSpinner(armorHeadSpinner, character.getArmorHead());
        setSpinner(armorBodySpinner, character.getArmorBody());
        biographyEditor.setHtmlText(RichTextDocument.forEditor(character.getBiography()));
        notesEditor.setHtmlText(RichTextDocument.forEditor(character.getNotes()));
        weapons.setAll(character.getWeapons());
        inventory.setAll(character.getInventory());
        cyberware.setAll(character.getCyberware());
        skills.setAll(SkillRepository.forCharacter(character.getSkills()).stream().map(entry ->
                new SkillRow(entry.definition(), entry.level())
        ).toList());
        loading = false;
        displayAvatar(character.getAvatarImage());
        filterSkills();
        refreshDerivedValues();
        statusLabel.setText("Загружен персонаж: " + character.getName());
    }

    private void saveFormToCharacter() {
        if (currentCharacter == null || loading) {
            return;
        }
        currentCharacter.setName(characterNameField.getText());
        currentCharacter.setHandle(handleField.getText());
        currentCharacter.setRoles(roleControls.stream()
                .map(control -> new RoleEntry(control.roleCombo().getValue(), control.rankSpinner().getValue()))
                .toList());
        currentCharacter.setCash(cashSpinner.getValue());
        currentCharacter.setImprovementPoints(improvementSpinner.getValue());
        saveStatsToCharacter();
        currentCharacter.setCurrentHp(currentHpSpinner.getValue());
        currentCharacter.setCurrentHumanity(currentHumanitySpinner.getValue());
        currentCharacter.setArmorHead(armorHeadSpinner.getValue());
        currentCharacter.setArmorBody(armorBodySpinner.getValue());
        currentCharacter.setBiography(biographyEditor.getHtmlText());
        currentCharacter.setNotes(notesEditor.getHtmlText());
        currentCharacter.getSkills().keySet().removeIf(id ->
                SkillRepository.isLegacyMigratedParentId(id)
                        || SkillRepository.isManagedSpecializationId(id)
        );
        skills.stream()
                .filter(row -> !SkillRepository.isSpecializableParent(row.definition()))
                .forEach(row -> currentCharacter.getSkills().put(row.definition().id(), row.level()));
        currentCharacter.getWeapons().clear();
        currentCharacter.getWeapons().addAll(weapons);
        currentCharacter.getInventory().clear();
        currentCharacter.getInventory().addAll(inventory);
        currentCharacter.getCyberware().clear();
        currentCharacter.getCyberware().addAll(cyberware);
    }

    private void saveStatsToCharacter() {
        if (currentCharacter == null) {
            return;
        }
        statSpinners().forEach((code, spinner) -> currentCharacter.getStats().put(code, spinner.getValue()));
    }

    private void showRoles(List<RoleEntry> roles) {
        roleControls.clear();
        rolesPane.getChildren().clear();
        roles.forEach(this::addRoleControl);
        updateRoleButtons();
    }

    private void addRoleControl(RoleEntry role) {
        var roleCombo = new ComboBox<String>(FXCollections.observableArrayList(ROLES));
        roleCombo.setPrefWidth(165);
        roleCombo.getSelectionModel().select(role.getRole());

        var rankLabel = new Label("РАНГ");
        rankLabel.getStyleClass().add("field-label");
        var rankSpinner = new Spinner<Integer>();
        rankSpinner.setEditable(true);
        rankSpinner.setMaxWidth(82);
        integerSpinner(rankSpinner, 1, 10, role.getRank());

        var removeButton = new Button("×");
        removeButton.setMnemonicParsing(false);
        removeButton.setAccessibleText("Удалить роль");
        removeButton.setTooltip(new Tooltip("Удалить роль"));
        removeButton.getStyleClass().addAll("danger-button", "role-remove-button");

        var row = new HBox(7, roleCombo, rankLabel, rankSpinner, removeButton);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("role-entry");
        var control = new RoleControl(row, roleCombo, rankSpinner, removeButton);
        roleControls.add(control);
        rolesPane.getChildren().add(row);

        roleCombo.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (loading || control.updating() || newValue == null) {
                return;
            }
            boolean duplicate = roleControls.stream()
                    .filter(other -> other != control)
                    .anyMatch(other -> newValue.equals(other.roleCombo().getValue()));
            if (duplicate) {
                control.setUpdating(true);
                roleCombo.getSelectionModel().select(oldValue);
                control.setUpdating(false);
                statusLabel.setText("Эта роль уже добавлена персонажу");
                return;
            }
            requestSave("Роль изменена");
        });
        rankSpinner.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (!loading) {
                requestSave("Ранг роли изменён");
            }
        });
        removeButton.setOnAction(event -> removeRole(control));
    }

    @FXML
    private void addRole() {
        String availableRole = ROLES.stream()
                .filter(role -> roleControls.stream().noneMatch(control -> role.equals(control.roleCombo().getValue())))
                .findFirst()
                .orElse(null);
        if (availableRole == null) {
            statusLabel.setText("Все роли уже добавлены");
            return;
        }
        addRoleControl(new RoleEntry(availableRole, 1));
        updateRoleButtons();
        requestSave("Добавлена новая роль");
    }

    private void removeRole(RoleControl control) {
        if (roleControls.size() <= 1) {
            return;
        }
        roleControls.remove(control);
        rolesPane.getChildren().remove(control.row());
        updateRoleButtons();
        requestSave("Роль удалена");
    }

    private void updateRoleButtons() {
        boolean onlyRole = roleControls.size() == 1;
        roleControls.forEach(control -> control.removeButton().setDisable(onlyRole));
        addRoleButton.setDisable(roleControls.size() >= ROLES.size());
    }

    private void requestSave(String message) {
        if (loading || currentCharacter == null) {
            return;
        }
        saveFormToCharacter();
        setSaveIndicator("save-state-saving", "СОХРАНЕНИЕ…");
        statusLabel.setText(message + " · сохранение…");
        autoSave.playFromStart();
    }

    private void persistNow() {
        saveFormToCharacter();
        try {
            store.save(characters);
            setSaveIndicator("save-state-saved", "СОХРАНЕНО");
            statusLabel.setText("Сохранено локально");
        } catch (IllegalStateException error) {
            setSaveIndicator("save-state-error", "ОШИБКА");
            statusLabel.setText("Ошибка сохранения");
            showError("Не удалось сохранить данные", error.getMessage());
        }
    }

    private void refreshDerivedValues() {
        if (currentCharacter == null) {
            return;
        }
        saveStatsToCharacter();
        currentCharacter.getCyberware().clear();
        currentCharacter.getCyberware().addAll(cyberware);
        int maxHp = currentCharacter.maximumHp();
        int hp = Math.min(currentHpSpinner.getValue(), maxHp);
        setRangeSpinner(currentHpSpinner, maxHp, hp);
        int maxHumanity = currentCharacter.maximumHumanity();
        int humanity = Math.min(currentHumanitySpinner.getValue(), maxHumanity);
        setRangeSpinner(currentHumanitySpinner, maxHumanity, humanity);

        currentHpHeroLabel.setText(Integer.toString(hp));
        hpMaxHeroLabel.setText("/ " + maxHp + " ПЗ");
        hpHeroProgress.setProgress(ratio(hp, maxHp));
        hpProgress.setProgress(ratio(hp, maxHp));
        String hpStatus = hp == 0
                ? "При смерти"
                : (hp <= currentCharacter.seriouslyWoundedThreshold() ? "Тяжело ранен" : "Норма");
        hpSummaryLabel.setText(hp + " / " + maxHp + " ПЗ · " + hpStatus);
        hpSummaryLabel.getStyleClass().removeAll("status-good", "status-warning", "status-danger");
        hpSummaryLabel.getStyleClass().add(hp <= currentCharacter.seriouslyWoundedThreshold()
                ? (hp == 0 ? "status-danger" : "status-warning")
                : "status-good");
        woundedLabel.setText(currentCharacter.seriouslyWoundedThreshold() + " ПЗ");
        deathSaveLabel.setText("ТЕЛ " + currentCharacter.stat("ТЕЛ"));

        humanityHeroLabel.setText(Integer.toString(humanity));
        humanityMaxHeroLabel.setText("/ " + maxHumanity);
        humanityHeroProgress.setProgress(ratio(humanity, maxHumanity));
        humanityProgress.setProgress(ratio(humanity, maxHumanity));
        humanitySummaryLabel.setText(humanity + " / " + maxHumanity);
        cashHeroLabel.setText(money(cashSpinner.getValue()));
        improvementHeroLabel.setText(Integer.toString(improvementSpinner.getValue()));
        int head = armorHeadSpinner.getValue();
        int body = armorBodySpinner.getValue();
        armorStatusLabel.setText(head == 0 && body == 0 ? "Не экипирована" : "Голова " + head + " · Тело " + body);
        cyberwareTable.refresh();
        if (!loading) {
            requestSave("Показатели обновлены");
        }
    }

    private void refreshSkillBases() {
        skills.forEach(SkillRow::refreshBase);
        skillTable.refresh();
    }

    @FXML
    private void addSkillSpecialization() {
        if (currentCharacter == null) {
            showSpecializationError("skills.specialization.no_character");
            return;
        }
        SkillDefinition parent = skillSpecializationTypeCombo.getValue();
        if (parent == null) {
            showSpecializationError("skills.specialization.type_required");
            return;
        }
        String label = skillSpecializationNameField.getText() == null
                ? ""
                : skillSpecializationNameField.getText().strip();
        SkillDefinition definition;
        try {
            definition = SkillRepository.specialization(parent, label);
        } catch (IllegalArgumentException ignored) {
            showSpecializationError("skills.specialization.invalid");
            return;
        }
        String normalizedId = normalized(definition.id());
        boolean exists = skills.stream().anyMatch(row -> normalized(row.definition().id()).equals(normalizedId));
        if (exists) {
            showSpecializationError("skills.specialization.duplicate");
            return;
        }
        SkillRow row = new SkillRow(definition, 0);
        skills.add(row);
        clearSpecializationError();
        skillSpecializationNameField.clear();
        onlyBasicSkillsCheck.setSelected(false);
        skillSearchField.clear();
        skillTable.getSelectionModel().select(row);
        skillTable.scrollTo(row);
        requestSave(message("skills.specialization.added"));
    }

    @FXML
    private void removeSkillSpecialization() {
        removeSkillSpecialization(skillTable.getSelectionModel().getSelectedItem());
    }

    private void removeSkillSpecialization(SkillRow row) {
        if (currentCharacter == null || row == null || !SkillRepository.isRemovableSpecialization(row.definition())) {
            return;
        }
        var confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                message("skills.specialization.confirm"),
                ButtonType.CANCEL,
                ButtonType.OK
        );
        initDialogOwner(confirmation);
        confirmation.setTitle(message("skills.specialization.title"));
        confirmation.setHeaderText(row.definition().name());
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            skills.remove(row);
            currentCharacter.getSkills().remove(row.definition().id());
            filterSkills();
            clearSpecializationError();
            requestSave(message("skills.specialization.removed"));
        }
    }

    private ListCell<SkillDefinition> specializationComboCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(SkillDefinition skill, boolean empty) {
                super.updateItem(skill, empty);
                if (empty || skill == null) {
                    setText(null);
                    return;
                }
                setText(skill.name() + (skill.multiplier() == 2 ? " (×2)" : ""));
            }
        };
    }

    private void showSpecializationError(String key) {
        String text = message(key);
        if (skillSpecializationErrorLabel != null) {
            skillSpecializationErrorLabel.setText(text);
            skillSpecializationErrorLabel.setVisible(true);
            skillSpecializationErrorLabel.setManaged(true);
        }
        if (statusLabel != null) {
            statusLabel.setText(text);
        }
    }

    private void clearSpecializationError() {
        if (skillSpecializationErrorLabel != null && skillSpecializationErrorLabel.isVisible()) {
            skillSpecializationErrorLabel.setText("");
            skillSpecializationErrorLabel.setVisible(false);
            skillSpecializationErrorLabel.setManaged(false);
        }
    }

    @FXML
    private void chooseAvatar() {
        if (currentCharacter == null) {
            return;
        }

        var chooser = new FileChooser();
        chooser.setTitle("Выберите аватар персонажа");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Изображения PNG, JPEG, GIF и BMP",
                "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"
        ));
        Path pictures = Path.of(System.getProperty("user.home"), "Pictures");
        if (Files.isDirectory(pictures)) {
            chooser.setInitialDirectory(pictures.toFile());
        }

        var selectedFile = chooser.showOpenDialog(root.getScene().getWindow());
        if (selectedFile == null) {
            return;
        }

        try {
            if (Files.size(selectedFile.toPath()) > MAX_AVATAR_FILE_SIZE) {
                throw new IOException("Размер изображения не должен превышать 10 МБ.");
            }
            byte[] avatar = Files.readAllBytes(selectedFile.toPath());
            Image image = decodeAvatar(avatar);
            currentCharacter.setAvatarImage(avatar);
            displayAvatar(image);
            requestSave("Аватар изменён");
        } catch (IOException | IllegalArgumentException error) {
            showError("Не удалось добавить аватар", error.getMessage());
        }
    }

    @FXML
    private void exportPdf() {
        if (currentCharacter == null) {
            return;
        }
        saveFormToCharacter();

        var chooser = new FileChooser();
        chooser.setTitle("Экспорт персонажа в PDF");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF-документ", "*.pdf"));
        chooser.setInitialFileName(pdfFileName(currentCharacter.getName()));
        var selectedFile = chooser.showSaveDialog(root.getScene().getWindow());
        if (selectedFile == null) {
            return;
        }

        Path destination = selectedFile.toPath();
        if (!destination.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            destination = destination.resolveSibling(destination.getFileName() + ".pdf");
        }
        try {
            pdfExportService.export(currentCharacter, destination, resources);
            statusLabel.setText("PDF экспортирован: " + destination.getFileName());
        } catch (IOException | RuntimeException error) {
            showError("Не удалось экспортировать PDF", error.getMessage());
        }
    }

    private void displayAvatar(byte[] avatar) {
        if (avatar == null || avatar.length == 0) {
            avatarImageView.setImage(null);
            avatarPlaceholderLabel.setVisible(true);
            return;
        }
        try {
            displayAvatar(decodeAvatar(avatar));
        } catch (IllegalArgumentException error) {
            avatarImageView.setImage(null);
            avatarPlaceholderLabel.setVisible(true);
        }
    }

    private void displayAvatar(Image image) {
        double targetAspectRatio = 3.0 / 4.0;
        double viewportWidth = image.getWidth();
        double viewportHeight = image.getHeight();
        if (viewportWidth / viewportHeight > targetAspectRatio) {
            viewportWidth = viewportHeight * targetAspectRatio;
        } else {
            viewportHeight = viewportWidth / targetAspectRatio;
        }
        avatarImageView.setViewport(new Rectangle2D(
                (image.getWidth() - viewportWidth) / 2,
                (image.getHeight() - viewportHeight) / 2,
                viewportWidth,
                viewportHeight
        ));
        avatarImageView.setImage(image);
        avatarPlaceholderLabel.setVisible(false);
    }

    private void filterSkills() {
        String search = normalized(skillSearchField.getText());
        boolean onlyBasic = onlyBasicSkillsCheck.isSelected();
        Set<String> visibleParentIds = new HashSet<>();
        for (SkillRow row : skills) {
            if (!SkillRepository.isSpecializableParent(row.definition())
                    && matchesSkillFilter(row, search, onlyBasic)) {
                String parentId = SkillRepository.parentIdOf(row.definition());
                if (SkillRepository.isSpecializableParentId(parentId)) {
                    visibleParentIds.add(parentId);
                }
            }
        }
        filteredSkills.setPredicate(row -> {
            SkillDefinition definition = row.definition();
            if (SkillRepository.isSpecializableParent(definition)) {
                return visibleParentIds.contains(definition.id())
                        || (!onlyBasic && matchesSkillFilter(row, search, false));
            }
            return matchesSkillFilter(row, search, onlyBasic);
        });
    }

    private boolean matchesSkillFilter(SkillRow row, String search, boolean onlyBasic) {
        boolean matchesText = search.isBlank()
                || normalized(row.definition().name()).contains(search)
                || normalized(row.definition().group()).contains(search);
        return matchesText && (!onlyBasic || row.definition().basic());
    }

    private void filterCatalog() {
        String search = normalized(catalogSearchField.getText());
        String source = catalogSourceCombo.getValue();
        String category = catalogCategoryCombo.getValue();
        filteredCatalog.setPredicate(item -> {
            boolean matchesText = search.isBlank()
                    || normalized(item.name()).contains(search)
                    || normalized(item.details()).contains(search);
            boolean matchesSource = source == null || source.startsWith("Все ") || item.source().equals(source);
            boolean matchesCategory = category == null
                    || category.equals("Все категории")
                    || (category.equals(ALL_CYBERWARE) ? item.isCyberware() : item.category().equals(category));
            return matchesText && matchesSource && matchesCategory;
        });
        catalogCountLabel.setText(Integer.toString(filteredCatalog.size()));
    }

    private void showCatalogDetails(CatalogItem item) {
        addCatalogButton.setDisable(item == null || item.category().equals("Правила"));
        if (item == null) {
            catalogDetailsNameLabel.setText("Выберите предмет");
            catalogDetailsCategoryLabel.setText("КАТАЛОГ");
            catalogDetailsStatsLabel.setText("");
            catalogDetailsLabel.setText("Выберите строку таблицы, чтобы открыть описание и параметры из книг.");
            catalogDetailsSourceLabel.setText("");
            return;
        }
        catalogDetailsNameLabel.setText(item.name());
        catalogDetailsCategoryLabel.setText(item.category().toUpperCase(Locale.ROOT));
        catalogDetailsStatsLabel.setText(catalogStats(item) + "   ·   " + item.priceLabel());
        catalogDetailsLabel.setText(item.details().isBlank() ? "Подробности смотрите в указанном источнике." : item.details());
        catalogDetailsSourceLabel.setText(item.sourceReference());
    }

    @FXML
    private void addSelectedCatalogItem() {
        CatalogItem item = catalogTable.getSelectionModel().getSelectedItem();
        if (item == null || item.category().equals("Правила")) {
            return;
        }
        if (item.isWeapon()) {
            weapons.add(new WeaponEntry(item));
            statusLabel.setText(item.name() + " добавлено в оружие");
        } else if (item.isCyberware()) {
            cyberware.add(new CyberwareEntry(item));
            statusLabel.setText(item.name() + " добавлено в киберимпланты");
        } else {
            var existing = inventory.stream()
                    .filter(entry -> item.id().equals(entry.getCatalogId()))
                    .findFirst();
            if (existing.isPresent()) {
                existing.get().setQuantity(existing.get().getQuantity() + 1);
                inventoryTable.refresh();
            } else {
                OwnedItem owned = new OwnedItem(item);
                if (item.isArmor() && item.stoppingPower() > 0) {
                    Optional<CatalogItem.ArmorSlot> slot = promptArmorSlot(item);
                    if (slot.isEmpty()) {
                        return;
                    }
                    applyArmorSlot(owned, slot.get(), item.stoppingPower());
                }
                inventory.add(owned);
            }
            statusLabel.setText(item.name() + " добавлено в инвентарь");
        }
        requestSave("Предмет добавлен");
    }

    private Optional<CatalogItem.ArmorSlot> promptArmorSlot(CatalogItem item) {
        String none = message("armor.equip.none");
        String head = message("armor.equip.head");
        String body = message("armor.equip.body");
        String both = message("armor.equip.both");
        String defaultChoice = switch (item.defaultArmorSlot()) {
            case HEAD -> head;
            case BODY -> body;
            case BOTH -> both;
            case NONE -> none;
        };
        var dialog = new ChoiceDialog<>(defaultChoice, List.of(none, head, body, both));
        initDialogOwner(dialog);
        dialog.setTitle(message("armor.equip.title"));
        dialog.setHeaderText(item.name());
        dialog.setContentText(message("armor.equip.prompt").replace("{0}", Integer.toString(item.stoppingPower())));
        return dialog.showAndWait().map(selected -> {
            if (selected.equals(head)) return CatalogItem.ArmorSlot.HEAD;
            if (selected.equals(body)) return CatalogItem.ArmorSlot.BODY;
            if (selected.equals(both)) return CatalogItem.ArmorSlot.BOTH;
            return CatalogItem.ArmorSlot.NONE;
        });
    }

    private void applyArmorSlot(OwnedItem item, CatalogItem.ArmorSlot slot, int stoppingPower) {
        if (slot == CatalogItem.ArmorSlot.NONE || stoppingPower <= 0) {
            item.setEquipped(false);
            return;
        }
        item.setEquipped(true);
        if (slot == CatalogItem.ArmorSlot.HEAD || slot == CatalogItem.ArmorSlot.BOTH) {
            setSpinner(armorHeadSpinner, stoppingPower);
        }
        if (slot == CatalogItem.ArmorSlot.BODY || slot == CatalogItem.ArmorSlot.BOTH) {
            setSpinner(armorBodySpinner, stoppingPower);
        }
    }

    @FXML
    private void removeWeapon() {
        WeaponEntry selected = weaponTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            weapons.remove(selected);
            requestSave("Оружие убрано");
        }
    }

    @FXML
    private void removeInventoryItem() {
        OwnedItem selected = inventoryTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            inventory.remove(selected);
            requestSave("Предмет убран");
        }
    }

    @FXML
    private void removeCyberware() {
        CyberwareEntry selected = cyberwareTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            cyberware.remove(selected);
            refreshDerivedValues();
        }
    }

    @FXML
    private void openWeaponCatalog() {
        openCatalog("Оружие");
    }

    @FXML
    private void openInventoryCatalog() {
        openCatalog("Все категории");
    }

    @FXML
    private void openCyberwareCatalog() {
        openCatalog(ALL_CYBERWARE);
    }

    private void openCatalog(String category) {
        mainTabs.getSelectionModel().select(5);
        catalogCategoryCombo.getSelectionModel().select(category);
        catalogSearchField.clear();
        catalogSearchField.requestFocus();
    }

    @FXML
    private void damageFive() {
        setSpinner(currentHpSpinner, Math.max(0, currentHpSpinner.getValue() - 5));
    }

    @FXML
    private void healFive() {
        int max = currentCharacter == null ? 100 : currentCharacter.maximumHp();
        setSpinner(currentHpSpinner, Math.min(max, currentHpSpinner.getValue() + 5));
    }

    @FXML
    private void rollD10() {
        DiceRoll roll = diceRoller.rollExplodingD10();
        showDiceRoll(
                "БРОСОК 1D10",
                roll,
                "1D10: " + roll.diceDescription() + " = " + roll.total()
        );
    }

    @FXML
    private void rollD6() {
        DiceRoll roll = diceRoller.rollD6(1);
        showDiceRoll(
                "БРОСОК 1D6",
                roll,
                "1D6: " + roll.diceDescription() + " = " + roll.total()
        );
    }

    @FXML
    private void rollInitiative() {
        int base = refSpinner.getValue();
        DiceRoll roll = diceRoller.rollExplodingD10().withModifier(base);
        showDiceRoll(
                "ИНИЦИАТИВА",
                roll,
                "Инициатива: РЕА " + base + " + " + roll.diceDescription() + " = " + roll.total()
        );
    }

    private void rollSkill(SkillRow row) {
        if (row == null || SkillRepository.isSpecializableParent(row.definition())) {
            statusLabel.setText(message("skills.parent.roll_blocked"));
            return;
        }
        DiceRoll roll = diceRoller.rollExplodingD10().withModifier(row.base());
        showDiceRoll(
                row.definition().name(),
                roll,
                row.definition().name() + ": база " + row.base() + " + "
                        + roll.diceDescription() + " = " + roll.total()
        );
    }

    private void rollWeaponDamage(WeaponEntry weapon) {
        List<Integer> options = DiceRoller.d6Counts(weapon.getDamage());
        if (options.isEmpty()) {
            statusLabel.setText("Для «" + weapon.getName() + "» не задан бросок урона D6");
            return;
        }

        int diceCount = options.getFirst();
        if (options.size() > 1) {
            List<String> labels = options.stream().map(count -> count + "d6").toList();
            var dialog = new ChoiceDialog<>(labels.getFirst(), labels);
            initDialogOwner(dialog);
            dialog.setTitle("Бросок урона");
            dialog.setHeaderText(weapon.getName());
            dialog.setContentText("Выберите формулу:");
            var selected = dialog.showAndWait();
            if (selected.isEmpty()) {
                return;
            }
            diceCount = Integer.parseInt(selected.get().substring(0, selected.get().length() - 2));
        }

        DiceRoll roll = diceRoller.rollD6(diceCount);
        showDiceRoll(
                weapon.getName() + " · УРОН",
                roll,
                weapon.getName() + ": урон " + roll.notation().toUpperCase(Locale.ROOT) + " · "
                        + roll.diceDescription() + " = " + roll.total()
        );
    }

    private void rollCyberwareHumanityLoss(CyberwareEntry implant) {
        var roll = diceRoller.rollHumanityLoss(implant.getHumanityLoss());
        showDiceRoll(
                implant.getName() + " · ПОТЕРЯ ЧЕЛОВЕЧНОСТИ",
                roll.diceRoll(),
                roll.total(),
                roll.description(),
                implant.getName() + ": потеря человечности " + roll.description().replace("  //  ", " · ")
        );
    }

    private void showDiceRoll(String title, DiceRoll roll, String status) {
        showDiceRoll(
                title,
                roll,
                roll.total(),
                roll.notation().toUpperCase(Locale.ROOT) + "  //  " + roll.description(),
                status
        );
    }

    private void showDiceRoll(String title, DiceRoll roll, int total, String breakdown, String status) {
        statusLabel.setText(status);
        diceRollTitleLabel.setText(title);
        diceRollBreakdownLabel.setText(breakdown);
        diceRollTotalLabel.setText(Integer.toString(total));

        dicePane.getChildren().clear();
        for (int index = 0; index < roll.dice().size(); index++) {
            dicePane.getChildren().add(new Die3DView(roll.dice().get(index), index));
        }

        diceOverlayHide.stop();
        diceOverlay.setVisible(true);
        diceOverlay.toFront();
        diceOverlayHide.playFromStart();
    }

    private void installKeyboardShortcuts() {
        if (root.getScene() == null) {
            return;
        }
        root.getScene().getAccelerators().put(
                new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN),
                this::persistNow
        );
        root.getScene().getAccelerators().put(
                new KeyCodeCombination(KeyCode.N, KeyCombination.CONTROL_DOWN),
                this::createCharacter
        );
        root.getScene().getAccelerators().put(
                new KeyCodeCombination(KeyCode.ESCAPE),
                () -> {
                    diceOverlayHide.stop();
                    if (diceOverlay != null) {
                        diceOverlay.setVisible(false);
                    }
                }
        );
    }

    private void listen(Spinner<Integer> spinner) {
        spinner.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (!loading) {
                refreshDerivedValues();
            }
        });
    }

    private void integerSpinner(Spinner<Integer> spinner, int min, int max, int initial) {
        spinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(min, max, initial));
    }

    private void setRangeSpinner(Spinner<Integer> spinner, int max, int value) {
        boolean previousLoading = loading;
        loading = true;
        int safeMax = Math.max(0, max);
        int safeValue = Math.max(0, Math.min(safeMax, value));
        spinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, safeMax, safeValue));
        loading = previousLoading;
    }

    private void setSpinner(Spinner<Integer> spinner, int value) {
        if (spinner == null || spinner.getValueFactory() == null) {
            return;
        }
        var factory = spinner.getValueFactory();
        if (factory instanceof SpinnerValueFactory.IntegerSpinnerValueFactory integers) {
            value = Math.max(integers.getMin(), Math.min(integers.getMax(), value));
        }
        factory.setValue(value);
    }

    private java.util.Map<String, Spinner<Integer>> statSpinners() {
        return java.util.Map.of(
                "ИНТ", intSpinner,
                "РЕА", refSpinner,
                "ЛВК", dexSpinner,
                "ТЕХ", techSpinner,
                "ХАР", coolSpinner,
                "ВОЛ", willSpinner,
                "УДА", luckSpinner,
                "СКО", moveSpinner,
                "ТЕЛ", bodySpinner,
                "ЭМП", empSpinner
        );
    }

    private <T> TableCell<T, Boolean> booleanCell(
            java.util.function.Predicate<T> getter,
            java.util.function.BiConsumer<T, Boolean> setter
    ) {
        return new TableCell<>() {
            private final CheckBox checkBox = new CheckBox();
            private T rowItem;

            {
                checkBox.setOnAction(event -> {
                    if (rowItem != null) {
                        setter.accept(rowItem, checkBox.isSelected());
                        requestSave("Экипировка изменена");
                    }
                });
            }

            @Override
            protected void updateItem(Boolean value, boolean empty) {
                super.updateItem(value, empty);
                int index = getIndex();
                if (empty || index < 0 || index >= getTableView().getItems().size()) {
                    rowItem = null;
                    setGraphic(null);
                    return;
                }
                rowItem = getTableView().getItems().get(index);
                checkBox.setSelected(getter.test(rowItem));
                setGraphic(checkBox);
            }
        };
    }

    private String message(String key) {
        return resources != null && resources.containsKey(key) ? resources.getString(key) : key;
    }

    static Comparator<Integer> nullableIntegerComparator(TableColumn<SkillRow, Integer> column) {
        return nullableIntegerComparator(() -> column.getSortType() == TableColumn.SortType.DESCENDING);
    }

    static Comparator<Integer> nullableIntegerComparator(java.util.function.BooleanSupplier descendingSort) {
        return (left, right) -> {
            if (left == null && right == null) {
                return 0;
            }
            // TableView reverses the comparator for descending sort.
            boolean descending = descendingSort.getAsBoolean();
            if (left == null) {
                return descending ? -1 : 1;
            }
            if (right == null) {
                return descending ? 1 : -1;
            }
            return Integer.compare(left, right);
        };
    }

    static final class SafeIntegerStringConverter extends IntegerStringConverter {
        @Override
        public Integer fromString(String value) {
            if (value == null || value.isBlank()) {
                return null;
            }
            try {
                return Integer.valueOf(value.strip());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
    }

    private void initDialogOwner(Dialog<?> dialog) {
        if (root != null && root.getScene() != null && root.getScene().getWindow() != null) {
            dialog.initOwner(root.getScene().getWindow());
        }
    }

    private void showError(String title, String message) {
        var alert = new Alert(Alert.AlertType.ERROR);
        initDialogOwner(alert);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private static final class RoleControl {
        private final HBox row;
        private final ComboBox<String> roleCombo;
        private final Spinner<Integer> rankSpinner;
        private final Button removeButton;
        private boolean updating;

        private RoleControl(
                HBox row,
                ComboBox<String> roleCombo,
                Spinner<Integer> rankSpinner,
                Button removeButton
        ) {
            this.row = row;
            this.roleCombo = roleCombo;
            this.rankSpinner = rankSpinner;
            this.removeButton = removeButton;
        }

        private HBox row() {
            return row;
        }

        private ComboBox<String> roleCombo() {
            return roleCombo;
        }

        private Spinner<Integer> rankSpinner() {
            return rankSpinner;
        }

        private Button removeButton() {
            return removeButton;
        }

        private boolean updating() {
            return updating;
        }

        private void setUpdating(boolean updating) {
            this.updating = updating;
        }
    }

    public final class SkillRow {
        private final SkillDefinition definition;
        private final IntegerProperty level;
        private final IntegerProperty base = new SimpleIntegerProperty();

        private SkillRow(SkillDefinition definition, int level) {
            this.definition = definition;
            this.level = new SimpleIntegerProperty(Math.max(0, Math.min(10, level)));
            this.level.addListener((observable, oldValue, newValue) -> refreshBase());
            refreshBase();
        }

        public SkillDefinition definition() {
            return definition;
        }

        public int level() {
            return level.get();
        }

        public IntegerProperty levelProperty() {
            return level;
        }

        public int base() {
            return base.get();
        }

        public IntegerProperty baseProperty() {
            return base;
        }

        public void setLevel(int value) {
            level.set(Math.max(0, Math.min(10, value)));
        }

        public void refreshBase() {
            base.set(statSpinners().get(definition.stat()).getValue() + level());
        }
    }
}
