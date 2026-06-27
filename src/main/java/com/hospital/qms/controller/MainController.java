package com.hospital.qms.controller;

import com.hospital.qms.db.QueueDAO;
import com.hospital.qms.model.Department;
import com.hospital.qms.model.QueueTicket;
import com.hospital.qms.model.QueueTicket.Priority;
import com.hospital.qms.model.QueueTicket.Status;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    // ── Registration tab ──────────────────────────────────────────────────────
    @FXML private TextField  patientNameField;
    @FXML private TextField  patientPhoneField;
    @FXML private ComboBox<Department> departmentCombo;
    @FXML private ComboBox<String>     priorityCombo;
    @FXML private Button     issueBtn;
    @FXML private VBox       ticketBox;
    @FXML private Label      ticketNumberLabel;
    @FXML private Label      ticketDetailsLabel;
    @FXML private Label      ticketPositionLabel;
    @FXML private Label      waitingCount;
    @FXML private Label      servingCount;
    @FXML private Label      servedCount;

    // ── Display board tab ─────────────────────────────────────────────────────
    @FXML private TableView<QueueTicket>   servingTable;
    @FXML private TableColumn<QueueTicket,String> srvCounterCol;
    @FXML private TableColumn<QueueTicket,String> srvTicketCol;
    @FXML private TableColumn<QueueTicket,String> srvPatientCol;
    @FXML private TableColumn<QueueTicket,String> srvDeptCol;
    @FXML private TableColumn<QueueTicket,String> srvPriorityCol;

    @FXML private TableView<QueueTicket>   waitingTable;
    @FXML private TableColumn<QueueTicket,String> wTicketCol;
    @FXML private TableColumn<QueueTicket,String> wPatientCol;
    @FXML private TableColumn<QueueTicket,String> wDeptCol;
    @FXML private TableColumn<QueueTicket,String> wPriorityCol;
    @FXML private TableColumn<QueueTicket,String> wIssuedCol;
    @FXML private TableColumn<QueueTicket,String> wPositionCol;

    // ── Admin tab ─────────────────────────────────────────────────────────────
    @FXML private Spinner<Integer> counterSpinner;
    @FXML private VBox   currentServingBox;
    @FXML private Label  currentTicketLabel;
    @FXML private Label  currentPatientLabel;
    @FXML private Label  currentDeptLabel;

    @FXML private TableView<QueueTicket>   adminTable;
    @FXML private TableColumn<QueueTicket,String> aTicketCol;
    @FXML private TableColumn<QueueTicket,String> aPatientCol;
    @FXML private TableColumn<QueueTicket,String> aPhoneCol;
    @FXML private TableColumn<QueueTicket,String> aDeptCol;
    @FXML private TableColumn<QueueTicket,String> aPriorCol;
    @FXML private TableColumn<QueueTicket,String> aStatusCol;
    @FXML private TableColumn<QueueTicket,String> aCounterCol;
    @FXML private TableColumn<QueueTicket,String> aIssuedCol;

    // ── Clock ─────────────────────────────────────────────────────────────────
    @FXML private Label clockLabel;

    // ── State ─────────────────────────────────────────────────────────────────
    private final QueueDAO dao = new QueueDAO();
    private QueueTicket currentlyServing = null;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DT_FMT   = DateTimeFormatter.ofPattern("HH:mm");

    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupRegistrationTab();
        setupDisplayTab();
        setupAdminTab();
        startClock();
        startAutoRefresh();
        refreshAll();
    }

    // ── Registration tab setup ────────────────────────────────────────────────

    private void setupRegistrationTab() {
        try {
            List<Department> depts = dao.getAllDepartments();
            departmentCombo.setItems(FXCollections.observableArrayList(depts));
        } catch (Exception e) {
            showError("DB Error", "Cannot load departments: " + e.getMessage());
        }
        priorityCombo.setItems(FXCollections.observableArrayList("NORMAL", "URGENT", "EMERGENCY"));
        priorityCombo.getSelectionModel().selectFirst();
    }

    @FXML
    private void onIssueTicket() {
        String name  = patientNameField.getText().trim();
        String phone = patientPhoneField.getText().trim();
        Department dept = departmentCombo.getValue();
        String priority  = priorityCombo.getValue();

        if (name.isEmpty()) { showError("Validation", "Patient name is required."); return; }
        if (dept == null)   { showError("Validation", "Please select a department."); return; }
        if (priority == null){ showError("Validation", "Please select a priority."); return; }

        try {
            String ticketNo = dao.generateTicketNumber(dept.getCode());

            QueueTicket ticket = new QueueTicket();
            ticket.setPatientName(name);
            ticket.setPatientPhone(phone.isEmpty() ? null : phone);
            ticket.setDepartmentId(dept.getId());
            ticket.setDepartmentName(dept.getName());
            ticket.setPriority(Priority.valueOf(priority));
            ticket.setTicketNumber(ticketNo);

            dao.issueTicket(ticket);

            // Show ticket preview
            ticketNumberLabel.setText(ticketNo);
            ticketDetailsLabel.setText(name + " → " + dept.getName() + "  |  Priority: " + priority);
            int waiting = dao.countWaiting();
            ticketPositionLabel.setText("You are approximately #" + waiting + " in the queue.");
            ticketBox.setVisible(true);

            refreshStats();
            refreshDisplayBoard();
            refreshAdminTable();

        } catch (Exception e) {
            showError("Error", "Could not issue ticket: " + e.getMessage());
        }
    }

    @FXML
    private void onClearForm() {
        patientNameField.clear();
        patientPhoneField.clear();
        departmentCombo.getSelectionModel().clearSelection();
        priorityCombo.getSelectionModel().selectFirst();
        ticketBox.setVisible(false);
    }

    // ── Display board setup ───────────────────────────────────────────────────

    private void setupDisplayTab() {
        // Serving table
        srvCounterCol .setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCounterNumber() != null ? "Counter " + d.getValue().getCounterNumber() : "-"));
        srvTicketCol  .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTicketNumber()));
        srvPatientCol .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPatientName()));
        srvDeptCol    .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDepartmentName()));
        srvPriorityCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPriority().name()));

        // Waiting table
        wTicketCol  .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTicketNumber()));
        wPatientCol .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPatientName()));
        wDeptCol    .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDepartmentName()));
        wPriorityCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPriority().name()));
        wIssuedCol  .setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getIssuedAt() != null ? d.getValue().getIssuedAt().format(DT_FMT) : "-"));
        // Position column – computed dynamically
        wPositionCol.setCellValueFactory(d -> {
            ObservableList<QueueTicket> items = waitingTable.getItems();
            int pos = items.indexOf(d.getValue()) + 1;
            return new SimpleStringProperty("#" + pos);
        });

        // Row colouring by priority
        waitingTable.setRowFactory(tv -> new TableRow<QueueTicket>() {
            @Override protected void updateItem(QueueTicket t, boolean empty) {
                super.updateItem(t, empty);
                getStyleClass().removeAll("row-emergency","row-urgent","row-normal");
                if (t != null && !empty) {
                    switch (t.getPriority()) {
                        case EMERGENCY -> getStyleClass().add("row-emergency");
                        case URGENT    -> getStyleClass().add("row-urgent");
                        default        -> getStyleClass().add("row-normal");
                    }
                }
            }
        });
    }

    private void refreshDisplayBoard() {
        try {
            List<QueueTicket> serving = dao.getServingNow();
            List<QueueTicket> waiting = dao.getWaitingQueue();
            Platform.runLater(() -> {
                servingTable.setItems(FXCollections.observableArrayList(serving));
                waitingTable.setItems(FXCollections.observableArrayList(waiting));
            });
        } catch (Exception e) { /* silently ignore refresh errors */ }
    }

    // ── Admin tab setup ───────────────────────────────────────────────────────

    private void setupAdminTab() {
        aTicketCol  .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTicketNumber()));
        aPatientCol .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPatientName()));
        aPhoneCol   .setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getPatientPhone() != null ? d.getValue().getPatientPhone() : "-"));
        aDeptCol    .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDepartmentName()));
        aPriorCol   .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPriority().name()));
        aStatusCol  .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().name()));
        aCounterCol .setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCounterNumber() != null ? String.valueOf(d.getValue().getCounterNumber()) : "-"));
        aIssuedCol  .setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getIssuedAt() != null ? d.getValue().getIssuedAt().format(DT_FMT) : "-"));

        // Colour-code rows by status
        adminTable.setRowFactory(tv -> new TableRow<QueueTicket>() {
            @Override protected void updateItem(QueueTicket t, boolean empty) {
                super.updateItem(t, empty);
                getStyleClass().removeAll("row-serving","row-served","row-skipped",
                                          "row-emergency","row-urgent");
                if (t != null && !empty) {
                    if (t.getStatus() == Status.SERVING)  getStyleClass().add("row-serving");
                    else if (t.getStatus() == Status.SERVED)   getStyleClass().add("row-served");
                    else if (t.getStatus() == Status.SKIPPED)  getStyleClass().add("row-skipped");
                    else if (t.getPriority() == Priority.EMERGENCY) getStyleClass().add("row-emergency");
                    else if (t.getPriority() == Priority.URGENT)    getStyleClass().add("row-urgent");
                }
            }
        });
    }

    @FXML
    private void onCallNext() {
        int counter = counterSpinner.getValue();
        try {
            QueueTicket next = dao.callNext(counter);
            if (next == null) {
                showInfo("Queue Empty", "No patients waiting in the queue.");
                currentServingBox.setVisible(false);
                currentlyServing = null;
                return;
            }
            currentlyServing = next;
            currentTicketLabel .setText("Ticket: " + next.getTicketNumber());
            currentPatientLabel.setText("Patient: " + next.getPatientName());
            currentDeptLabel   .setText("Department: " + next.getDepartmentName()
                    + "  |  Priority: " + next.getPriority().name());
            currentServingBox.setVisible(true);
            refreshAll();
        } catch (Exception e) {
            showError("Error", "Cannot call next: " + e.getMessage());
        }
    }

    @FXML
    private void onMarkServed() {
        if (currentlyServing == null) return;
        try {
            dao.markServed(currentlyServing.getId());
            currentlyServing = null;
            currentServingBox.setVisible(false);
            refreshAll();
        } catch (Exception e) {
            showError("Error", e.getMessage());
        }
    }

    @FXML
    private void onSkip() {
        if (currentlyServing == null) return;
        try {
            dao.markSkipped(currentlyServing.getId());
            currentlyServing = null;
            currentServingBox.setVisible(false);
            refreshAll();
        } catch (Exception e) {
            showError("Error", e.getMessage());
        }
    }

    @FXML
    private void onRefreshAdmin() { refreshAll(); }

    private void refreshAdminTable() {
        try {
            List<QueueTicket> all = dao.getTodayTickets();
            Platform.runLater(() -> adminTable.setItems(FXCollections.observableArrayList(all)));
        } catch (Exception e) { /* ignore */ }
    }

    // ── Shared helpers ────────────────────────────────────────────────────────

    private void refreshStats() {
        try {
            int w = dao.countWaiting();
            int sv = dao.countServing();
            int sd = dao.countServed();
            Platform.runLater(() -> {
                waitingCount.setText(String.valueOf(w));
                servingCount.setText(String.valueOf(sv));
                servedCount .setText(String.valueOf(sd));
            });
        } catch (Exception e) { /* ignore */ }
    }

    private void refreshAll() {
        refreshStats();
        refreshDisplayBoard();
        refreshAdminTable();
    }

    private void startClock() {
        Timeline clock = new Timeline(new KeyFrame(Duration.seconds(1), e ->
                clockLabel.setText(LocalDateTime.now().format(TIME_FMT))));
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();
    }

    private void startAutoRefresh() {
        Timeline refresh = new Timeline(new KeyFrame(Duration.seconds(10), e -> refreshAll()));
        refresh.setCycleCount(Timeline.INDEFINITE);
        refresh.play();
    }

    private void showError(String title, String msg) {
        Platform.runLater(() -> {
            Alert a = new Alert(Alert.AlertType.ERROR);
            a.setTitle(title);
            a.setHeaderText(null);
            a.setContentText(msg);
            a.showAndWait();
        });
    }

    private void showInfo(String title, String msg) {
        Platform.runLater(() -> {
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle(title);
            a.setHeaderText(null);
            a.setContentText(msg);
            a.showAndWait();
        });
    }
}
