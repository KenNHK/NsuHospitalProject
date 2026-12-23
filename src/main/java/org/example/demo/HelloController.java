package org.example.demo;

import exceptions.HospitalException;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import login.AccountRequest;
import login.FileSave;
import management.Admission;
import management.Department;
import management.Hospital;
import management.Room;
import management.billings.Bill;
import management.billings.Payment;
import management.records.Appointment;
import management.records.EmploymentStatus;
import management.records.MedicalRecord;
import management.records.Prescription;
import management.records.PrescriptionItem;
import people.Administrator;
import people.Doctor;
import people.Nurse;
import people.Patient;
import people.Person;
import people.Receptionist;
import people.Staff;
import services.AuthService;
import services.HospitalService;
import storage.Checks;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static org.example.demo.FormDialog.Action;
import static org.example.demo.FormDialog.amount;
import static org.example.demo.FormDialog.confirmed;
import static org.example.demo.FormDialog.number;
import static org.example.demo.FormDialog.parseTime;
import static org.example.demo.FormDialog.required;
import static org.example.demo.FormDialog.selected;
import static org.example.demo.FormDialog.time;

public class HelloController {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm");

    // Main FXML layout containers
    @FXML
    private BorderPane root;
    @FXML
    private StackPane screen;

    // File storage and lock state
    private FileSave file;
    private FileChannel lockChannel;
    private FileLock lock;

    // Backend services and active session
    private Hospital hospital;
    private HospitalService service;
    private AuthService auth;
    private Person current;

    // Navigation and screen state
    private String currentPage;
    private BorderPane workspace;
    private VBox page;
    private Label status;
    private Stage signInStage;
    private boolean showBedMap;

    // Saved table filter state across refreshes
    private TablePage<?> activeTable;
    private String savedSearchPage;
    private String savedSearchText = "";
    private String savedBloodFilter = "All blood groups";
    private final Map<String, Button> navigation = new LinkedHashMap<String, Button>();


    // Helper row and form item classes

    private static class ContactFields {
        final TextField phone;
        final TextField address;
        final TextField email;

        ContactFields(TextField phone, TextField address, TextField email) {
            this.phone = phone;
            this.address = address;
            this.email = email;
        }
    }


    private static class ContactValues {
        final String phone;
        final String address;
        final String email;

        ContactValues(String phone, String address, String email) {
            this.phone = phone;
            this.address = address;
            this.email = email;
        }
    }


    private static class AssignmentRow {
        final Nurse nurse;
        final Patient patient;

        AssignmentRow(Nurse nurse, Patient patient) {
            this.nurse = nurse;
            this.patient = patient;
        }
    }


    private static class ItemFields {
        final TextField name;
        final TextField dosage;
        final TextField frequency;
        final TextField days;
        final TextField instructions;

        ItemFields(TextField name, TextField dosage, TextField frequency, TextField days, TextField instructions) {
            this.name = name;
            this.dosage = dosage;
            this.frequency = frequency;
            this.days = days;
            this.instructions = instructions;
        }
    }


    public HelloController() {}


    /*
     * Local hospital data folder lifecycle.
     * Creates the data folder, acquires a single-instance file lock
     * (hospital.lock) so two windows cannot overwrite the same data,
     * loads hospital.bin if it exists, and opens the purple landing screen.
     */
    public void open(Path directory) {
        try {
            Files.createDirectories(directory);

            // Single-instance data folder lock
            lockChannel = FileChannel.open(directory.resolve("hospital.lock"),
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            lock = lockChannel.tryLock();
            if (lock == null) {
                throw new IOException("This hospital is already open in another application.");
            }

            file = new FileSave(directory.resolve("hospital.bin"));

            try {
                hospital = file.load();
                auth = new AuthService(hospital);
                service = new HospitalService(hospital, auth);
                landingScreen("");
            } catch (NoSuchFileException e) {
                if (!file.isFirstSetup()) {
                    throw e;
                }

                landingScreen("");
            }
        } catch (Exception e) {
            VBox errorBox = new VBox(12,
                    label("Unable to open hospital", "title"),
                    label(message(e), "error-text"),
                    label("Your data was left unchanged. Close the application and check the data folder.", "muted"),
                    action("Close", "close-app", () -> Platform.exit(), true));
            errorBox.setAlignment(Pos.CENTER);
            errorBox.setPadding(new Insets(30));
            screen.getChildren().setAll(errorBox);
        }
    }


    public void close() throws IOException {
        closeSignInPopup();
        try {
            if (lock != null && lock.isValid()) {
                lock.release();
            }
        } finally {
            if (lockChannel != null) {
                lockChannel.close();
            }
        }
    }


    private void closeSignInPopup() {
        if (signInStage != null) {
            signInStage.close();
            signInStage = null;
        }
    }


    // Shared UI helper methods

    private Label label(String text, String style) {
        Label value = new Label(text);
        if (style != null) {
            value.getStyleClass().add(style);
        }

        value.setWrapText(true);

        return value;
    }


    private Button action(String title, String id, Action handler, boolean primary) {
        Button button = new Button(title);
        button.setId(id);
        if (primary) {
            button.getStyleClass().add("primary-button");
        }

        button.setOnAction(e -> run(handler));

        return button;
    }


    private void run(Action handler) {
        try {
            handler.run();
        } catch (IOException e) {
            alert(Alert.AlertType.ERROR, "Storage error",
                    message(e) + "\nThe application will close. Previous saved data was kept where possible.");
            Platform.exit();
        } catch (Exception e) {
            alert(Alert.AlertType.WARNING, "Unable to complete action", message(e));
        }
    }


    private String message(Exception e) {
        if (e.getMessage() == null) {
            return e.getClass().getSimpleName();
        }

        return e.getMessage();
    }


    // Active owner window lookup (prefers open sign-in popup)
    private Window window() {
        if (signInStage != null && signInStage.isShowing()) {
            return signInStage;
        }

        return root.getScene().getWindow();
    }


    private void alert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.initOwner(window());
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(content);
        alert.showAndWait();
    }


