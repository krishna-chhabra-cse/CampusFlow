package com.campus.client.controller;

import com.campus.client.api.ApiClient;
import com.campus.client.model.ResourceItem;
import com.campus.client.util.DialogUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/**
 * Controller for Resource Discovery & Booking.
 * Implements Section 5 & 6 requirements:
 * - Keyword search by resource name
 * - Category filter
 * - Date and time window selectors
 * - Minimum capacity filter
 * - Availability status filter
 * - View Details and Reserve actions
 * - Real AI Best-Fit Recommendation Heuristic integration
 */
public class ResourceSearchController {

    @FXML private TextField keywordField;
    @FXML private ComboBox<String> typeComboBox;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<String> startTimeComboBox;
    @FXML private ComboBox<String> endTimeComboBox;
    @FXML private TextField minCapacityField;
    @FXML private ComboBox<String> availabilityComboBox;
    @FXML private Button searchButton;
    @FXML private Button bookSelectedButton;
    @FXML private Button viewDetailsButton;

    @FXML private TableView<ResourceItem> resourceTable;
    @FXML private TableColumn<ResourceItem, Long> colId;
    @FXML private TableColumn<ResourceItem, String> colName;
    @FXML private TableColumn<ResourceItem, String> colType;
    @FXML private TableColumn<ResourceItem, String> colLocation;
    @FXML private TableColumn<ResourceItem, Integer> colCapacity;
    @FXML private TableColumn<ResourceItem, Boolean> colApproval;
    @FXML private TableColumn<ResourceItem, String> colStatus;
    @FXML private TableColumn<ResourceItem, String> colEquipment;

    private final ObservableList<ResourceItem> masterList = FXCollections.observableArrayList();
    private FilteredList<ResourceItem> filteredList;

