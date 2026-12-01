package com.campus.client.controller;

import com.campus.client.api.ApiClient;
import com.campus.client.model.BookingItem;
import com.campus.client.model.NotificationItem;
import com.campus.client.model.ResourceItem;
import com.campus.client.model.UserSession;
import com.campus.client.util.DialogUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Controller for Faculty Workspace.
 * Styled identically to Student Dashboard using the Second Design Reference.
 * Provides:
 * - 4 Real Backend Statistics Cards
 * - Discovery & Booking of all campus resources
 * - My Reservations & History with Cancel / Vacate functionality
 * - Integrated Approvals Panel
 * - Notification Center
 */
public class FacultyDashboardController {

    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;
    @FXML private Label avatarBadgeLabel;
    @FXML private Label welcomeTitleLabel;
    @FXML private Label currentDateLabel;

    @FXML private ScrollPane overviewScrollPane;
    @FXML private Button btnOverview;
    @FXML private Button btnSearch;
    @FXML private Button btnMyBookings;
    @FXML private Button btnApprovals;
    @FXML private Button btnNotifications;
    @FXML private Button btnSettings;

    // 4 Statistics Cards
    @FXML private Label statTotalResources;
    @FXML private Label statAvailableResources;
    @FXML private Label statReservedResources;
    @FXML private Label statPendingApprovals;

    @FXML private StackPane contentArea;
    @FXML private VBox overviewView;
    @FXML private VBox myBookingsView;
    @FXML private VBox notificationsView;
    private Parent searchView;
    private Parent approvalsView;

    // Overview Featured Resources Table
    @FXML private TableView<ResourceItem> overviewResourceTable;
    @FXML private TableColumn<ResourceItem, String> colResName;
    @FXML private TableColumn<ResourceItem, String> colResType;
    @FXML private TableColumn<ResourceItem, Integer> colResCapacity;
    @FXML private TableColumn<ResourceItem, String> colResLocation;

    // My Reservations Table & Controls
    @FXML private ComboBox<String> reservationStatusFilter;
    @FXML private TableView<BookingItem> bookingsTable;
    @FXML private TableColumn<BookingItem, String> colCode;
    @FXML private TableColumn<BookingItem, String> colResource;
    @FXML private TableColumn<BookingItem, String> colPurpose;
    @FXML private TableColumn<BookingItem, String> colSlot;
    @FXML private TableColumn<BookingItem, String> colStatus;
    @FXML private Button cancelBookingButton;
    @FXML private Button btnVacateResource;

    // Notifications
    @FXML private ListView<String> notificationsList;
    @FXML private Button markAllReadButton;

    private final ObservableList<BookingItem> masterBookingsList = FXCollections.observableArrayList();
    private FilteredList<BookingItem> filteredBookingsList;
    private final ObservableList<String> notificationItems = FXCollections.observableArrayList();
    private Parent settingsView;
    private SettingsController settingsController;