    private boolean confirm(String title, String text) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.OK, ButtonType.CANCEL);
        alert.initOwner(window());
        alert.setTitle(title);
        alert.setHeaderText(title);
        ButtonType chosen = alert.showAndWait().orElse(ButtonType.CANCEL);

        return chosen == ButtonType.OK;
    }


    private FormDialog form(String title) {
        return new FormDialog(window(), title);
    }


    private VBox labeled(String caption, Control input) {
        Label lbl = label(caption, "field-label");
        lbl.setLabelFor(input);
        input.setMaxWidth(Double.MAX_VALUE);

        return new VBox(5, lbl, input);
    }


    private TextField textField(String id, String prompt) {
        TextField field = new TextField();
        field.setId(id);
        field.setPromptText(prompt);

        return field;
    }


    private PasswordField passwordField(String id, String prompt) {
        PasswordField field = new PasswordField();
        field.setId(id);
        field.setPromptText(prompt);

        return field;
    }


    private void clearSessionState() {
        if (current != null && file != null) {
            file.appendLog("Signed out: " + current.getID());
        }

        if (auth != null) {
            auth.signOut();
        }

        current = null;
        currentPage = null;
        workspace = null;
        page = null;
        status = null;
        activeTable = null;
        showBedMap = false;
        savedSearchPage = null;
        savedSearchText = "";
        savedBloodFilter = "All blood groups";
        navigation.clear();
    }


    /*
     * First menu (purple landing screen, 1260x720).
     * Shows the large hospital plus badge, the hospital name, and only
     * two buttons: Browse (guest access) and Sign in (opens a modal popup).
     */
    private void landingScreen(String notice) {
        clearSessionState();
        closeSignInPopup();

        // Big hospital plus badge
        Label plus = new Label("+");
        plus.setId("landing-plus");
        plus.getStyleClass().add("landing-plus");

        // Hospital title and subtitle
        String titleText = hospital == null ? "Hospital Management System" : hospital.getName();
        Label title = label(titleText, "landing-title");
        title.setAlignment(Pos.CENTER);

        Label subtitle = label("Simple care, appointments, medicines and records.", "landing-subtitle");
        subtitle.setAlignment(Pos.CENTER);

        Label note = label(notice, "landing-subtitle");
        note.setManaged(!notice.isEmpty());
        note.setVisible(!notice.isEmpty());

        // Landing action buttons (Browse and Sign in)
        Button browseBtn = new Button("Browse");
        browseBtn.setId("landing-browse");
        browseBtn.getStyleClass().add("landing-secondary-btn");
        browseBtn.setOnAction(e -> run(() -> browseScreen()));

        Button signInBtn = new Button("Sign in");
        signInBtn.setId("landing-sign-in");
        signInBtn.getStyleClass().add("landing-primary-btn");
        signInBtn.setOnAction(e -> openSignInPopup("", ""));

        HBox buttons = new HBox(18, browseBtn, signInBtn);
        buttons.setAlignment(Pos.CENTER);

        VBox center = new VBox(20, plus, title, subtitle, note, buttons);
        center.setAlignment(Pos.CENTER);
        center.getStyleClass().add("landing-stage");

        screen.getChildren().setAll(center);
    }


    /*
     * Browse page for guests before signing up.
     * Guests can choose only 3 actions: check available doctors,
     * order medicines, or book an appointment. Clicking any card
     * opens guest registration with the next 50000+ Patient/User ID.
     */
    private void browseScreen() {
        if (hospital == null || hospital.needsHospital()) {
            alert(Alert.AlertType.INFORMATION, "Setup not finished",
                    "The hospital owner must press Sign in and finish setup before browsing.");
            return;
        }

        // Top bar (Back and Sign in buttons)
        Label brand = label(hospital.getName(), "app-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button backBtn = action("Back", "browse-back", () -> landingScreen(""), false);
        Button signInBtn = action("Sign in", "browse-sign-in", () -> openSignInPopup("", ""), true);
        HBox top = new HBox(10, brand, spacer, backBtn, signInBtn);
        top.setAlignment(Pos.CENTER_LEFT);
        top.getStyleClass().add("topbar");

        // Browse page heading
        Label heading = label("Browse services", "title");
        Label hint = label(
                "Choose an option below. You will get a Patient/User ID (starting at 50000) and set a password to continue.",
                "muted");
        hint.setAlignment(Pos.CENTER);

        // Three guest service cards
        VBox doctorsCard = browseOptionCard(
                "1. Check available doctors",
                "View active doctors, specialties and consultation fees.",
                "Open doctors", "browse-doctors", "doctors");

        VBox medicinesCard = browseOptionCard(
                "2. Order medicines",
                "Browse available medicines and place an order.",
                "Open medicines", "browse-medicines", "medicines");

        VBox appointmentCard = browseOptionCard(
                "3. Book an appointment",
                "Pick a doctor, date and time for your visit.",
                "Book visit", "browse-appointment", "appointments");

        HBox cards = new HBox(18, doctorsCard, medicinesCard, appointmentCard);
        cards.setAlignment(Pos.CENTER);

        VBox content = new VBox(20, heading, hint, cards);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(40));

        BorderPane layout = new BorderPane();
        layout.setTop(top);
        layout.setCenter(content);
        screen.getChildren().setAll(layout);
    }


    private VBox browseOptionCard(String title, String description, String buttonText,
                                  String buttonId, String targetPage) {
        Label cardTitle = label(title, "section-title");
        Label cardCopy = label(description, "muted");
        cardCopy.setMaxWidth(240);

        Button openBtn = action(buttonText, buttonId, () -> browseRegisterAndGo(targetPage), true);
        openBtn.setMaxWidth(Double.MAX_VALUE);

        Region push = new Region();
        VBox.setVgrow(push, Priority.ALWAYS);

        VBox card = new VBox(12, cardTitle, cardCopy, push, openBtn);
        card.getStyleClass().add("browse-card");
        card.setPrefWidth(290);
        card.setPrefHeight(185);

        return card;
    }


    // Guest 50000+ Patient/User ID assignment and password setup
    private void browseRegisterAndGo(String targetPage) throws IOException {
        if (hospital == null || hospital.needsHospital()) {
            throw new IllegalStateException("Complete hospital setup first");
        }

        String nextId = hospital.nextID(Patient.class);
        FormDialog form = form("Set up your Patient/User account");
        form.notice("Your Patient/User ID will be: " + nextId
                + "\nFill in your details and set up a password to continue.");

        TextField name = form.text("Full name", "patient-name", "");
        TextField birth = form.text("Birth date (yyyy-MM-dd)", "patient-birth", "");
        ComboBox<String> group = form.choice("Blood group", "patient-blood", bloodGroups(), s -> s);
        TextField emergency = form.text("Emergency contact", "patient-emergency", "");
        ContactFields contact = contactForm(form, null);
        PasswordField password = form.password("Set password (8+ characters)", "new-password");
        PasswordField repeat = form.password("Confirm password", "repeat-password");

        form.show("Create account & continue", () -> {
            Patient patient = new Patient(hospital.nextID(Patient.class),
                    required(name, "Patient name"), required(emergency, "Emergency contact"));
            patient.setDateOfBirth(LocalDate.parse(required(birth, "Birth date")));
            patient.setBloodGroup(selected(group, "a blood group"));
            applyContactValues(patient, readContactValues(contact, null));

            // Account registration and password save
            char[] pass = confirmed(password, repeat);
            try {
                auth.register(patient, pass);
                current = auth.signIn(patient.getID(), pass);
            } finally {
                Arrays.fill(pass, '\0');
            }

            file.save(hospital);
            file.appendLog("Guest registered via Browse: " + patient.getID());

            // Direct redirect to selected service tab
            showWorkspace();
            go(targetPage);
            status.setText("Welcome! Your Patient/User ID is " + patient.getID());
            status.getStyleClass().setAll("label", "success-text");
        });
    }


    /*
     * Sign-in popup window (modal Stage for all roles).
     * Reuses this popup when switching between Login, Sign up,
     * Staff Request, Request Status, and Forgot ID screens.
     */

    private void showInSignInPopup(VBox card) {
        card.getStyleClass().add("login-card");
        card.setPrefWidth(420);
        card.setMaxWidth(430);
        card.setMaxHeight(Region.USE_PREF_SIZE);

        StackPane center = new StackPane(card);
        center.getStyleClass().add("login-stage");

        ScrollPane area = new ScrollPane(center);
        area.setFitToWidth(true);
        area.setFitToHeight(true);

        if (signInStage == null) {
            signInStage = new Stage();
            signInStage.initOwner(root.getScene().getWindow());
            signInStage.initModality(Modality.WINDOW_MODAL);
            signInStage.setTitle("Sign in");
            signInStage.setMinWidth(450);
            signInStage.setMinHeight(540);
            signInStage.setOnCloseRequest(e -> signInStage = null);

            Scene popupScene = new Scene(area, 480, 580);
            popupScene.getStylesheets().add(getClass().getResource("hospital.css").toExternalForm());
            signInStage.setScene(popupScene);
        } else {
            signInStage.getScene().setRoot(area);
        }

        if (!signInStage.isShowing()) {
            signInStage.show();
        } else {
            signInStage.toFront();
        }
    }


    private void openSignInPopup(String prefillId, String notice) {
        if (current != null) {
            clearSessionState();
        }

        TextField field = textField("login-id", "e.g. 40001 or 50000");
        field.setText(prefillId);

        PasswordField password = passwordField("login-password", "Your password");
        TextField visible = textField("visible-password", "Your password");
        visible.setVisible(false);
        visible.setManaged(false);

        // Password visibility toggle
        Button toggle = new Button("Show");
        toggle.setId("toggle-password");
        toggle.setOnAction(event -> {
            boolean show = password.isVisible();
            if (show) {
                visible.setText(password.getText());
                password.clear();
            } else {
                password.setText(visible.getText());
                visible.clear();
            }

            visible.setVisible(show);
            visible.setManaged(show);
            password.setVisible(!show);
            password.setManaged(!show);
            toggle.setText(show ? "Hide" : "Show");
        });
        HBox.setHgrow(password, Priority.ALWAYS);
        HBox.setHgrow(visible, Priority.ALWAYS);

        Label note = label(notice, "success-text");
        note.setManaged(!notice.isEmpty());
        note.setVisible(!notice.isEmpty());

        Label error = label("", "error-text");

        // Sign-in submit button and login handler
        Button login = new Button("Sign in");
        login.setId("login-submit");
        login.getStyleClass().add("primary-button");
        login.setMaxWidth(Double.MAX_VALUE);
        login.setDefaultButton(true);

        String guidance = "The hospital owner must sign up first using Request admin.";
        login.setOnAction(e -> {
            if (hospital == null) {
                password.clear();
                visible.clear();
                error.setText(guidance);
                return;
            }

            char[] pass = (visible.isVisible() ? visible : password).getText().toCharArray();
            visible.clear();

            try {
                current = auth.signIn(required(field, "Patient/User ID"), pass);
                password.clear();
                file.appendLog("Signed in: " + current.getID() + " (" + current.getRole() + ")");
                closeSignInPopup();

                if (hospital.needsHospital()) {
                    addHospitalScreen();
                } else {
                    showWorkspace();
                }
            } catch (Exception ex) {
                auth.signOut();
                current = null;
                error.setText(message(ex));
                password.clear();
            } finally {
                Arrays.fill(pass, '\0');
            }
        });

        // Account and recovery options grid
        Button signup = action("Patient/User sign up", "sign-up", () -> registerPatient(), false);
        Button staff = action("Request staff", "request-staff", () -> chooseRole(), false);
        Button adminBtn = action("Request admin", "request-admin", () -> {
            if (hospital == null) {
                firstAdminSignup();
            } else {
                requestForm("Administrator");
            }
        }, false);
        Button track = action("Request status", "request-status", () -> lookup(true), false);
        Button forgotID = action("Forgot user ID?", "forgot-id", () -> lookup(false), false);
        Button forgotPassword = action("Forgot password?", "forgot-password", () -> passwordHelp(), false);

        if (hospital == null) {
            Button[] blocked = {signup, staff, track, forgotPassword, forgotID};
            for (int i = 0; i < blocked.length; i++) {
                blocked[i].setOnAction(event -> error.setText(guidance));
            }
        } else if (hospital.needsHospital()) {
            Button[] blocked = {signup, staff, adminBtn, track};
            for (int i = 0; i < blocked.length; i++) {
                blocked[i].setOnAction(event -> error.setText("The first administrator must sign in and add the hospital."));
            }
        }

        GridPane links = new GridPane();
        links.setHgap(8);
        links.setVgap(8);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        links.getColumnConstraints().addAll(c1, c2);

        Button[] allLinks = {signup, staff, adminBtn, track, forgotID, forgotPassword};
        for (int i = 0; i < allLinks.length; i++) {
            allLinks[i].setMaxWidth(Double.MAX_VALUE);
        }

        links.add(signup, 0, 0);
        links.add(staff, 1, 0);
        links.add(adminBtn, 0, 1);
        links.add(track, 1, 1);
        links.add(forgotID, 0, 2);
        links.add(forgotPassword, 1, 2);

        String title = hospital == null ? "Hospital Management System" : hospital.getName();
        VBox card = new VBox(10,
                label(title, "app-title"),
                label("Sign in", "title"),
                note,
                labeled("Patient/User ID", field),
                new VBox(5, label("Password", "field-label"), new HBox(6, password, visible, toggle)),
                error,
                login,
                new Separator(),
                label("Account options", "muted"),
                links);

        showInSignInPopup(card);
    }


    private void firstAdminSignup() throws IOException {
        if (hospital != null || !file.isFirstSetup()) {
            throw new IOException("Hospital data already exists. Restart to load it.");
        }

        FormDialog form = form("Administrator sign-up");
        form.notice("Only the hospital owner should create the first administrator. Later requests need approval.");
        TextField name = form.text("Full name", "setup-admin", "");
        TextField email = form.text("Email", "setup-email", "");
        PasswordField password = form.password("Password (8+ characters)", "setup-password");
        PasswordField repeat = form.password("Confirm password", "setup-repeat");

        form.show("Sign up", () -> {
            Hospital candidate = new Hospital("H1");
            Administrator admin = new Administrator(candidate.nextID(Administrator.class), required(name, "Name"));
            admin.setEmail(required(email, "Email"));

            char[] pass = confirmed(password, repeat);
            try {
                candidate.initialize(admin, pass);
            } finally {
                Arrays.fill(pass, '\0');
            }

            file.saveFirst(candidate);
            file.appendLog("First administrator created: " + admin.getID());

            hospital = candidate;
            auth = new AuthService(hospital);
            service = new HospitalService(hospital, auth);
            openSignInPopup(admin.getID(), "Account created. Sign in with ID " + admin.getID() + " to add your hospital.");
        });
    }


    private void addHospitalScreen() {
        auth.requireAdministrator();

        TextField name = textField("hospital-name", "Hospital name");
        Label error = label("", "error-text");

        Button add = action("Add hospital", "add-hospital", () -> {
            if (name.getText().isBlank()) {
                error.setText("Enter the hospital name.");
                return;
            }

            hospital.addHospital(auth, name.getText());
            file.save(hospital);
            file.appendLog("Hospital configured: " + hospital.getName());
            showWorkspace();
        }, true);
        add.setDefaultButton(true);
        add.setMaxWidth(Double.MAX_VALUE);

        Button logout = action("Sign out", "logout", () -> landingScreen(""), false);
        logout.setMaxWidth(Double.MAX_VALUE);

        VBox card = new VBox(10,
                label("Welcome, " + current.getName(), "app-title"),
                label("Add hospital", "title"),
                label("Enter the hospital name to finish setup.", "muted"),
                labeled("Hospital name", name),
                error,
                add,
                logout);
        card.getStyleClass().add("login-card");
        card.setPrefWidth(420);
        card.setMaxWidth(440);
        card.setMaxHeight(Region.USE_PREF_SIZE);

        StackPane center = new StackPane(card);
        center.getStyleClass().add("login-stage");
        screen.getChildren().setAll(center);
    }


    // Role helpers

    private boolean isAdmin() {
        return current instanceof Administrator;
    }


    private boolean isDesk() {
        return isAdmin() || current instanceof Receptionist;
    }


    /*
     * Signed-in workspace layout.
     * Builds the role-based left sidebar, top header bar, scrollable
     * center page container, and bottom status bar inside a BorderPane.
     */
    private void showWorkspace() {
        workspace = new BorderPane();
        navigation.clear();

        // Role-based left navigation sidebar
        VBox side = new VBox(4);
        side.setPrefWidth(210);
        side.setMinWidth(210);
        side.getStyleClass().add("sidebar");

        nav(side, "overview", "Overview");
        if (isAdmin()) {
            nav(side, "departments", "Departments");
            nav(side, "rooms", "Rooms");
            nav(side, "staff", "Staff");
            nav(side, "requests", "Account requests");
        }

        if (isDesk()) {
            nav(side, "patients", "Patients");
            if (!isAdmin()) {
                nav(side, "rooms", "Rooms");
            }

            nav(side, "appointments", "Appointments");
            nav(side, "admissions", "Admissions");
            nav(side, "assignments", "Nurse assignments");
            nav(side, "bills", "Billing & payments");
        } else if (current instanceof Doctor) {
            nav(side, "appointments", "My appointments");
            nav(side, "admissions", "My admissions");
            nav(side, "records", "Medical records");
        } else if (current instanceof Nurse) {
            nav(side, "records", "Assigned patients");
            nav(side, "admissions", "Assigned admissions");
        } else if (current instanceof Patient) {
            nav(side, "doctors", "Browse doctors");
            nav(side, "medicines", "Order medicines");
            nav(side, "appointments", "My appointments");
            nav(side, "admissions", "My admissions");
            nav(side, "records", "My medical record");
            nav(side, "bills", "My bills");
        }

        nav(side, "profile", "My profile");

        // Sidebar footer (current user and sign-out button)
        Region fill = new Region();
        VBox.setVgrow(fill, Priority.ALWAYS);

        Button logout = action("Sign out", "logout", () -> landingScreen(""), false);
        logout.getStyleClass().add("nav-button");
        logout.setMaxWidth(Double.MAX_VALUE);

        side.getChildren().addAll(fill, new Separator(),
                label(current.getRole() + " (" + current.getID() + ")", "sidebar-footer"), logout);

        ScrollPane sideScroll = new ScrollPane(side);
        sideScroll.setFitToWidth(true);
        sideScroll.setFitToHeight(true);
        sideScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sideScroll.setPrefWidth(211);
        sideScroll.setMinWidth(211);
        workspace.setLeft(sideScroll);

        // Top header bar
        Label institution = label(hospital.getName(), "section-title");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox top = new HBox(12, institution, space,
                label(current.getName(), "identity"),
                label(current.getRole(), "muted"));
        top.setAlignment(Pos.CENTER_LEFT);
        top.getStyleClass().add("topbar");
        workspace.setTop(top);

        // Scrollable page container
        page = new VBox(14);
        page.getStyleClass().add("page");
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        workspace.setCenter(scroll);

        // Bottom status bar
        status = label("Ready", "muted");
        HBox footer = new HBox(status);
        footer.getStyleClass().add("statusbar");
        workspace.setBottom(footer);

        screen.getChildren().setAll(workspace);
        go("overview");
    }


    private void nav(VBox side, String key, String title) {
        Button button = new Button(title);
        button.setId("nav-" + key);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add("nav-button");
        button.setOnAction(event -> run(() -> go(key)));
        navigation.put(key, button);
        side.getChildren().add(button);
    }


    // Sidebar page switcher
    private void go(String key) {
        if (!navigation.containsKey(key)) {
            throw new IllegalStateException("This page is unavailable for your account");
        }

        currentPage = key;
        activeTable = null;

        for (Button b : navigation.values()) {
            b.getStyleClass().remove("nav-selected");
        }

        navigation.get(key).getStyleClass().add("nav-selected");
        page.getChildren().clear();

        switch (key) {
            case "overview":
                overview();
                break;

            case "departments":
                departments();
                break;

            case "rooms":
                rooms();
                break;

            case "staff":
                staff();
                break;

            case "requests":
                requests();
                break;

            case "patients":
                patients();
                break;

            case "appointments":
                appointments();
                break;

            case "admissions":
                admissions();
                break;

            case "assignments":
                assignments();
                break;

            case "bills":
                bills();
                break;

            case "records":
                records();
                break;

            case "doctors":
                doctors();
                break;

            case "medicines":
                medicines();
                break;

            case "profile":
                profile();
                break;

            default:
                throw new IllegalArgumentException("Unknown page");
        }

        // Table filter restoration after refresh
        if (activeTable != null && key.equals(savedSearchPage) && !savedSearchText.isEmpty()) {
            activeTable.setSearchText(savedSearchText);
        }
    }


    private void heading(String title, String subtitle) {
        page.getChildren().add(new VBox(3, label(title, "title"), label(subtitle, "muted")));
    }


    // Save, log, and page refresh helper
    private void save(String text) throws IOException {
        if (activeTable != null) {
            savedSearchPage = currentPage;
            savedSearchText = activeTable.getSearchText();
        } else {
            savedSearchPage = null;
            savedSearchText = "";
        }

        file.save(hospital);
        file.appendLog(text);
        status.setText(text);
        status.getStyleClass().setAll("label", "success-text");
        go(currentPage);
    }


    private VBox metric(String name, String value, String extra) {
        VBox box = new VBox(4, label(name, "muted"), label(value, "metric-value"), label(extra, "muted"));
        box.getStyleClass().add("metric");
        box.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(box, Priority.ALWAYS);

        return box;
    }


    private String money(double amount) {
        return "BDT " + Checks.formatMoney(amount);
    }


    private String date(LocalDateTime value) {
        if (value == null) {
            return "-";
        }

        return value.format(TIME);
    }


    // Overview page

    private void overview() {
        heading("Overview", "Welcome, " + current.getName());
        HBox cards = new HBox(12);

        if (isDesk()) {
            ArrayList<Room> all = allRooms();
            int capacity = 0;
            int occupied = 0;
            for (int i = 0; i < all.size(); i++) {
                capacity += all.get(i).getCapacity();
                occupied += all.get(i).getActiveAdmissions().size();
            }

            double due = 0.0;
            ArrayList<Bill> allBills = hospital.getBills();
            for (int i = 0; i < allBills.size(); i++) {
                due += allBills.get(i).calculateDueAmount();
            }

            cards.getChildren().addAll(
                    metric("Patients", String.valueOf(hospital.getPatients().size()), "Registered"),
                    metric("Staff", String.valueOf(hospital.getStaffMembers().size()), "All roles"),
                    metric("Occupied beds", occupied + " / " + capacity, "Free: " + service.freeBeds()),
                    metric("Outstanding", money(due), "Unpaid balance"));
        } else if (current instanceof Patient) {
            Patient patient = (Patient) current;
            double due = 0.0;
            ArrayList<Bill> myBills = visibleBills();
            for (int i = 0; i < myBills.size(); i++) {
                due += myBills.get(i).calculateDueAmount();
            }

            cards.getChildren().addAll(
                    metric("Upcoming visits", String.valueOf(countUpcoming(visibleAppointments())), "Scheduled"),
                    metric("Admission", patient.isAdmitted() ? "Admitted" : "Outpatient", "Status"),
                    metric("Balance", money(due), "Outstanding"));
        } else {
            cards.getChildren().addAll(
                    metric("Patients", String.valueOf(clinicalPatients().size()), "Linked"),
                    metric("Admissions", String.valueOf(countActiveAdmissions(visibleAdmissions())), "Active"));
            if (current instanceof Doctor) {
                cards.getChildren().add(metric("Upcoming visits",
                        String.valueOf(countUpcoming(visibleAppointments())), "Scheduled"));
            }
        }

        page.getChildren().add(cards);

        // Admin report and activity log buttons
        if (isAdmin()) {
            HBox adminTools = new HBox(8,
                    action("Export summary (.txt)", "export-summary",
                            () -> exportText(service.reportText(), false), false),
                    action("View activity log", "view-log", () -> showLogDialog(), false));
            page.getChildren().add(adminTools);
        }

        // Upcoming appointments preview table
        if (isDesk() || current instanceof Doctor || current instanceof Patient) {
            ArrayList<Appointment> allVisits = visibleAppointments();
            ArrayList<Appointment> upcoming = new ArrayList<Appointment>();
            for (int i = 0; i < allVisits.size(); i++) {
                if (allVisits.get(i).isUpcoming()) {
                    upcoming.add(allVisits.get(i));
                }
            }

            upcoming.sort(Comparator.comparing(a -> a.getStart()));
            if (upcoming.size() > 6) {
                upcoming = new ArrayList<Appointment>(upcoming.subList(0, 6));
            }

            TablePage<Appointment> table = appointmentTable(upcoming);
            table.table.setPrefHeight(240);
            table.table.setMinHeight(180);
            page.getChildren().addAll(label("Upcoming appointments", "section-title"), table.view);
        }
    }


    private void showLogDialog() {
        try {
            int[] stats = file.readStats();
            String text = "Binary stats (stats.bin): Patients=" + stats[0]
                    + ", Staff=" + stats[1] + ", Departments=" + stats[2] + ", Bills=" + stats[3]
                    + "\n\nActivity log (activity.log):\n" + file.readLog();
            detail("Activity log & stats", text);
        } catch (IOException e) {
            alert(Alert.AlertType.ERROR, "Unable to read log", message(e));
        }
    }


    // Lookup and counting helpers

    private int countUpcoming(ArrayList<Appointment> list) {
        int count = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).isUpcoming()) {
                count++;
            }
        }

        return count;
    }


    private int countActiveAdmissions(ArrayList<Admission> list) {
        int count = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).isActive()) {
                count++;
            }
        }

        return count;
    }


    private ArrayList<Room> allRooms() {
        ArrayList<Room> result = new ArrayList<Room>();
        ArrayList<Department> departments = hospital.getDepartments();
        for (int i = 0; i < departments.size(); i++) {
            result.addAll(departments.get(i).getRooms());
        }

        return result;
    }


    private String departmentName(Staff staff) {
        if (staff.getDepartment() == null) {
            return "Unassigned";
        }

        return staff.getDepartment().getName();
    }


    private String departmentOf(Room room) {
        ArrayList<Department> departments = hospital.getDepartments();
        for (int i = 0; i < departments.size(); i++) {
            if (departments.get(i).findRoom(room.getID()) == room) {
                return departments.get(i).getName();
            }
        }

        return "Unassigned";
    }


    private String personName(Person p) {
        return p.getID() + " - " + p.getName();
    }


    private ArrayList<Appointment> visibleAppointments() {
        if (current instanceof Patient) {
            return ((Patient) current).getAppointments();
        }

        if (current instanceof Doctor) {
            return ((Doctor) current).getAppointments();
        }

        if (isDesk()) {
            ArrayList<Appointment> result = new ArrayList<Appointment>();
            ArrayList<Patient> patients = hospital.getPatients();
            for (int i = 0; i < patients.size(); i++) {
                result.addAll(patients.get(i).getAppointments());
            }

            return result;
        }

        return new ArrayList<Appointment>();
    }


    private ArrayList<Admission> visibleAdmissions() {
        if (current instanceof Patient) {
            return ((Patient) current).getAdmissionHistory();
        }

        ArrayList<Admission> all = new ArrayList<Admission>();
        ArrayList<Patient> patients = hospital.getPatients();
        for (int i = 0; i < patients.size(); i++) {
            all.addAll(patients.get(i).getAdmissionHistory());
        }

        if (isDesk()) {
            return all;
        }

        ArrayList<Admission> result = new ArrayList<Admission>();
        if (current instanceof Doctor) {
            Doctor d = (Doctor) current;
            for (int i = 0; i < all.size(); i++) {
                if (all.get(i).getDoctor() == d) {
                    result.add(all.get(i));
                }
            }

            return result;
        }

        if (current instanceof Nurse) {
            Nurse nurse = (Nurse) current;
            ArrayList<Patient> assigned = nurse.getAssignedPatients();
            for (int i = 0; i < all.size(); i++) {
                Admission stay = all.get(i);
                if (stay.isActive() && assigned.contains(stay.getPatient())) {
                    result.add(stay);
                }
            }

            return result;
        }

        return result;
    }


    private ArrayList<Bill> visibleBills() {
        if (isDesk()) {
            return hospital.getBills();
        }

        if (current instanceof Patient) {
            return service.billsFor((Patient) current);
        }

        return new ArrayList<Bill>();
    }


    private ArrayList<Patient> clinicalPatients() {
        if (current instanceof Nurse) {
            return ((Nurse) current).getAssignedPatients();
        }

        if (current instanceof Patient) {
            ArrayList<Patient> list = new ArrayList<Patient>();
            list.add((Patient) current);
            return list;
        }

        if (current instanceof Doctor) {
            return service.patientsFor((Doctor) current);
        }

        return new ArrayList<Patient>();
    }


    // Order medicines page (patients)

    private void medicines() {
        heading("Order medicines", "Select a medicine and choose quantity. A bill is created automatically.");
        TablePage<HospitalService.MedicineItem> table = new TablePage<HospitalService.MedicineItem>(
                "medicines", service.availableMedicines(), "Search medicine name");
        activeTable = table;

        table.column("Medicine", m -> m.getName())
                .column("Unit price", m -> money(m.getPrice()));

        table.add(action("Order medicine", "order-medicine",
                () -> orderMedicineDialog(table.selected()), true));

        page.getChildren().add(table.view);
    }


    private void orderMedicineDialog(HospitalService.MedicineItem item) throws IOException {
        if (!(current instanceof Patient)) {
            throw new IllegalStateException("Sign in as a patient/user to order medicines");
        }

        FormDialog form = form("Order " + item.getName());
        form.notice("Unit price: " + money(item.getPrice()));
        TextField qtyField = form.text("Quantity (1-100)", "medicine-qty", "1");

        form.show("Place order", () -> {
            int qty = number(qtyField, 1, 100);
            Bill bill = service.orderMedicine((Patient) current, item.getName(), qty, item.getPrice());
            save("Ordered " + qty + " x " + item.getName() + " - Bill " + money(bill.calculateTotal()));
        });
    }


    // Departments page

    private void departments() {
        heading("Departments", "Department IDs are generated automatically (D-01, D-02, ...).");
        TablePage<Department> table = new TablePage<Department>("departments", hospital.getDepartments(), "Search departments");
        activeTable = table;

        table.column("ID", d -> d.getID())
                .column("Name", d -> d.getName())
                .column("Head doctor", d -> {
                    Doctor head = d.getHead();
                    return head == null ? "Unassigned" : head.getName();
                })
                .column("Rooms", d -> String.valueOf(d.getRooms().size()))
                .column("Staff", d -> String.valueOf(hospital.getStaffIn(d).size()));

        table.add(
                action("Add department", "add-department", () -> addDepartment(), true),
                action("Assign head", "assign-head", () -> assignHead(table.selected()), false));

        page.getChildren().add(table.view);
    }


    private void addDepartment() throws IOException {
        FormDialog form = form("Add department");
        form.notice("Generated ID: " + hospital.nextDepartmentID());
        TextField name = form.text("Department name", "department-name", "");

        form.show(() -> {
            Department dep = new Department(hospital.nextDepartmentID(), required(name, "Department name"));
            hospital.addDepartment(dep);
            save("Department added (" + dep.getID() + ")");
        });
    }


    private void assignHead(Department department) throws IOException {
        ArrayList<Doctor> candidates = new ArrayList<Doctor>();
        ArrayList<Doctor> docs = service.activeDoctors();
        for (int i = 0; i < docs.size(); i++) {
            if (docs.get(i).getDepartment() == department) {
                candidates.add(docs.get(i));
            }
        }

        if (candidates.isEmpty()) {
            throw new IllegalStateException("No active doctors in this department");
        }

        FormDialog form = form("Assign department head");
        ComboBox<Doctor> doctor = form.choice("Doctor", "head-doctor", candidates, d -> personName(d));

        form.show(() -> {
            department.assignHead(selected(doctor, "a doctor"));
            save("Department head assigned");
        });
    }


    // Rooms page (custom room types and persistent bed map)

    private void rooms() {
        heading("Rooms", "Manage rooms, capacity, custom room types and bed availability.");
        TablePage<Room> table = new TablePage<Room>("rooms", allRooms(), "Search rooms");
        activeTable = table;

        table.column("ID", r -> r.getID())
                .column("Room", r -> r.getRoomNumber())
                .column("Department", r -> departmentOf(r))
                .column("Type", r -> r.getType())
                .column("Free beds", r -> r.getAvailableBeds() + "/" + r.getCapacity())
                .column("Daily rate", r -> money(r.getDailyCharge()))
                .column("Status", r -> roomStatus(r));

        table.add(action(showBedMap ? "Hide bed map" : "Bed map", "bed-map", () -> {
            showBedMap = !showBedMap;
            go("rooms");
        }, false));

        if (isAdmin()) {
            table.add(
                    action("Add room", "add-room", () -> addRoom(), true),
                    action("Edit room", "edit-room", () -> editRoom(table.selected()), false),
                    action("Add room type", "add-room-type", () -> promptAndAddRoomType(null), false),
                    action("Maintenance status", "room-maintenance", () -> toggleMaintenance(table.selected()), false));
        }

        if (showBedMap) {
            page.getChildren().add(buildBedMap());
        }

        page.getChildren().add(table.view);
    }


    // Simple room status label (reused by both the table and the bed map)
    private String roomStatus(Room room) {
        if (room.isUnderMaintenance()) {
            return "Maintenance";
        }

        if (room.isFull()) {
            return "Full";
        }

        return "Available";
    }


    // Tile background color matching each room status
    private String roomTileColor(Room room) {
        if (room.isUnderMaintenance()) {
            return "#e5e7eb";
        }

        if (room.isFull()) {
            return "#fee2e2";
        }

        return "#dcfce7";
    }


    /*
     * Visual bed map showing every room as a colored tile inside a FlowPane.
     * Gray = maintenance, red = full, green = beds available.
     */
    private FlowPane buildBedMap() {
        FlowPane map = new FlowPane(8, 8);
        ArrayList<Room> rooms = allRooms();

        for (int i = 0; i < rooms.size(); i++) {
            Room room = rooms.get(i);
            String state = roomStatus(room);
            Label tile = label(departmentOf(room) + " / " + room.getRoomNumber() + " (" + room.getType()
                    + ") - " + state + " " + room.getAvailableBeds() + "/" + room.getCapacity(), "bed-tile");
            tile.setStyle("-fx-background-color: " + roomTileColor(room) + ";");
            map.getChildren().add(tile);
        }

        if (map.getChildren().isEmpty()) {
            map.getChildren().add(label("No rooms registered", "muted"));
        }

        return map;
    }


    private String promptAndAddRoomType(ComboBox<String> targetCombo) throws IOException {
        TextInputDialog dialog = new TextInputDialog();
        dialog.initOwner(window());
        dialog.setTitle("Add room type");
        dialog.setHeaderText("Add a new room type");
        dialog.setContentText("Type name:");
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("hospital.css").toExternalForm());

        String result = dialog.showAndWait().orElse("");
        if (result.isBlank()) {
            return null;
        }

        String added = service.addRoomType(result);
        file.save(hospital);
        file.appendLog("Room type added: " + added);

        if (targetCombo != null) {
            targetCombo.getItems().add(added);
            targetCombo.setValue(added);
        } else {
            status.setText("Room type added: " + added);
            status.getStyleClass().setAll("label", "success-text");
        }

        return added;
    }


    private void addRoom() throws IOException {
        if (hospital.getDepartments().isEmpty()) {
            throw new IllegalStateException("Add a department first");
        }

        FormDialog form = form("Add room");
        ComboBox<Department> department = form.choice("Department", "room-department",
                hospital.getDepartments(), d -> d.getName());
        TextField id = form.text("Room ID", "room-id", hospital.nextRoomID());
        TextField number = form.text("Room number", "room-number", "");

        ComboBox<String> type = form.createCombo(hospital.getRoomTypes(), "Select room type", s -> s);
        Button addTypeBtn = new Button("+ Add type");
        addTypeBtn.setId("inline-add-room-type");
        addTypeBtn.setOnAction(e -> run(() -> promptAndAddRoomType(type)));
        form.addRowWithButton("Room type", type, "room-type", addTypeBtn);

        TextField beds = form.text("Bed capacity", "room-beds", "1");
        TextField rate = form.text("Daily rate (BDT)", "room-rate", "0");

        form.show(() -> {
            String key = required(id, "Room ID");
            ArrayList<Room> existing = allRooms();
            for (int i = 0; i < existing.size(); i++) {
                if (existing.get(i).getID().equalsIgnoreCase(key)) {
                    throw new IllegalArgumentException("Room ID already exists");
                }
            }

            Department target = selected(department, "a department");
            Room room = new Room(key, required(number, "Room number"), number(beds, 1, 1000), amount(rate));
            room.setType(selected(type, "a room type"));
            target.addRoom(room);
            save("Room added (" + key + ")");
        });
    }


    private void editRoom(Room room) throws IOException {
        FormDialog form = form("Edit room " + room.getRoomNumber());
        TextField rate = form.text("Daily rate (BDT)", "room-rate", Checks.formatMoney(room.getDailyCharge()));

        ComboBox<String> type = form.createCombo(hospital.getRoomTypes(), "Select room type", s -> s);
        type.setValue(room.getType());
        Button addTypeBtn = new Button("+ Add type");
        addTypeBtn.setId("inline-add-room-type");
        addTypeBtn.setOnAction(e -> run(() -> promptAndAddRoomType(type)));
        form.addRowWithButton("Room type", type, "room-type", addTypeBtn);

        form.show(() -> {
            double value = amount(rate);
            String chosen = selected(type, "a room type");
            if (!chosen.equalsIgnoreCase(room.getType())) {
                room.setType(chosen);
            }

            room.setDailyCharge(value);
            save("Room updated");
        });
    }


    private void toggleMaintenance(Room room) throws IOException {
        String title = room.isUnderMaintenance() ? "Make room available" : "Mark room under maintenance";
        if (confirm(title, "Change maintenance status for room " + room.getRoomNumber() + "?")) {
            room.setUnderMaintenance(!room.isUnderMaintenance());
            save("Room status changed");
        }
    }


    // Staff page

    private void staff() {
        heading("Staff", "Register staff and manage employment information.");
        TablePage<Staff> table = new TablePage<Staff>("staff", hospital.getStaffMembers(), "Search ID, name or role");
        activeTable = table;

        table.column("ID", s -> s.getID())
                .column("Name", s -> s.getName())
                .column("Role", s -> s.getRole())
                .column("Department", s -> departmentName(s))
                .column("Status", s -> s.getStatus().name())
                .column("Shift", s -> s.getShift())
                .column("Salary", s -> money(s.getSalary()));

        table.add(
                action("Add doctor", "add-doctor", () -> registerStaff("Doctor"), true),
                action("Add nurse", "add-nurse", () -> registerStaff("Nurse"), true),
                action("Add receptionist", "add-receptionist", () -> registerStaff("Receptionist"), true),
                action("View staff", "view-staff", () -> staffDetails(table.selected()), false),
                action("Edit staff", "edit-staff", () -> editStaff(table.selected()), false),
                action("Employment status", "staff-status", () -> staffStatus(table.selected()), false),
                action("Reset password", "staff-reset-password", () -> resetPassword(table.selected()), false));

        page.getChildren().add(table.view);
    }


    private void staffDetails(Staff staff) {
        StringBuilder info = new StringBuilder();
        info.append("User ID: ").append(staff.getID()).append("\n");
        info.append("Name: ").append(staff.getName()).append("\n");
        info.append("Role: ").append(staff.getRole()).append("\n");
        info.append("Phone: ").append(staff.getPhoneNumber().isBlank() ? "Not provided" : staff.getPhoneNumber()).append("\n");
        info.append("Email: ").append(staff.getEmail().isBlank() ? "Not provided" : staff.getEmail()).append("\n");
        info.append("Address: ").append(staff.getAddress().isBlank() ? "Not provided" : staff.getAddress()).append("\n");
        info.append("Joined: ").append(staff.getJoiningDate()).append("\n");

        if (!(staff instanceof Administrator)) {
            info.append("Department: ").append(departmentName(staff)).append("\n");
            info.append("Shift: ").append(staff.getShift()).append("\n");
            info.append("Status: ").append(staff.getStatus().name()).append("\n");
            info.append("Salary: ").append(money(staff.getSalary())).append("\n");
        }

        if (staff instanceof Doctor) {
            Doctor d = (Doctor) staff;
            info.append("Specialization: ").append(d.getSpecialization()).append("\n");
            info.append("Consultation fee: ").append(money(d.getConsultationFee())).append("\n");
        } else if (staff instanceof Nurse) {
            Nurse n = (Nurse) staff;
            info.append("Qualification: ").append(n.getQualification()).append("\n");
            info.append("Registration number: ").append(n.getRegistrationNumber()).append("\n");
            info.append("Assigned patients: ").append(n.getPatientCount()).append("\n");
        } else if (staff instanceof Receptionist) {
            Receptionist r = (Receptionist) staff;
            info.append("Desk number: ").append(r.getDeskNumber()).append("\n");
        }

        detail("Staff " + staff.getID(), info.toString());
    }


    private ContactFields contactForm(FormDialog form, Person existing) {
        return new ContactFields(
                form.text("Phone", "phone", existing == null ? "" : existing.getPhoneNumber()),
                form.text("Address", "address", existing == null ? "" : existing.getAddress()),
                form.text("Email", "email", existing == null ? "" : existing.getEmail()));
    }


    private ContactValues readContactValues(ContactFields contact, Person existing) {
        String phone = Person.checkedPhone(contact.phone.getText());
        String address = required(contact.address, "Address");
        String email = Person.checkedEmail(contact.email.getText());

        if (existing != null && hospital.isEmailTakenByOther(existing, email)) {
            throw new IllegalArgumentException("This email is already registered to another account.");
        }

        if (existing instanceof Staff && hospital.isStaffPhoneTakenByOther(existing, phone)) {
            throw new IllegalArgumentException("This phone number is already registered to another staff account.");
        }

        return new ContactValues(phone, address, email);
    }


    private void applyContactValues(Person person, ContactValues values) {
        person.setPhoneNumber(values.phone);
        person.setAddress(values.address);
        person.setEmail(values.email);
    }


    private void register(Person person, PasswordField password, PasswordField repeat) throws HospitalException {
        char[] pass = confirmed(password, repeat);
        try {
            auth.register(person, pass);
        } finally {
            Arrays.fill(pass, '\0');
        }
    }


    private void registerStaff(String role) throws IOException {
        if (hospital.getDepartments().isEmpty()) {
            throw new IllegalStateException("Add a department first");
        }

        FormDialog form = form("Register " + role.toLowerCase());
        TextField name = form.text("Full name", "staff-name", "");
        String detail1Label = role.equals("Doctor") ? "Specialization"
                : (role.equals("Nurse") ? "Qualification" : "Desk number");
        TextField detail1 = form.text(detail1Label, "staff-detail", "");

        TextField detail2 = null;
        if (role.equals("Doctor")) {
            detail2 = form.text("Consultation fee (BDT)", "doctor-fee", "0");
        } else if (role.equals("Nurse")) {
            detail2 = form.text("Registration number", "nurse-registration", "");
        }

        final TextField secondDetail = detail2;

        ComboBox<Department> department = form.choice("Department", "staff-department",
                hospital.getDepartments(), d -> d.getName());
        TextField shift = form.text("Shift", "staff-shift", "Day");
        TextField salary = form.text("Salary (BDT)", "staff-salary", "0");
        ContactFields contact = contactForm(form, null);
        PasswordField password = form.password("Password (8+ characters)", "new-password");
        PasswordField repeat = form.password("Confirm password", "repeat-password");

        form.show(() -> {
            String fullName = required(name, "Name");
            Staff staff;
            if (role.equals("Doctor")) {
                staff = new Doctor(hospital.nextID(Doctor.class), fullName,
                        required(detail1, "Specialization"), amount(secondDetail));
            } else if (role.equals("Nurse")) {
                staff = new Nurse(hospital.nextID(Nurse.class), fullName,
                        required(detail1, "Qualification"), required(secondDetail, "Registration number"));
            } else {
                staff = new Receptionist(hospital.nextID(Receptionist.class), fullName,
                        required(detail1, "Desk number"));
            }

            staff.setDepartment(selected(department, "a department"));
            staff.setShift(required(shift, "Shift"));
            staff.updateSalary(amount(salary));
            applyContactValues(staff, readContactValues(contact, null));
            register(staff, password, repeat);
            save("Registered " + staff.getName() + " (ID " + staff.getID() + ")");
        });
    }


    private void editStaff(Staff staff) throws IOException {
        if (staff instanceof Administrator) {
            throw new IllegalArgumentException("Use My profile to update your administrator account");
        }

        FormDialog form = form("Edit staff " + staff.getName());
        TextField name = form.text("Name", "staff-name", staff.getName());
        ComboBox<Department> department = form.choice("Department", "staff-department",
                hospital.getDepartments(), d -> d.getName());
        department.setValue(staff.getDepartment());
        TextField shift = form.text("Shift", "staff-shift", staff.getShift());
        TextField salary = form.text("Salary (BDT)", "staff-salary", Checks.formatMoney(staff.getSalary()));

        TextField detail = null;
        TextField fee = null;
        if (staff instanceof Doctor) {
            Doctor d = (Doctor) staff;
            detail = form.text("Specialization", "staff-detail", d.getSpecialization());
            fee = form.text("Consultation fee (BDT)", "doctor-fee", Checks.formatMoney(d.getConsultationFee()));
        } else if (staff instanceof Nurse) {
            Nurse n = (Nurse) staff;
            detail = form.text("Qualification", "staff-detail", n.getQualification());
        } else if (staff instanceof Receptionist) {
            Receptionist r = (Receptionist) staff;
            detail = form.text("Desk number", "staff-detail", r.getDeskNumber());
        }

        final TextField detailField = detail;
        final TextField feeField = fee;
        ContactFields contact = contactForm(form, staff);

        form.show(() -> {
            String fullName = required(name, "Name");
            Department dep = selected(department, "a department");
            String shiftName = required(shift, "Shift");
            double pay = amount(salary);
            ContactValues values = readContactValues(contact, staff);
            String details = detailField == null ? null : required(detailField, "Details");
            double consultation = feeField == null ? 0.0 : amount(feeField);

            staff.setName(fullName);
            staff.setDepartment(dep);
            staff.setShift(shiftName);
            staff.updateSalary(pay);
            applyContactValues(staff, values);

            if (staff instanceof Doctor) {
                Doctor doctor = (Doctor) staff;
                doctor.setSpecialization(details);
                doctor.setConsultationFee(consultation);
            } else if (staff instanceof Nurse) {
                ((Nurse) staff).setQualification(details);
            } else if (staff instanceof Receptionist) {
                ((Receptionist) staff).setDeskNumber(details);
            }

            save("Staff details updated");
        });
    }


    private void staffStatus(Staff staff) throws IOException {
        if (staff == current || staff.getID().equals("40001")) {
            throw new IllegalArgumentException("Your account and the founding administrator must stay active");
        }

        FormDialog form = form("Employment status");
        ComboBox<EmploymentStatus> choice = form.choices("Status", "employment-status", EmploymentStatus.values());
        choice.setValue(staff.getStatus());

        form.show(() -> {
            service.changeStaffStatus(staff, selected(choice, "employment status"));
            save("Employment status updated");
        });
    }


    private void resetPassword(Person person) throws IOException {
        if (!isAdmin() || person == current) {
            throw new IllegalArgumentException("Use My profile to change your own password");
        }

        FormDialog form = form("Reset password for " + person.getName());
        form.notice("Verify the account holder in person before resetting their password.");
        PasswordField proof = form.password("Your admin password", "admin-proof");
        PasswordField password = form.password("New password", "new-password");
        PasswordField repeat = form.password("Confirm password", "repeat-password");

        form.show(() -> {
            char[] value = confirmed(password, repeat);
            char[] adminProof = proof.getText().toCharArray();
            try {
                auth.resetOther(person.getID(), adminProof, value);
            } finally {
                Arrays.fill(value, '\0');
                Arrays.fill(adminProof, '\0');
            }

            save("Password reset for " + person.getID());
        });
    }


    // Patients page

    private TablePage<Patient> patientTable(String id, List<Patient> patients) {
        return new TablePage<Patient>(id, patients, "Search ID, name, phone or blood")
                .column("Patient/User ID", p -> p.getID())
                .column("Name", p -> p.getName())
                .column("Age", p -> p.getAge() < 0 ? "Unknown" : Integer.toString(p.getAge()))
                .column("Blood group", p -> p.getBloodGroup())
                .column("Phone", p -> p.getPhoneNumber())
                .column("Status", p -> p.isAdmitted() ? "Admitted" : "Outpatient");
    }


    private void patients() {
        heading("Patients", "Patient/User IDs start at 50000. Filter by blood group or search.");
        TablePage<Patient> table = patientTable("patients", hospital.getPatients());
        activeTable = table;

        // Blood group filter dropdown
        ComboBox<String> bloodFilter = new ComboBox<String>();
        bloodFilter.setId("patients-blood-filter");
        bloodFilter.getItems().add("All blood groups");
        for (int i = 0; i < Patient.BLOOD_GROUPS.length; i++) {
            bloodFilter.getItems().add(Patient.BLOOD_GROUPS[i]);
        }

        bloodFilter.setValue(savedBloodFilter);
        bloodFilter.setOnAction(e -> {
            String chosen = bloodFilter.getValue() == null ? "All blood groups" : bloodFilter.getValue();
            savedBloodFilter = chosen;
            table.setExtraFilter(p -> chosen.equals("All blood groups") || p.getBloodGroup().equalsIgnoreCase(chosen));
        });
        table.addFilterControl(bloodFilter);
        table.setExtraFilter(p -> savedBloodFilter.equals("All blood groups")
                || p.getBloodGroup().equalsIgnoreCase(savedBloodFilter));

        table.add(
                action("Register patient", "add-patient", () -> registerPatient(), true),
                action("View patient", "view-patient", () -> patientDetails(table.selected()), false),
                action("Update patient", "edit-patient", () -> editPatient(table.selected()), false),
                action("Add/remove waiting", "toggle-wait", () -> {
                    service.toggleWaiting(table.selected());
                    detail("Waiting list (cleared at exit)", service.waitingList());
                }, false),
                action("Waiting list", "show-wait",
                        () -> detail("Waiting list (cleared at exit)", service.waitingList()), false));

        if (isAdmin()) {
            table.add(action("Reset password", "patient-reset-password",
                    () -> resetPassword(table.selected()), false));
        }

        page.getChildren().add(table.view);
    }


    private List<String> bloodGroups() {
        return Arrays.asList(Patient.BLOOD_GROUPS);
    }


    private void registerPatient() throws IOException {
        FormDialog form = form("Register patient / user");
        String nextId = hospital.nextID(Patient.class);
        form.notice("Assigned Patient/User ID: " + nextId);

        TextField name = form.text("Full name", "patient-name", "");
        TextField birth = form.text("Birth date (yyyy-MM-dd)", "patient-birth", "");
        ComboBox<String> group = form.choice("Blood group", "patient-blood", bloodGroups(), s -> s);
        TextField emergency = form.text("Emergency contact", "patient-emergency", "");
        ContactFields contact = contactForm(form, null);
        PasswordField password = form.password("Password (8+ characters)", "new-password");
        PasswordField repeat = form.password("Confirm password", "repeat-password");

        form.show(() -> {
            Patient patient = new Patient(hospital.nextID(Patient.class),
                    required(name, "Patient name"), required(emergency, "Emergency contact"));
            patient.setDateOfBirth(LocalDate.parse(required(birth, "Birth date")));
            patient.setBloodGroup(selected(group, "a blood group"));
            applyContactValues(patient, readContactValues(contact, null));
            register(patient, password, repeat);

            if (current == null) {
                file.save(hospital);
                file.appendLog("Patient self-registered: " + patient.getID());
                openSignInPopup(patient.getID(), "Registered. Your Patient/User ID is " + patient.getID());
            } else {
                save("Registered " + patient.getName() + " (Patient/User ID " + patient.getID() + ")");
            }
        });
    }


    private void editPatient(Patient patient) throws IOException {
        FormDialog form = form("Edit patient");
        TextField name = form.text("Full name", "patient-name", patient.getName());
        String initialDob = patient.getDateOfBirth() == null ? "" : patient.getDateOfBirth().toString();
        TextField birth = form.text("Birth date (yyyy-MM-dd)", "patient-birth", initialDob);
        ComboBox<String> group = form.choice("Blood group", "patient-blood", bloodGroups(), s -> s);
        group.setValue(patient.getBloodGroup());
        TextField emergency = form.text("Emergency contact", "patient-emergency", patient.getEmergencyContact());
        ContactFields contact = contactForm(form, patient);

        form.show(() -> {
            String fullName = required(name, "Name");
            LocalDate date = LocalDate.parse(required(birth, "Birth date"));
            if (date.isAfter(LocalDate.now()) || date.getYear() < 1900) {
                throw new IllegalArgumentException("Enter a valid birth date (1900 to today)");
            }

            String blood = selected(group, "blood group");
            String ec = required(emergency, "Emergency contact");
            ContactValues values = readContactValues(contact, patient);

            // Apply changes only after every field passes validation
            patient.setName(fullName);
            patient.setDateOfBirth(date);
            patient.setBloodGroup(blood);
            patient.updateEmergencyContact(ec);
            applyContactValues(patient, values);
            save("Patient details updated");
        });
    }


    private void patientDetails(Patient patient) {
        detail("Patient/User " + patient.getID(),
                patient.getName()
                        + "\nDate of birth: " + patient.getDateOfBirth()
                        + "\nBlood group: " + patient.getBloodGroup()
                        + "\nPhone: " + patient.getPhoneNumber()
                        + "\nEmail: " + patient.getEmail()
                        + "\nAddress: " + patient.getAddress()
                        + "\nEmergency: " + patient.getEmergencyContact()
                        + "\nStatus: " + (patient.isAdmitted() ? "Admitted" : "Outpatient"));
    }


    // Doctors page

    private void doctors() {
        heading("Doctors", "Browse available doctors and consultation fees.");
        TablePage<Doctor> table = new TablePage<Doctor>("doctors", service.activeDoctors(), "Search doctors");
        activeTable = table;

        table.column("ID", d -> d.getID())
                .column("Name", d -> d.getName())
                .column("Specialization", d -> d.getSpecialization())
                .column("Department", d -> departmentName(d))
                .column("Fee", d -> money(d.getConsultationFee()));

        if (current instanceof Patient) {
            Patient patient = (Patient) current;
            table.add(action("Book appointment", "book-doctor",
                    () -> bookAppointment(patient, table.selected()), true));
        }

        page.getChildren().add(table.view);
    }


    // Appointments page

    private TablePage<Appointment> appointmentTable(List<Appointment> visits) {
        return new TablePage<Appointment>("appointments", visits, "Search patient, doctor or date")
                .column("Date & time", a -> date(a.getStart()))
                .column("Patient", a -> a.getPatient().getName())
                .column("Doctor", a -> a.getDoctor().getName())
                .column("Duration", a -> a.getDurationMinutes() + " min")
                .column("Status", a -> a.getStatus().name())
                .column("Reason", a -> a.getReason());
    }


    private void appointments() {
        heading("Appointments", isDesk() ? "Book and manage patient visits." : "View your appointments and status.");
        ArrayList<Appointment> visits = new ArrayList<Appointment>(visibleAppointments());
        visits.sort(Comparator.comparing(a -> a.getStart()));

        TablePage<Appointment> table = appointmentTable(visits);
        activeTable = table;

        if (isDesk() || current instanceof Patient) {
            Patient fixedPatient = current instanceof Patient ? (Patient) current : null;
            table.add(
                    action("Book appointment", "book-appointment", () -> bookAppointment(fixedPatient, null), true),
                    action("Reschedule", "reschedule-appointment", () -> reschedule(table.selected()), false),
                    action("Cancel appointment", "cancel-appointment", () -> cancelAppointment(table.selected()), false));
        }

        if (current instanceof Doctor) {
            table.add(action("Complete appointment", "complete-appointment",
                    () -> completeAppointment(table.selected()), true));
        }

        table.add(action("View details", "appointment-details", () -> {
            Appointment a = table.selected();
            detail("Appointment", "ID: " + a.getID()
                    + "\nPatient/User: " + personName(a.getPatient())
                    + "\nDoctor: " + personName(a.getDoctor())
                    + "\nDate: " + date(a.getStart())
                    + "\nDuration: " + a.getDurationMinutes() + " minutes"
                    + "\nReason: " + a.getReason()
                    + "\nStatus: " + a.getStatus());
        }, false));

        page.getChildren().add(table.view);
    }


    private void bookAppointment(Patient fixedPatient, Doctor fixedDoctor) throws IOException {
        if (service.activeDoctors().isEmpty()) {
            throw new IllegalStateException("Register an active doctor first");
        }

        if (hospital.getPatients().isEmpty()) {
            throw new IllegalStateException("Register a patient first");
        }

        FormDialog form = form("Book appointment");
        ComboBox<Patient> patient = fixedPatient == null
                ? form.choice("Patient/User", "appointment-patient", hospital.getPatients(), p -> personName(p))
                : null;
        ComboBox<Doctor> doctor = fixedDoctor == null
                ? form.choice("Doctor", "appointment-doctor", service.activeDoctors(),
                d -> personName(d) + " - " + d.getSpecialization())
                : null;
        TextField start = form.text("Date and time (yyyy-MM-dd HH:mm)", "appointment-time",
                LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).format(TIME));
        TextField duration = form.text("Duration (minutes)", "appointment-duration", "30");
        TextArea reason = form.notes("Reason for visit", "appointment-reason", "");
        TextField day = form.text("Find times (yyyy-MM-dd)", "slot-date", start.getText().substring(0, 10));
        VBox options = form.options();

        /*
         * Available 30-minute time slot finder (09:00 to 17:00).
         * Loops from minute 540 (09:00) to minute 1020 (17:00) in 30-minute steps,
         * checks doctor availability for each slot, and shows clickable time buttons.
         */
        form.button("Find open times", "slot-find", () -> run(() -> {
            options.getChildren().clear();
            Doctor chosen = fixedDoctor == null ? selected(doctor, "a doctor") : fixedDoctor;
            int minutes = number(duration, 5, 240);
            String dateText = required(day, "Date");
            options.getChildren().add(label("Doctor availability (09:00-17:00)", "muted"));

            int startMinute = 9 * 60;
            int endMinute = 17 * 60;
            HBox times = new HBox(6);

            for (int totalMinutes = startMinute; totalMinutes + minutes <= endMinute; totalMinutes += 30) {
                int hourValue = totalMinutes / 60;
                int minuteValue = totalMinutes % 60;

                String hourText = String.valueOf(hourValue);
                if (hourValue < 10) {
                    hourText = "0" + hourText;
                }

                String minuteText = String.valueOf(minuteValue);
                if (minuteValue < 10) {
                    minuteText = "0" + minuteText;
                }

                String labelTime = hourText + ":" + minuteText;
                String candidate = dateText + " " + labelTime;

                LocalDateTime slot;
                try {
                    slot = parseTime(candidate);
                } catch (DateTimeException e) {
                    throw new IllegalArgumentException("Enter a real date as yyyy-MM-dd");
                }

                if (chosen.isAvailable(slot, minutes)) {
                    if (times.getChildren().size() == 4) {
                        options.getChildren().add(times);
                        times = new HBox(6);
                    }

                    Button pick = new Button(labelTime);
                    pick.setOnAction(event -> {
                        start.setText(candidate);
                        options.getChildren().clear();
                    });
                    times.getChildren().add(pick);
                }
            }

            if (times.getChildren().isEmpty()) {
                times.getChildren().add(label("No open times in this window", "muted"));
            }

            options.getChildren().add(times);
        }));

        form.show(() -> {
            Patient p = fixedPatient == null ? selected(patient, "a patient") : fixedPatient;
            Doctor d = fixedDoctor == null ? selected(doctor, "a doctor") : fixedDoctor;
            service.bookAppointment(p, d, time(start), number(duration, 5, 240), required(reason, "Reason"));
            save("Appointment booked");
        });
    }


    private void checkPatientAppointment(Appointment appointment) {
        if (current instanceof Patient && !appointment.isUpcoming()) {
            throw new IllegalStateException("Only upcoming appointments may be changed");
        }
    }


    private void reschedule(Appointment appointment) throws IOException {
        if (appointment.getStatus() != Appointment.Status.SCHEDULED) {
            throw new IllegalStateException("Appointment already closed");
        }

        checkPatientAppointment(appointment);

        FormDialog form = form("Reschedule appointment");
        TextField start = form.text("New time (yyyy-MM-dd HH:mm)", "appointment-time", date(appointment.getStart()));
        form.show(() -> {
            service.reschedule(appointment, time(start));
            save("Appointment rescheduled");
        });
    }


    private void cancelAppointment(Appointment appointment) throws IOException {
        if (appointment.getStatus() != Appointment.Status.SCHEDULED) {
            throw new IllegalStateException("Appointment already closed");
        }

        checkPatientAppointment(appointment);

        if (confirm("Cancel appointment", "Cancel the appointment for " + appointment.getPatient().getName() + "?")) {
            service.cancel(appointment);
            save("Appointment cancelled");
        }
    }


    private void completeAppointment(Appointment appointment) throws Exception {
        if (appointment.getStatus() != Appointment.Status.SCHEDULED) {
            throw new IllegalStateException("Appointment already closed");
        }

        if (confirm("Complete appointment", "Complete this appointment and create the consultation bill?")) {
            Bill bill = service.completeAppointment(appointment);
            save("Appointment completed - Bill " + money(bill.calculateTotal()));
        }
    }


    // Admissions page

    private void admissions() {
        heading("Admissions", isDesk() ? "Manage patient stays and beds." : "View your linked admission history.");
        TablePage<Admission> table = new TablePage<Admission>("admissions", visibleAdmissions(), "Search patient or room");
        activeTable = table;

        table.column("Patient", a -> a.getPatient().getName())
                .column("Room", a -> a.getRoom().getRoomNumber())
                .column("Doctor", a -> a.getDoctor().getName())
                .column("Admitted", a -> date(a.getAdmissionDate()))
                .column("Discharged", a -> date(a.getDischargeDate()))
                .column("Status", a -> a.isActive() ? "Admitted" : "Discharged");

        if (isDesk()) {
            table.add(
                    action("Admit patient", "admit-patient", () -> admitPatient(), true),
                    action("Discharge & bill", "discharge-patient", () -> discharge(table.selected()), false),
                    action("Assign nurse", "admission-assign-nurse", () -> assignNurse(table.selected()), false));
        }

        table.add(action("View details", "admission-details", () -> {
            Admission a = table.selected();
            detail("Admission", "Patient/User: " + personName(a.getPatient())
                    + "\nDoctor: " + personName(a.getDoctor())
                    + "\nRoom: " + a.getRoom().getRoomNumber()
                    + "\nIn: " + date(a.getAdmissionDate())
                    + "\nOut: " + date(a.getDischargeDate())
                    + "\nRoom rate: " + money(a.getDailyRoomRate())
                    + "\nStarted days: " + a.calculateStayDuration()
                    + "\nRoom charge: " + money(a.calculateRoomCharge()));
        }, false));

        page.getChildren().add(table.view);
    }


    private void admitPatient() throws IOException {
        if (hospital.getPatients().isEmpty()) {
            throw new IllegalStateException("Register a patient first");
        }

        if (service.freeBeds() == 0) {
            throw new IllegalStateException("No beds available");
        }

        ArrayList<Patient> outpatients = new ArrayList<Patient>();
        ArrayList<Patient> allPatients = hospital.getPatients();
        for (int i = 0; i < allPatients.size(); i++) {
            if (!allPatients.get(i).isAdmitted()) {
                outpatients.add(allPatients.get(i));
            }
        }

        if (outpatients.isEmpty()) {
            throw new IllegalStateException("All registered patients are already admitted");
        }

        if (service.activeDoctors().isEmpty()) {
            throw new IllegalStateException("Register an active doctor first");
        }

        ArrayList<Room> availableRooms = new ArrayList<Room>();
        ArrayList<Room> rooms = allRooms();
        for (int i = 0; i < rooms.size(); i++) {
            if (rooms.get(i).isAvailable()) {
                availableRooms.add(rooms.get(i));
            }
        }

        FormDialog form = form("Admit patient");
        ComboBox<Patient> patient = form.choice("Patient/User", "admit-patient-choice", outpatients, p -> personName(p));
        ComboBox<Doctor> doctor = form.choice("Doctor", "admit-doctor", service.activeDoctors(), d -> personName(d));
        ComboBox<Room> room = form.choice("Available room", "admit-room", availableRooms,
                r -> r.getRoomNumber() + " (" + r.getType() + ") - " + departmentOf(r) + " - " + r.getAvailableBeds() + " free");

        form.show(() -> {
            service.admitPatient(selected(patient, "a patient"), selected(doctor, "a doctor"), selected(room, "a room"));
            save("Patient admitted");
        });
    }


    private void discharge(Admission stay) throws IOException {
        if (!stay.isActive()) {
            throw new IllegalStateException("Patient has already been discharged");
        }

        FormDialog form = form("Discharge " + stay.getPatient().getName());
        TextField extra = form.text("Other charges (BDT)", "discharge-extras", "0");

        form.show(() -> {
            Bill bill = service.dischargeAndBill(stay, amount(extra));
            save("Patient discharged - Total bill " + money(bill.calculateTotal()));
        });
    }


    // Nurse assignments page

    private void assignments() {
        heading("Nurse assignments", "Assign active nurses to admitted patients.");
        ArrayList<AssignmentRow> entries = new ArrayList<AssignmentRow>();
        ArrayList<Nurse> nurses = hospital.getNurses();

        for (int i = 0; i < nurses.size(); i++) {
            Nurse nurse = nurses.get(i);
            ArrayList<Patient> assigned = nurse.getAssignedPatients();
            for (int j = 0; j < assigned.size(); j++) {
                entries.add(new AssignmentRow(nurse, assigned.get(j)));
            }
        }

        TablePage<AssignmentRow> table = new TablePage<AssignmentRow>("assignments", entries, "Search nurse or patient");
        activeTable = table;

        table.column("Nurse ID", a -> a.nurse.getID())
                .column("Nurse", a -> a.nurse.getName())
                .column("Patient/User ID", a -> a.patient.getID())
                .column("Patient", a -> a.patient.getName())
                .column("Department", a -> departmentName(a.nurse));

        table.add(
                action("Assign nurse", "assign-nurse", () -> assignNurse(null), true),
                action("Remove assignment", "remove-assignment", () -> {
                    AssignmentRow a = table.selected();
                    if (confirm("Remove assignment",
                            "Remove " + a.nurse.getName() + " from " + a.patient.getName() + "?")) {
                        service.removeAssignment(a.nurse, a.patient);
                        save("Assignment removed");
                    }
                }, false));

        page.getChildren().add(table.view);
    }


    private void assignNurse(Admission fixed) throws IOException {
        ArrayList<Admission> active = service.activeAdmissions();
        if (active.isEmpty()) {
            throw new IllegalStateException("Admit a patient first");
        }

        if (fixed != null && !fixed.isActive()) {
            throw new IllegalStateException("Patient is no longer admitted");
        }

        ArrayList<Nurse> nurses = service.activeNurses();
        if (nurses.isEmpty()) {
            throw new IllegalStateException("No active nurses available");
        }

        FormDialog form = form("Assign nurse");
        ComboBox<Admission> admission = fixed == null
                ? form.choice("Admitted patient", "assignment-patient", active,
                a -> personName(a.getPatient()) + " - Room " + a.getRoom().getRoomNumber())
                : null;
        ComboBox<Nurse> nurse = form.choice("Nurse", "assignment-nurse", nurses,
                n -> personName(n) + " (" + n.getPatientCount() + " assigned)");

        form.show(() -> {
            Admission stay = fixed == null ? selected(admission, "an admitted patient") : fixed;
            service.assignNurse(selected(nurse, "a nurse"), stay.getPatient());
            save("Nurse assigned");
        });
    }


    // Billing and payments page

    private void bills() {
        heading("Billing & payments", isDesk() ? "View bills, apply discounts and record payments." : "View your bills and payment history.");
        TablePage<Bill> table = new TablePage<Bill>("bills", visibleBills(), "Search bills or patients");
        activeTable = table;

        table.column("Bill ID", b -> b.getID())
                .column("Patient", b -> b.getPatient().getName())
                .column("Issued", b -> date(b.getIssuedAt()))
                .column("Total", b -> money(b.calculateTotal()))
                .column("Paid", b -> money(b.calculatePaidAmount()))
                .column("Due", b -> money(b.calculateDueAmount()))
                .column("Status", b -> b.statusLabel());

        table.add(
                action("View bill", "view-bill", () -> billDetails(table.selected()), false),
                action("Receipt (.txt)", "export-receipt", () -> exportText(receipt(table.selected()), true), false));

        if (isDesk()) {
            table.add(
                    action("Record payment", "record-payment", () -> recordPayment(table.selected()), true),
                    action("Apply discount", "apply-discount", () -> discount(table.selected()), false));
        }

        page.getChildren().add(table.view);
    }


    private void exportText(String content, boolean receipt) {
        try {
            String path = file.writeReport(content, receipt);
            file.appendLog((receipt ? "Receipt exported: " : "Summary exported: ") + path);
            status.setText("Saved " + path);
            status.getStyleClass().setAll("label", "success-text");
        } catch (IOException e) {
            alert(Alert.AlertType.ERROR, "Export failed", message(e));
        }
    }


    private String receipt(Bill bill) {
        StringBuilder value = new StringBuilder();
        value.append(hospital.getName()).append("\n");
        value.append("Bill ID: ").append(bill.getID()).append("\n");
        value.append("Patient/User: ").append(personName(bill.getPatient())).append("\n");
        value.append("Issued: ").append(date(bill.getIssuedAt())).append("\n");
        if (!bill.getDescription().isEmpty()) {
            value.append("Item: ").append(bill.getDescription()).append("\n");
        }

        value.append("\n");
        value.append("Consultation: ").append(money(bill.getConsultationCharge())).append("\n");
        value.append("Room: ").append(money(bill.getRoomCharge())).append("\n");
        value.append("Other / Medicine charges: ").append(money(bill.getOtherCharges())).append("\n");
        value.append("Discount: ").append(money(bill.getDiscount())).append("\n");
        value.append("Total: ").append(money(bill.calculateTotal())).append("\n");
        value.append("Paid: ").append(money(bill.calculatePaidAmount())).append("\n");
        value.append("Due: ").append(money(bill.calculateDueAmount())).append("\n");
        value.append("Status: ").append(bill.statusLabel()).append("\n\nPayments\n");

        ArrayList<Payment> payments = bill.getPayments();
        for (int i = 0; i < payments.size(); i++) {
            Payment payment = payments.get(i);
            value.append(date(payment.getPaymentDate())).append(" | ").append(payment.getMethod())
                    .append(" | ").append(money(payment.getAmount()))
                    .append("\nID: ").append(payment.getID()).append("\n");
        }

        return value.toString();
    }


    private void billDetails(Bill bill) {
        String details = receipt(bill);
        if (isDesk()) {
            details += "\nRecorded changes\n" + bill.changeHistory();
        }

        detail("Bill details", details);
    }


    private void recordPayment(Bill bill) throws IOException {
        if (bill.isFullyPaid()) {
            throw new IllegalStateException("This bill is already paid");
        }

        FormDialog form = form("Record payment");
        TextField amountField = form.text("Amount received (BDT)", "payment-amount",
                Checks.formatMoney(bill.calculateDueAmount()));
        ComboBox<Payment.Method> method = form.choices("Payment method", "payment-method", Payment.Method.values());

        form.show(() -> {
            Payment payment = new Payment(UUID.randomUUID().toString(), bill.getID(),
                    amount(amountField), selected(method, "a payment method"));
            service.pay(bill, payment);
            save("Payment recorded - Due " + money(bill.calculateDueAmount()));
        });
    }


    private void discount(Bill bill) throws IOException {
        if (bill.isFullyPaid() && !bill.getPayments().isEmpty()) {
            throw new IllegalStateException("Paid bills cannot be changed");
        }

        FormDialog form = form("Apply discount");
        TextField discountField = form.text("Total discount (BDT)", "bill-discount",
                Checks.formatMoney(bill.getDiscount()));

        form.show(() -> {
            service.discount(bill, amount(discountField));
            save("Discount applied - Total " + money(bill.calculateTotal()));
        });
    }


    // Medical records and prescriptions page

    private void records() {
        if (current instanceof Patient) {
            heading("My medical record", "View your recorded clinical information.");
            page.getChildren().add(recordPanel((Patient) current));
            return;
        }

        boolean isNurse = current instanceof Nurse;
        heading(isNurse ? "Assigned patients" : "Medical records",
                isNurse ? "Review assigned patients and add nursing notes."
                        : "Review records of patients linked to your visits and admissions.");

        TablePage<Patient> table = patientTable("records", clinicalPatients());
        activeTable = table;
        table.add(action("View record", "view-record", () -> detail("Medical record", recordText(table.selected())), true));

        if (current instanceof Doctor) {
            table.add(
                    action("Add clinical entry", "clinical-entry", () -> clinicalEntry(table.selected(), false), false),
                    action("Record prescription", "prescription", () -> prescription(table.selected()), false));
        } else if (isNurse) {
            table.add(action("Add nursing note", "nursing-note", () -> clinicalEntry(table.selected(), true), false));
        }

        page.getChildren().add(table.view);
    }


    private String entry(String value) {
        return date(LocalDateTime.now()) + " | " + current.getName() + " (" + current.getID() + ") | " + value;
    }


    private void clinicalEntry(Patient patient, boolean nursing) throws IOException {
        if (!clinicalPatients().contains(patient)) {
            throw new IllegalArgumentException("Patient is not linked to your account");
        }

        FormDialog form = form(nursing ? "Add nursing note" : "Add clinical entry");
        ComboBox<String> type = nursing ? null
                : form.choice("Entry type", "clinical-type",
                Arrays.asList("Diagnosis", "Allergy", "Clinical note"), s -> s);
        TextArea text = form.notes("Record entry", "clinical-text", "");

        form.show(() -> {
            String value = entry(required(text, "Record entry"));
            String kind = nursing ? "Clinical note" : selected(type, "entry type");
            service.addEntry(patient, kind, value);
            save("Medical record updated");
        });
    }


    private ItemFields prescriptionItem(FormDialog form, int item) {
        String id = "rx-" + item;

        return new ItemFields(
                form.text("Item " + item + " name", id + "-name", ""),
                form.text("Recorded dosage", id + "-dosage", ""),
                form.text("Recorded frequency", id + "-frequency", ""),
                form.text("Recorded duration (days)", id + "-days", "1"),
                form.text("Recorded instructions", id + "-instructions", ""));
    }


    private void prescription(Patient patient) throws IOException {
        if (!(current instanceof Doctor) || !clinicalPatients().contains(patient)) {
            throw new IllegalArgumentException("Patient is not linked to your account");
        }

        Doctor doctor = (Doctor) current;
        FormDialog form = form("Record prescription");
        ArrayList<String> allergies = service.recordFor(patient).getAllergies();

        String warning = "Recorded allergies";
        if (allergies.isEmpty()) {
            warning += ": none recorded";
        }

        for (int i = 0; i < allergies.size(); i++) {
            warning += "\n" + allergies.get(i);
        }

        form.notice(warning);

        TextArea instructions = form.notes("General instructions", "rx-instructions", "");
        ArrayList<ItemFields> items = new ArrayList<ItemFields>();
        items.add(prescriptionItem(form, 1));

        form.button("Add another item", "rx-add-item", () -> {
            if (items.size() < 20) {
                items.add(prescriptionItem(form, items.size() + 1));
            }
        });
        form.button("Remove last", "rx-remove-item", () -> {
            if (items.size() > 1) {
                items.remove(items.size() - 1);
                form.removeLastRows(5);
            }
        });

        form.show(() -> {
            Prescription rx = new Prescription(UUID.randomUUID().toString(), patient, doctor,
                    required(instructions, "General instructions"));
            for (int i = 0; i < items.size(); i++) {
                ItemFields item = items.get(i);
                rx.addItem(new PrescriptionItem(
                        Integer.toString(i + 1),
                        required(item.name, "Item name"),
                        required(item.dosage, "Recorded dosage"),
                        required(item.frequency, "Recorded frequency"),
                        number(item.days, 1, 3650),
                        required(item.instructions, "Recorded instructions")));
            }

            service.prescribe(patient, rx);
            save("Prescription record saved");
        });
    }


    private String recordText(Patient patient) {
        MedicalRecord record = service.recordFor(patient);
        StringBuilder b = new StringBuilder();
        b.append("Patient/User: ").append(personName(patient))
                .append("\nLast updated: ").append(date(record.getLastUpdated())).append("\n\n");

        appendEntries(b, "Allergies", record.getAllergies());
        appendEntries(b, "Diagnoses", record.getDiagnoses());
        appendEntries(b, "Clinical and nursing notes", record.getClinicalNotes());

        b.append("Prescription records\n");
        ArrayList<Prescription> prescriptions = record.getPrescriptions();
        if (prescriptions.isEmpty()) {
            b.append("No entries\n");
        }

        for (int i = 0; i < prescriptions.size(); i++) {
            Prescription rx = prescriptions.get(i);
            b.append(date(rx.getCreatedAt())).append(" | ").append(rx.getDoctor().getName())
                    .append("\n").append(rx.getInstructions()).append("\n");
            ArrayList<PrescriptionItem> rxItems = rx.getItems();
            for (int j = 0; j < rxItems.size(); j++) {
                PrescriptionItem item = rxItems.get(j);
                b.append("  ").append(item.getMedicineName()).append(" | ").append(item.getDosage())
                        .append(" | ").append(item.getFrequency()).append(" | ").append(item.getDurationDays())
                        .append(" days | ").append(item.getInstructions()).append("\n");
            }

            b.append("\n");
        }

        return b.toString();
    }


    private void appendEntries(StringBuilder text, String name, List<String> values) {
        text.append(name).append("\n");
        if (values.isEmpty()) {
            text.append("No entries\n");
        } else {
            for (int i = 0; i < values.size(); i++) {
                text.append(values.get(i)).append("\n");
            }
        }

        text.append("\n");
    }


    private VBox recordPanel(Patient patient) {
        TextArea data = new TextArea(recordText(patient));
        data.setEditable(false);
        data.setWrapText(true);
        data.setPrefRowCount(20);
        VBox panel = new VBox(10, label(patient.getName() + " (" + patient.getID() + ")", "section-title"), data);
        panel.getStyleClass().add("surface");

        return panel;
    }


    private void detail(String title, String data) {
        Dialog<ButtonType> dialog = new Dialog<ButtonType>();
        dialog.initOwner(window());
        dialog.setTitle(title);
        dialog.setHeaderText(title);
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("hospital.css").toExternalForm());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TextArea content = new TextArea(data);
        content.setEditable(false);
        content.setWrapText(true);
        content.setPrefColumnCount(50);
        content.setPrefRowCount(16);

        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }


    /*
     * User profile page.
     * Shows contact info for everyone, medical details for patients,
     * and work details (department, shift, status, salary) only for
     * non-administrator staff accounts.
     */

    private void profile() {
        heading("My profile", "Manage contact details and account password.");
        VBox info = new VBox(12);
        info.getStyleClass().add("surface");
        info.getChildren().add(label(current.getName(), "section-title"));

        GridPane fields = new GridPane();
        fields.setHgap(24);
        fields.setVgap(10);
        int row = 0;

        String idCaption = current instanceof Patient ? "Patient/User ID" : "User ID";
        addInfo(fields, row++, idCaption, current.getID());
        addInfo(fields, row++, "Role", current.getRole());
        addInfo(fields, row++, "Phone", current.getPhoneNumber());
        addInfo(fields, row++, "Email", current.getEmail());
        addInfo(fields, row++, "Address", current.getAddress());

        // Staff work fields (shown only for non-administrators)
        if (current instanceof Staff && !(current instanceof Administrator)) {
            Staff staff = (Staff) current;
            addInfo(fields, row++, "Department", departmentName(staff));
            addInfo(fields, row++, "Shift", staff.getShift());
            addInfo(fields, row++, "Employment", staff.getStatus().name());
            addInfo(fields, row++, "Salary", money(staff.getSalary()));

            if (current instanceof Doctor) {
                Doctor d = (Doctor) current;
                addInfo(fields, row++, "Specialization", d.getSpecialization());
                addInfo(fields, row++, "Consultation fee", money(d.getConsultationFee()));
            } else if (current instanceof Nurse) {
                Nurse n = (Nurse) current;
                addInfo(fields, row++, "Qualification", n.getQualification());
                addInfo(fields, row++, "Registration number", n.getRegistrationNumber());
            } else if (current instanceof Receptionist) {
                Receptionist r = (Receptionist) current;
                addInfo(fields, row++, "Desk number", r.getDeskNumber());
            }
        } else if (current instanceof Patient) {
            Patient patient = (Patient) current;
            addInfo(fields, row++, "Birth date", Objects.toString(patient.getDateOfBirth(), "Unknown"));
            addInfo(fields, row++, "Blood group", patient.getBloodGroup());
            addInfo(fields, row++, "Emergency contact", patient.getEmergencyContact());
        }

        HBox buttons = new HBox(8,
                action("Edit contact details", "profile-contact", () -> editProfile(), true),
                action("Change password", "profile-password", () -> changePassword(), false));
        if (isAdmin()) {
            buttons.getChildren().add(action("Edit name", "admin-name-edit", () -> editAdminName(), false));
        }

        info.getChildren().addAll(fields, buttons);
        page.getChildren().add(info);
    }


    private void editAdminName() throws IOException {
        FormDialog form = form("Administrator name");
        TextField name = form.text("Full name", "admin-new-name", current.getName());

        form.show(() -> {
            current.setName(required(name, "Full name"));
            showWorkspace();
            go("profile");
            save("Administrator name updated");
        });
    }


    private void addInfo(GridPane grid, int row, String caption, String value) {
        grid.add(label(caption, "muted"), 0, row);
        String shown = (value == null || value.isBlank()) ? "Not provided" : value;
        grid.add(label(shown, "field-label"), 1, row);
    }


    private void editProfile() throws IOException {
        FormDialog form = form("Edit contact details");
        ContactFields contact = contactForm(form, current);
        TextField emergency = current instanceof Patient
                ? form.text("Emergency contact", "patient-emergency", ((Patient) current).getEmergencyContact())
                : null;

        form.show(() -> {
            ContactValues values = readContactValues(contact, current);
            String ec = emergency == null ? null : required(emergency, "Emergency contact");
            auth.updateContact(current, values.phone, values.address, values.email);
            if (current instanceof Patient) {
                ((Patient) current).updateEmergencyContact(ec);
            }

            save("Contact details updated");
        });
    }


    private void changePassword() throws IOException {
        FormDialog form = form("Change password");
        PasswordField old = form.password("Current password", "current-password");
        PasswordField replacement = form.password("New password", "new-password");
        PasswordField repeat = form.password("Confirm password", "repeat-password");

        form.show(() -> {
            char[] currentPassword = old.getText().toCharArray();
            char[] next = confirmed(replacement, repeat);
            try {
                hospital.resetPassword(current.getID(), currentPassword, next);
            } finally {
                Arrays.fill(currentPassword, '\0');
                Arrays.fill(next, '\0');
            }

            save("Password changed");
        });
    }


    // Staff requests, status check, and ID recovery dialogs

    private void chooseRole() {
        VBox card = new VBox(10,
                label("Request staff account", "title"),
                label("Choose your role. An administrator must approve your request.", "muted"));

        String[] roles = {"Doctor", "Nurse", "Receptionist"};
        for (int i = 0; i < roles.length; i++) {
            String role = roles[i];
            Button button = action(role, "request-" + role, () -> requestForm(role), false);
            button.setMaxWidth(Double.MAX_VALUE);
            card.getChildren().add(button);
        }

        Button back = action("Back", "back-login", () -> openSignInPopup("", ""), false);
        back.setMaxWidth(Double.MAX_VALUE);
        card.getChildren().add(back);
        showInSignInPopup(card);
    }


    private void requestForm(String role) throws IOException {
        FormDialog form = form(role + " account request");
        form.notice("Keep your request ID. Use Request status with this password to see the decision.");
        TextField name = form.text("Full name", "request-name", "");
        ContactFields contact = contactForm(form, null);

        TextField detail = (role.equals("Doctor") || role.equals("Nurse"))
                ? form.text(role.equals("Doctor") ? "Specialization" : "Qualification", "request-detail", "")
                : null;
        TextField regNumber = role.equals("Nurse")
                ? form.text("Registration number", "request-number", "")
                : null;

        PasswordField password = form.password("Password (8+ characters)", "new-password");
        PasswordField repeat = form.password("Confirm password", "repeat-password");

        form.show("Submit request", () -> {
            ContactValues values = readContactValues(contact, null);
            char[] pass = confirmed(password, repeat);
            try {
                String id = auth.request(role, required(name, "Name"), values.phone, values.email, values.address,
                        detail == null ? "" : detail.getText(),
                        regNumber == null ? "" : regNumber.getText(), pass);
                file.save(hospital);
                file.appendLog("Account request submitted: " + id + " (" + role + ")");
                openSignInPopup("", "Pending review. Keep your request ID " + id + " to check status.");
            } finally {
                Arrays.fill(pass, '\0');
            }
        });
    }


    private void lookup(boolean tracking) throws IOException {
        FormDialog form = form(tracking ? "Request status" : "Find my user ID");
        if (!tracking) {
            form.notice("Use your registered email and current password.");
        }

        TextField key = form.text(tracking ? "Request ID" : "Email", "lookup-key", "");
        PasswordField password = form.password("Password", "lookup-password");

        form.show(tracking ? "Check status" : "Find ID", () -> {
            char[] pass = password.getText().toCharArray();
            try {
                if (tracking) {
                    String statusResult = auth.requestStatus(required(key, "Request ID"), pass);
                    String banner = statusResult.startsWith("Approved")
                            ? statusResult
                            : "Request status: " + statusResult;
                    openSignInPopup("", banner);
                } else {
                    String id = auth.recoverID(required(key, "Email"), pass);
                    openSignInPopup(id, "Your Patient/User ID is " + id);
                }
            } finally {
                password.clear();
                Arrays.fill(pass, '\0');
            }
        });
    }


    private void passwordHelp() {
        alert(Alert.AlertType.INFORMATION, "Forgot password?",
                "Visit the hospital with identification. An administrator can verify your identity and reset your password. "
                        + "Change it in My profile after signing in.");
    }


    private void requests() {
        auth.requireAdministrator();
        heading("Account requests", "Verify identity and credentials in person before approving.");
        ArrayList<AccountRequest> pending = auth.pending();

        if (pending.isEmpty()) {
            page.getChildren().add(label("No pending requests.", "muted"));
            return;
        }

        for (int i = 0; i < pending.size(); i++) {
            AccountRequest r = pending.get(i);
            Button approve = action("Approve", "approve-" + r.getRequestID(), () -> review(r, true), true);
            Button reject = action("Reject", "reject-" + r.getRequestID(), () -> review(r, false), false);
            VBox card = new VBox(8, label(r.summary(), "field-label"), new HBox(8, approve, reject));
            card.getStyleClass().add("surface");
            page.getChildren().add(card);
        }
    }


    private void review(AccountRequest r, boolean approve) throws IOException {
        boolean job = approve && !r.getRole().equals("Administrator");
        if (job && hospital.getDepartments().isEmpty()) {
            throw new IllegalStateException("Add a department first.");
        }

        String decision = approve ? "Approve" : "Reject";
        FormDialog form = form(decision + " " + r.getRole() + " request");
        form.notice(r.summary());

        ComboBox<Department> dept = job
                ? form.choice("Department", "review-dept", hospital.getDepartments(), d -> d.getName())
                : null;
        TextField shift = job ? form.text("Shift", "review-shift", "") : null;
        TextField salary = job ? form.text("Salary", "review-salary", "") : null;
        TextField detail = (job && !r.getRole().equals("Nurse"))
                ? form.text(r.getRole().equals("Doctor") ? "Consultation fee" : "Desk", "review-detail", "")
                : null;
        PasswordField password = form.password("Your administrator password", "admin-proof");

        form.show(decision, () -> {
            char[] proof = password.getText().toCharArray();
            try {
                if (approve) {
                    String id = auth.approve(r.getRequestID(),
                            job ? selected(dept, "a department").getID() : "",
                            job ? required(shift, "Shift") : "",
                            job ? required(salary, "Salary") : "",
                            detail == null ? "" : detail.getText(),
                            proof);
                    save("Approved. Login ID " + id);
                } else {
                    auth.reject(r.getRequestID(), proof);
                    save("Request rejected");
                }
            } finally {
                password.clear();
                Arrays.fill(proof, '\0');
            }
        });
    }
}