    @FXML
    public void initialize() {
        // Setup Category Types
        typeComboBox.setItems(FXCollections.observableArrayList(
                "ALL", "LABORATORY", "SEMINAR_HALL", "CLASSROOM", "GPU_RESOURCE", "FACULTY_SLOT"
        ));
        typeComboBox.setValue("ALL");

        // Availability Filter
        if (availabilityComboBox != null) {
            availabilityComboBox.setItems(FXCollections.observableArrayList("ALL", "AVAILABLE", "UNDER_MAINTENANCE"));
            availabilityComboBox.setValue("ALL");
        }

        // Setup Time Slots
        ObservableList<String> times = FXCollections.observableArrayList(
                "08:00", "09:00", "10:00", "11:00", "12:00", "13:00", "14:00", "15:00", "16:00", "17:00", "18:00", "19:00", "20:00"
        );
        startTimeComboBox.setItems(times);
        endTimeComboBox.setItems(times);
        startTimeComboBox.setValue("09:00");
        endTimeComboBox.setValue("11:00");
        datePicker.setValue(LocalDate.now().plusDays(1));

        // Setup Table Columns
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colLocation.setCellValueFactory(new PropertyValueFactory<>("location"));
        colCapacity.setCellValueFactory(new PropertyValueFactory<>("capacity"));
        colApproval.setCellValueFactory(new PropertyValueFactory<>("requiresApproval"));
        if (colStatus != null) {
            colStatus.setCellValueFactory(new PropertyValueFactory<>("availabilityStatus"));
            colStatus.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        Label badge = new Label();
                        badge.getStyleClass().add("badge");
                        if ("AVAILABLE".equalsIgnoreCase(item)) {
                            badge.getStyleClass().add("badge-available");
                            badge.setText("● Available");
                        } else if ("RESERVED".equalsIgnoreCase(item)) {
                            badge.getStyleClass().add("badge-reserved");
                            badge.setText("● Reserved");
                        } else if (item.toUpperCase().contains("PENDING")) {
                            badge.getStyleClass().add("badge-pending");
                            badge.setText("● Pending");
                        } else {
                            badge.getStyleClass().add("badge-maintenance");
                            badge.setText("● Maintenance");
                        }
                        setGraphic(badge);
                        setText(null);
                    }
                }
            });
        }

        colApproval.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean req, boolean empty) {
                super.updateItem(req, empty);
                if (empty || req == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label badge = new Label();
                    badge.getStyleClass().add("badge");
                    if (Boolean.TRUE.equals(req)) {
                        badge.getStyleClass().add("badge-pending");
                        badge.setText("Requires Review");
                    } else {
                        badge.getStyleClass().add("badge-available");
                        badge.setText("Instant Book");
                    }
                    setGraphic(badge);
                    setText(null);
                }
            }
        });
        colEquipment.setCellValueFactory(new PropertyValueFactory<>("equipmentDetails"));

        filteredList = new FilteredList<>(masterList, p -> true);
        resourceTable.setItems(filteredList);

        // Selection listeners for action buttons
        resourceTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            boolean selected = (newVal != null);
            bookSelectedButton.setDisable(!selected || !newVal.isActive());
            if (viewDetailsButton != null) {
                viewDetailsButton.setDisable(!selected);
            }
        });

        // Keyword filter listener
        if (keywordField != null) {
            keywordField.textProperty().addListener((obs, oldVal, newVal) -> applyClientFilters());
        }
        if (availabilityComboBox != null) {
            availabilityComboBox.valueProperty().addListener((obs, oldVal, newVal) -> applyClientFilters());
        }

        handleSearch(null);
    }

    private void applyClientFilters() {
        String keyword = keywordField != null ? keywordField.getText().trim().toLowerCase() : "";
        String avail = availabilityComboBox != null ? availabilityComboBox.getValue() : "ALL";

        filteredList.setPredicate(res -> {
            boolean matchesKey = keyword.isEmpty() ||
                    res.getName().toLowerCase().contains(keyword) ||
                    res.getLocation().toLowerCase().contains(keyword) ||
                    (res.getEquipmentDetails() != null && res.getEquipmentDetails().toLowerCase().contains(keyword));

            boolean matchesAvail = "ALL".equalsIgnoreCase(avail) ||
                    ("AVAILABLE".equalsIgnoreCase(avail) && res.isActive()) ||
                    ("UNDER_MAINTENANCE".equalsIgnoreCase(avail) && !res.isActive());

            return matchesKey && matchesAvail;
        });
    }

    @FXML
    public void handleSearch(ActionEvent event) {
        String type = typeComboBox.getValue();
        if ("ALL".equalsIgnoreCase(type)) type = null;

        LocalDate date = datePicker.getValue();
        String dateStr = date != null ? date.toString() : null;
        String start = startTimeComboBox.getValue();
        String end = endTimeComboBox.getValue();

        Integer minCapacity = null;
        String capText = minCapacityField.getText().trim();
        if (!capText.isEmpty()) {
            try {
                minCapacity = Integer.parseInt(capText);
            } catch (NumberFormatException ignored) {}
        }

        final String finalType = type;
        final Integer finalCap = minCapacity;

        Task<List<ResourceItem>> searchTask = new Task<>() {
            @Override
            protected List<ResourceItem> call() throws Exception {
                return ApiClient.getInstance().searchResources(finalType, dateStr, start, end, finalCap);
            }
        };

        searchTask.setOnSucceeded(e -> {
            masterList.setAll(searchTask.getValue());
            applyClientFilters();
        });

        searchTask.setOnFailed(e -> {
            Throwable ex = searchTask.getException();
            DialogUtil.showError("Search Error", ex != null ? ex.getMessage() : "Unable to query resources.");
        });

        new Thread(searchTask).start();
    }

    @FXML
    public void handleResetFilters(ActionEvent event) {
        if (keywordField != null) keywordField.clear();
        typeComboBox.setValue("ALL");
        if (availabilityComboBox != null) availabilityComboBox.setValue("ALL");
        datePicker.setValue(LocalDate.now().plusDays(1));
        startTimeComboBox.setValue("09:00");
        endTimeComboBox.setValue("11:00");
        minCapacityField.clear();
        handleSearch(null);
    }

    @FXML
    public void handleViewDetails(ActionEvent event) {
        ResourceItem selected = resourceTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        DialogUtil.showInfo("Resource Specification Details",
                String.format("RESOURCE: %s (ID #%d)\n\n" +
                                "• Category: %s\n" +
                                "• Location: %s\n" +
                                "• Seating Capacity: %d persons\n" +
                                "• Status: %s\n" +
                                "• Approval Mandate: %s\n" +
                                "• Slot Duration Constraints: %d min minimum to %d min maximum\n" +
                                "• Installed Equipment / Hardware:\n  %s",
                        selected.getName(), selected.getId(),
                        selected.getType(), selected.getLocation(),
                        selected.getCapacity(),
                        selected.getAvailabilityStatus(),
                        selected.isRequiresApproval() ? "Requires Supervisor Review" : "Instant Confirmation",
                        selected.getMinSlotMinutes(), selected.getMaxSlotMinutes(),
                        selected.getEquipmentDetails() != null ? selected.getEquipmentDetails() : "Standard academic furnishings."));
    }

    /**
     * TOPIC 7 & Section 6: Real AI Best-Fit Recommendation Heuristic
     */
    @FXML
    public void handleRecommendBestFit(ActionEvent event) {
        String type = typeComboBox.getValue();
        LocalDate date = datePicker.getValue();
        if (date == null) date = LocalDate.now().plusDays(1);
        String startStr = startTimeComboBox.getValue();
        String endStr = endTimeComboBox.getValue();

        int attendees = 20;
        try {
            if (!minCapacityField.getText().trim().isEmpty()) {
                attendees = Integer.parseInt(minCapacityField.getText().trim());
            }
        } catch (NumberFormatException ignored) {}

        LocalDateTime startDt = LocalDateTime.of(date, LocalTime.parse(startStr != null ? startStr : "09:00"));
        LocalDateTime endDt = LocalDateTime.of(date, LocalTime.parse(endStr != null ? endStr : "11:00"));

        final int finalAttendees = attendees;
        final String finalType = type;

        Task<Map<String, Object>> recTask = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                return ApiClient.getInstance().recommendBestFit(finalType, finalAttendees, startDt.toString(), endDt.toString(), false);
            }
        };

        recTask.setOnSucceeded(e -> {
            Map<String, Object> res = recTask.getValue();
            if (res == null || res.isEmpty() || !res.containsKey("resource")) {
                DialogUtil.showInfo("Recommendation Engine",
                        "No single best-fit candidate found matching exact criteria without conflicts. Try relaxing filters or adjusting times.");
                return;
            }

            Object resourceObj = res.get("resource");
            String justification = (String) res.getOrDefault("justification", "Best fit found based on capacity and availability.");
            Number score = (Number) res.getOrDefault("fitnessScore", 95.0);

            if (resourceObj instanceof Map<?, ?> resMap) {
                String name = (String) resMap.get("name");
                Number cap = (Number) resMap.get("capacity");
                String loc = (String) resMap.get("location");
                Long resId = ((Number) resMap.get("id")).longValue();

                boolean proceed = DialogUtil.showConfirmation("AI Best-Fit Recommendation",
                        String.format("RECOMMENDED CANDIDATE:\n★ %s (Capacity: %s, %s)\n\n" +
                                        "• Suitability Score: %.1f / 100\n" +
                                        "• Allocation Heuristic Justification:\n%s\n\n" +
                                        "Would you like to reserve this recommended resource now?",
                                name, cap, loc, score.doubleValue(), justification));

                if (proceed) {
                    for (ResourceItem item : masterList) {
                        if (item.getId().equals(resId)) {
                            resourceTable.getSelectionModel().select(item);
                            handleBookSelected(null);
                            break;
                        }
                    }
                }
            }
        });

        recTask.setOnFailed(e -> {
            Throwable ex = recTask.getException();
            DialogUtil.showError("Recommendation Error", ex != null ? ex.getMessage() : "Failed to run recommendation engine.");
        });

        new Thread(recTask).start();
    }

    @FXML
    public void handleBookSelected(ActionEvent event) {
        ResourceItem selected = resourceTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        BookingFormController.openBookingModal(selected, datePicker.getValue(), startTimeComboBox.getValue(), endTimeComboBox.getValue());
    }
}