    @FXML
    public void initialize() {
        updateUserDisplay();

        // Load saved theme
        Task<Map<String, Object>> themeTask = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                return ApiClient.getInstance().getSettings();
            }
        };
        themeTask.setOnSucceeded(e -> {
            Map<String, Object> set = themeTask.getValue();
            if (set != null && set.containsKey("appearance_theme")) {
                NavigationManager.applyTheme(String.valueOf(set.get("appearance_theme")));
            }
        });
        new Thread(themeTask).start();

        // Configure Overview Featured Resources Table
        if (overviewResourceTable != null) {
            colResName.setCellValueFactory(new PropertyValueFactory<>("name"));
            colResType.setCellValueFactory(new PropertyValueFactory<>("type"));
            colResCapacity.setCellValueFactory(new PropertyValueFactory<>("capacity"));
            colResLocation.setCellValueFactory(new PropertyValueFactory<>("location"));
        }

        // Configure My Reservations Table
        colCode.setCellValueFactory(new PropertyValueFactory<>("bookingCode"));
        colResource.setCellValueFactory(new PropertyValueFactory<>("resourceName"));
        colPurpose.setCellValueFactory(new PropertyValueFactory<>("purpose"));
        colSlot.setCellValueFactory(new PropertyValueFactory<>("startTime"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        filteredBookingsList = new FilteredList<>(masterBookingsList, b -> true);
        bookingsTable.setItems(filteredBookingsList);

        // Status Filter options
        reservationStatusFilter.setItems(FXCollections.observableArrayList("ALL", "CONFIRMED", "PENDING", "CANCELLED"));
        reservationStatusFilter.setValue("ALL");
        reservationStatusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyStatusFilter(newVal));

        // Enable action buttons when row selected
        bookingsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, selected) -> {
            boolean hasSelection = selected != null;
            boolean canCancel = hasSelection && !"CANCELLED".equalsIgnoreCase(selected.getStatus()) && !"REJECTED".equalsIgnoreCase(selected.getStatus());
            cancelBookingButton.setDisable(!canCancel);
            btnVacateResource.setDisable(!canCancel);
        });

        // Notifications List
        notificationsList.setItems(notificationItems);

        // Lazily load Search & Approvals Views
        try {
            FXMLLoader searchLoader = new FXMLLoader(getClass().getResource("/fxml/ResourceSearch.fxml"));
            searchView = searchLoader.load();
            searchView.setVisible(false);
            contentArea.getChildren().add(searchView);

            FXMLLoader appLoader = new FXMLLoader(getClass().getResource("/fxml/ApprovalPanel.fxml"));
            approvalsView = appLoader.load();
            approvalsView.setVisible(false);
            contentArea.getChildren().add(approvalsView);

            FXMLLoader settingsLoader = new FXMLLoader(getClass().getResource("/fxml/SettingsPage.fxml"));
            settingsView = settingsLoader.load();
            settingsController = settingsLoader.getController();
            settingsController.setBackCallback(() -> showOverviewTab(null));
            settingsView.setVisible(false);
            contentArea.getChildren().add(settingsView);
        } catch (IOException e) {
            e.printStackTrace();
        }

        // Load initial data
        refreshAnalyticsStats();
        refreshOverviewResources();
        refreshMyBookings(null);
        refreshNotifications();

        showOverviewTab(null);
    }

    private String getInitials(String name) {
        if (name == null || name.isBlank()) return "FC";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    private void applyStatusFilter(String status) {
        if (status == null || "ALL".equalsIgnoreCase(status)) {
            filteredBookingsList.setPredicate(b -> true);
        } else {
            filteredBookingsList.setPredicate(b -> status.equalsIgnoreCase(b.getStatus()));
        }
    }

    // ==========================================
    // DATA FETCHING METHODS
    // ==========================================

    private void refreshAnalyticsStats() {
        Task<Map<String, Object>> task = new Task<>() {
            @Override
            protected Map<String, Object> call() throws Exception {
                return ApiClient.getInstance().getAnalytics();
            }
        };

        task.setOnSucceeded(e -> {
            Map<String, Object> data = task.getValue();
            if (data != null) {
                if (statTotalResources != null && data.containsKey("totalResources"))
                    statTotalResources.setText(String.valueOf(data.get("totalResources")));
                if (statAvailableResources != null && data.containsKey("availableResources"))
                    statAvailableResources.setText(String.valueOf(data.get("availableResources")));
                if (statPendingApprovals != null && data.containsKey("pendingApprovals"))
                    statPendingApprovals.setText(String.valueOf(data.get("pendingApprovals")));
            }
        });

        new Thread(task).start();
    }

    private void refreshOverviewResources() {
        Task<List<ResourceItem>> task = new Task<>() {
            @Override
            protected List<ResourceItem> call() throws Exception {
                return ApiClient.getInstance().getAllResources();
            }
        };

        task.setOnSucceeded(e -> {
            List<ResourceItem> list = task.getValue();
            if (overviewResourceTable != null && list != null) {
                overviewResourceTable.setItems(FXCollections.observableArrayList(list));
            }
        });

        new Thread(task).start();
    }

    @FXML
    public void refreshMyBookings(ActionEvent event) {
        Task<List<BookingItem>> task = new Task<>() {
            @Override
            protected List<BookingItem> call() throws Exception {
                return ApiClient.getInstance().getMyBookings();
            }
        };

        task.setOnSucceeded(e -> {
            List<BookingItem> list = task.getValue();
            masterBookingsList.setAll(list != null ? list : List.of());
            applyStatusFilter(reservationStatusFilter.getValue());

            long activeCount = masterBookingsList.stream()
                    .filter(b -> "CONFIRMED".equalsIgnoreCase(b.getStatus()))
                    .count();
            if (statReservedResources != null) {
                statReservedResources.setText(String.valueOf(activeCount));
            }
        });

        new Thread(task).start();
    }

    private void refreshNotifications() {
        Task<List<NotificationItem>> task = new Task<>() {
            @Override
            protected List<NotificationItem> call() throws Exception {
                return ApiClient.getInstance().getNotifications();
            }
        };

        task.setOnSucceeded(e -> {
            notificationItems.clear();
            List<NotificationItem> notifs = task.getValue();
            if (notifs != null && !notifs.isEmpty()) {
                for (NotificationItem n : notifs) {
                    notificationItems.add("• " + n.getTitle() + "\n  " + n.getMessage());
                }
            } else {
                notificationItems.add("No unread alerts at this time. All schedules operating normally.");
            }
        });

        new Thread(task).start();
    }

    // ==========================================
    // ACTIONS & HANDLERS
    // ==========================================

    @FXML
    public void handleBookFromOverview(ActionEvent event) {
        ResourceItem selected = overviewResourceTable != null ? overviewResourceTable.getSelectionModel().getSelectedItem() : null;
        if (selected == null) {
            DialogUtil.showInfo("Select Resource", "Please select a campus space from the table first, then click Book Space.");
            return;
        }
        BookingFormController.openBookingModal(selected, LocalDate.now().plusDays(1), "09:00", "11:00");
        refreshMyBookings(null);
        refreshAnalyticsStats();
    }

    @FXML
    public void handleCancelBooking(ActionEvent event) {
        BookingItem selected = bookingsTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        boolean confirm = DialogUtil.showConfirmation("Cancel Reservation",
                "Are you sure you want to cancel reservation " + selected.getBookingCode() +
                " for " + selected.getResourceName() + "?\n\nThis will immediately free the resource for other campus members.");

        if (confirm) {
            executeCancellation(selected.getId(), "Reservation Cancelled");
        }
    }

    @FXML
    public void handleVacateBooking(ActionEvent event) {
        BookingItem selected = bookingsTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        boolean confirm = DialogUtil.showConfirmation("Vacate & Release Resource",
                "Finished using " + selected.getResourceName() + "?\n\n" +
                "Vacating the resource now will release the remainder of the booked slot back into the campus availability pool.");

        if (confirm) {
            executeCancellation(selected.getId(), "Resource Vacated & Released");
        }
    }

    private void executeCancellation(Long bookingId, String successTitle) {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                ApiClient.getInstance().cancelBooking(bookingId);
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            DialogUtil.showInfo(successTitle, "The space has been successfully released and availability is restored.");
            refreshMyBookings(null);
            refreshAnalyticsStats();
        });

        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            DialogUtil.showError("Operation Failed", ex != null ? ex.getMessage() : "Could not complete action.");
        });

        new Thread(task).start();
    }

    @FXML
    public void handleMarkAllRead(ActionEvent event) {
        notificationItems.clear();
        notificationItems.add("All notifications marked as read.");
        DialogUtil.showInfo("Notification Center", "All notifications marked as read.");
    }

    // ==========================================
    // TAB NAVIGATION
    // ==========================================

    @FXML
    public void showOverviewTab(ActionEvent event) {
        setAllViewsHidden();
        if (overviewScrollPane != null) overviewScrollPane.setVisible(true);
        setActiveButton(btnOverview);
        updateUserDisplay();
        refreshAnalyticsStats();
    }

    private void updateUserDisplay() {
        UserSession session = UserSession.getInstance();
        String name = session.getFullName() != null && !session.getFullName().isBlank() ? session.getFullName() : session.getUsername();
        if (userNameLabel != null) userNameLabel.setText(name);
        if (userRoleLabel != null) userRoleLabel.setText("FACULTY • " + (session.getDepartment() != null ? session.getDepartment() : "Academic Affairs"));
        if (avatarBadgeLabel != null) {
            avatarBadgeLabel.setText(getInitials(name));
        }
        if (welcomeTitleLabel != null) {
            welcomeTitleLabel.setText("Welcome back, " + name + "!");
        }
        if (currentDateLabel != null) {
            LocalDate today = LocalDate.now();
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy");
            currentDateLabel.setText("📅 " + today.format(fmt));
        }
    }

    @FXML
    public void showSearchTab(ActionEvent event) {
        setAllViewsHidden();
        if (searchView != null) searchView.setVisible(true);
        setActiveButton(btnSearch);
    }

    @FXML
    public void showMyBookingsTab(ActionEvent event) {
        setAllViewsHidden();
        if (myBookingsView != null) myBookingsView.setVisible(true);
        setActiveButton(btnMyBookings);
        refreshMyBookings(null);
    }

    @FXML
    public void showApprovalsTab(ActionEvent event) {
        setAllViewsHidden();
        if (approvalsView != null) approvalsView.setVisible(true);
        setActiveButton(btnApprovals);
    }

    @FXML
    public void showNotificationsTab(ActionEvent event) {
        setAllViewsHidden();
        if (notificationsView != null) notificationsView.setVisible(true);
        setActiveButton(btnNotifications);
        refreshNotifications();
    }

    @FXML
    public void handleSettings(ActionEvent event) {
        setAllViewsHidden();
        if (settingsController != null) {
            settingsController.loadAllData();
        }
        if (settingsView != null) settingsView.setVisible(true);
        setActiveButton(btnSettings);
    }

    private void setAllViewsHidden() {
        if (overviewScrollPane != null) overviewScrollPane.setVisible(false);
        if (myBookingsView != null) myBookingsView.setVisible(false);
        if (notificationsView != null) notificationsView.setVisible(false);
        if (searchView != null) searchView.setVisible(false);
        if (approvalsView != null) approvalsView.setVisible(false);
        if (settingsView != null) settingsView.setVisible(false);
    }

    private void setActiveButton(Button active) {
        if (btnOverview != null) btnOverview.getStyleClass().remove("nav-button-active");
        if (btnSearch != null) btnSearch.getStyleClass().remove("nav-button-active");
        if (btnMyBookings != null) btnMyBookings.getStyleClass().remove("nav-button-active");
        if (btnApprovals != null) btnApprovals.getStyleClass().remove("nav-button-active");
        if (btnNotifications != null) btnNotifications.getStyleClass().remove("nav-button-active");
        if (btnSettings != null) btnSettings.getStyleClass().remove("nav-button-active");

        if (active != null) active.getStyleClass().add("nav-button-active");
    }

    @FXML
    public void handleLogout(ActionEvent event) {
        UserSession.getInstance().clear();
        NavigationManager.showLogin();
    }
}
