package gui;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import models.*;
import gui.GoogleMapView;
import services.AuthenticationService;
import services.LocationService;
import services.ParkingDataUtil;
import services.ParkingCatalogService;
import services.ParkingManagementService;
import services.UserSession;

import java.time.*;
import java.util.Comparator;
import java.util.List;

public class LoginApp extends Application {
    private String userRole, currentUserEmail;
    private User currentUser;
    private final AuthenticationService authenticationService = new AuthenticationService();
    private final ParkingCatalogService parkingCatalogService = new ParkingCatalogService();
    private final ParkingManagementService parkingManagementService = new ParkingManagementService();
    private final LocationService locationService = new LocationService();
    private LocationService.LocationInfo currentLocation;

    private final ObservableList<Reservation> allReservations = FXCollections.observableArrayList();
    private final ObservableList<ParkingSpot> allSpots = FXCollections.observableArrayList();

    @Override
    public void start(Stage stage) {
        currentLocation = resolveInitialLocation();
        parkingCatalogService.initialize();
        refreshData();
        showLogin(stage);
    }

    private void showLogin(Stage stage) {
        StackPane root = new StackPane();
        root.getStyleClass().add("root-container");

        VBox shell = new VBox(22);
        shell.setAlignment(Pos.CENTER);

        Label title = new Label("Park Your Way");
        title.getStyleClass().add("main-title-label");

        Label subtitle = new Label("Găsește locuri aproape de tine, rezervă rapid și urmărește statusul în timp real");
        subtitle.getStyleClass().add("subtitle-label");
        subtitle.setMaxWidth(620);
        subtitle.setWrapText(true);
        subtitle.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        VBox card = new VBox(14);
        card.getStyleClass().add("content-card");
        card.setMaxWidth(440);

        Label cardTitle = new Label("Autentificare");
        cardTitle.getStyleClass().add("card-title-label");

        TextField email = new TextField();
        email.setPromptText("Email (admin, owner sau client)");

        PasswordField pass = new PasswordField();
        pass.setPromptText("Parolă");

        Button btn = new Button("Intră în aplicație");
        btn.getStyleClass().add("button-main");
        btn.setMaxWidth(Double.MAX_VALUE);

        btn.setOnAction(e -> {
            try {
                UserSession session = authenticationService.authenticate(email.getText(), pass.getText());
                currentUser = session.getUser();
                currentUserEmail = currentUser.getEmail();
                userRole = session.getRole();
                showDashboard(stage);
            } catch (IllegalArgumentException ex) {
                new Alert(Alert.AlertType.ERROR, ex.getMessage()).show();
            }
        });

        card.getChildren().addAll(cardTitle, email, pass, btn);
        shell.getChildren().addAll(title, subtitle, card);
        root.getChildren().add(shell);

        Scene scene = new Scene(root, 1100, 760);
        java.net.URL stylesheet = getClass().getResource("style.css");
        if (stylesheet != null) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        }
        stage.setScene(scene);
        stage.setTitle("Park Your Way - " + currentLocation.cityName());
        stage.show();
    }

    private void showDashboard(Stage stage) {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("root-container");

        VBox layout = new VBox(14);
        layout.setPadding(new Insets(24));

        VBox content = new VBox(15);
        content.getStyleClass().add("content-card");
        content.setMinWidth(860);
        content.getChildren().clear();

        HBox topBar = new HBox(10);
        topBar.setAlignment(Pos.CENTER_LEFT);

        Label header = new Label("Panou principal");
        header.getStyleClass().add("section-title");

        Label roleChip = new Label("Rol: " + userRole);
        roleChip.getStyleClass().add("status-chip");

        String locationLabel = currentLocation.sourceLabel() + ": " + currentLocation.cityName();
        Label cityChip = new Label(locationLabel);
        cityChip.getStyleClass().add("status-chip");

        Label nearestChip = new Label("Cel mai apropiat: " + getNearestSpotSummary());
        nearestChip.getStyleClass().add("status-chip");

        Button changeLocation = new Button("Schimbă locația");
        changeLocation.getStyleClass().add("button-secondary");
        changeLocation.setOnAction(e -> {
            openLocationDialog();
            nearestChip.setText("Cel mai apropiat: " + getNearestSpotSummary());
            cityChip.setText(currentLocation.sourceLabel() + ": " + currentLocation.cityName());
            showDashboard(stage);
        });

        header.getStyleClass().add("topbar-title");
        roleChip.getStyleClass().add("topbar-chip");
        cityChip.getStyleClass().add("topbar-chip");
        nearestChip.getStyleClass().add("topbar-chip");

        topBar.getChildren().addAll(header, roleChip, cityChip, nearestChip, changeLocation);

        if (userRole.equals("CLIENT")) {
            setupClientPanel(content);
        } else if (userRole.equals("OWNER")) {
            setupOwnerPanel(content);
        } else if (userRole.equals("ADMIN")) {
            TabPane adminTabs = new TabPane();
            adminTabs.getStyleClass().add("content-tabs");

            VBox userView = new VBox();
            setupClientPanel(userView);
            ScrollPane userScroll = new ScrollPane(userView);
            userScroll.setFitToWidth(true);
            Tab userTab = new Tab("Vedere Client", userScroll);

            VBox ownerView = new VBox();
            setupOwnerPanel(ownerView);
            ScrollPane ownerScroll = new ScrollPane(ownerView);
            ownerScroll.setFitToWidth(true);
            Tab ownerTab = new Tab("Vedere Owner", ownerScroll);

            userTab.setClosable(false);
            ownerTab.setClosable(false);
            adminTabs.getTabs().addAll(userTab, ownerTab);
            content.getChildren().add(adminTabs);
        }

        HBox footer = new HBox(10);
        footer.setAlignment(Pos.CENTER_RIGHT);

        Label loginInfo = new Label("Logat ca: " + currentUserEmail);
        loginInfo.getStyleClass().add("muted-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button logout = new Button("Ieșire");
        logout.getStyleClass().add("button-secondary");

        footer.getChildren().addAll(loginInfo, spacer, logout);
        layout.getChildren().addAll(topBar, content, footer);
        root.setCenter(layout);

        stage.getScene().setRoot(root);
    }

    private void setupClientPanel(VBox container) {
        container.setPadding(new Insets(10));
        container.setSpacing(15);

        Label title = new Label("Rezervările tale");
        title.getStyleClass().add("section-title");

        Label locationHint = new Label("Locuri disponibile lângă " + currentLocation.cityName() + " (ordonate după distanță)");
        locationHint.getStyleClass().add("muted-label");

        ListView<ParkingSpot> nearby = new ListView<>(FXCollections.observableArrayList(getSortedSpotsByDistance()));
        nearby.setPrefHeight(220);
        nearby.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(ParkingSpot item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(formatSpotWithDistance(item));
                }
            }
        });

        Label mapTitle = new Label("Hartă parcare selectată");
        mapTitle.getStyleClass().add("section-title");

        // Use GoogleMapView instead of StaticMapView
        GoogleMapView mapView = new GoogleMapView(
            nearby.getItems().isEmpty() ? 45.7489 : nearby.getItems().get(0).getLatitude(),
            nearby.getItems().isEmpty() ? 21.2087 : nearby.getItems().get(0).getLongitude(),
            15,
            nearby.getItems().isEmpty() ? "Parcare" : nearby.getItems().get(0).getSpotId(),
            "AIzaSyD-ed1waeYdKWmys8bT_e3W9Iuo2yAiZ4s"
        );

        Label mapDetails = new Label();
        mapDetails.getStyleClass().add("muted-label");
        mapDetails.setWrapText(true);

        VBox mapCard = new VBox(12, mapTitle, mapView, mapDetails);
        mapCard.getStyleClass().add("map-card");
        VBox.setVgrow(mapView, Priority.ALWAYS);

        // Optionally, update the map when a new spot is selected
        nearby.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue != null) {
                GoogleMapView newMap = new GoogleMapView(
                    newValue.getLatitude(),
                    newValue.getLongitude(),
                    15,
                    newValue.getSpotId(),
                    "AIzaSyD-ed1waeYdKWmys8bT_e3W9Iuo2yAiZ4s"
                );
                VBox mapCardNew = (VBox) mapView.getParent();
                mapCardNew.getChildren().set(1, newMap);
            }
        });

        ListView<Reservation> list = new ListView<>(allReservations);
        list.setPrefHeight(210);

        Button add = new Button("Rezervare nouă");
        add.getStyleClass().add("button-main");
        add.setOnAction(e -> openBookingForm());

        Button del = new Button("Anulează rezervarea");
        del.getStyleClass().add("button-secondary");
        del.setOnAction(e -> {
            Reservation sel = list.getSelectionModel().getSelectedItem();
            parkingCatalogService.cancelReservation(sel);
            refreshData();
            nearby.setItems(FXCollections.observableArrayList(getSortedSpotsByDistance()));
            if (!nearby.getItems().isEmpty()) {
                nearby.getSelectionModel().selectFirst();
            }
        });

        HBox actions = new HBox(10, add, del);
        HBox discoverySection = new HBox(18, nearby, mapCard);
        HBox.setHgrow(nearby, Priority.ALWAYS);
        HBox.setHgrow(mapCard, Priority.ALWAYS);

        container.getChildren().addAll(title, locationHint, discoverySection, new Label("Rezervări active"), list, actions);

        if (!nearby.getItems().isEmpty()) {
            nearby.getSelectionModel().selectFirst();
        }
    }


    private void setupOwnerPanel(VBox container) {
        container.setPadding(new Insets(10));
        container.setSpacing(15);

        Label title = new Label("Owner - Gestiune parcări");
        title.getStyleClass().add("section-title");

        ListView<ParkingSpot> spotList = new ListView<>(allSpots);
            StaticMapView mapView = new StaticMapView(420, 260);

        Label resTitle = new Label("Toate Rezervările Active:");
        resTitle.getStyleClass().add("section-title");

        ListView<Reservation> resList = new ListView<>(allReservations);
        resList.setPrefHeight(170);

        HBox addForm = new HBox(10);
        addForm.setAlignment(Pos.CENTER_LEFT);
        TextField idF = new TextField(); idF.setPromptText("ID Loc");
        TextField znF = new TextField(); znF.setPromptText("Zonă");
        TextField prF = new TextField(); prF.setPromptText("Preț/h");
        Button addB = new Button("Adaugă"); addB.getStyleClass().add("button-main");

        addB.setOnAction(e -> {
            try {
                parkingCatalogService.addSpot(idF.getText(), znF.getText(), Double.parseDouble(prF.getText()));
                refreshData();
                idF.clear(); znF.clear(); prF.clear();
            } catch(Exception ex) { new Alert(Alert.AlertType.ERROR, "Preț invalid!").show(); }
        });

        Button delS = new Button("Elimină parcare");
        delS.getStyleClass().add("button-secondary");
        delS.setOnAction(e -> {
            parkingCatalogService.removeSpot(spotList.getSelectionModel().getSelectedItem());
            refreshData();
        });

        container.getChildren().addAll(title, spotList, delS, resTitle, resList, new Label("Adaugă parcare nouă"), addForm);
        addForm.getChildren().addAll(idF, znF, prF, addB);
    }

    private void openBookingForm() {
        Stage popup = new Stage();
        VBox lay = new VBox(15); lay.setPadding(new Insets(24)); lay.getStyleClass().add("root-container");
        lay.setAlignment(Pos.CENTER);

        ComboBox<ParkingSpot> spots = new ComboBox<>(FXCollections.observableArrayList(getSortedSpotsByDistance()));
        spots.setPromptText("Alege locul");
        spots.setConverter(new StringConverter<>() {
            @Override
            public String toString(ParkingSpot spot) {
                if (spot == null) {
                    return "";
                }
                return formatSpotWithDistance(spot);
            }

            @Override
            public ParkingSpot fromString(String string) {
                return null;
            }
        });

        DatePicker dateP = new DatePicker(LocalDate.now());

        HBox startT = new HBox(5);
        startT.setAlignment(Pos.CENTER);
        ComboBox<Integer> sh = new ComboBox<>(); for(int i=0; i<24; i++) sh.getItems().add(i);
        ComboBox<Integer> sm = new ComboBox<>(); for(int i=0; i<60; i+=1) sm.getItems().add(i);
        startT.getChildren().addAll(new Label("Start:"), sh, new Label(":"), sm);

        HBox endT = new HBox(5); endT.setAlignment(Pos.CENTER);
        ComboBox<Integer> eh = new ComboBox<>(); for(int i=0; i<24; i++) eh.getItems().add(i);
        ComboBox<Integer> em = new ComboBox<>(); for(int i=0; i<60; i+=1) em.getItems().add(i);
        endT.getChildren().addAll(new Label("Stop:"), eh, new Label(":"), em);

        StaticMapView bookingMap = new StaticMapView(480, 220);
        Label bookingMapHint = new Label("Selectează un loc pentru a vedea harta.");
        bookingMapHint.getStyleClass().add("muted-label");
        bookingMapHint.setWrapText(true);

        Label infoLab = new Label("Preț/h: 0.00 RON | Total: 0.00 RON");
        infoLab.getStyleClass().add("booking-total");

        Runnable calc = () -> {
            if(spots.getValue() != null && sh.getValue() != null && eh.getValue() != null) {
                double rate = spots.getValue().getHourlyRate();
                long mins = Duration.between(LocalTime.of(sh.getValue(), sm.getValue()!=null?sm.getValue():0),
                        LocalTime.of(eh.getValue(), em.getValue()!=null?em.getValue():0)).toMinutes();
                double total = (mins / 60.0) * rate;
                infoLab.setText(String.format("Preț/h: %.2f RON | Total: %.2f RON", rate, total));
            }
        };

        spots.setOnAction(e -> {
            calc.run();
            updateMapPreview(spots.getValue(), bookingMap, bookingMapHint);
        });
        eh.setOnAction(e -> calc.run()); em.setOnAction(e -> calc.run());

        Button confirm = new Button("Confirmă"); confirm.getStyleClass().add("button-main");
        confirm.setMaxWidth(Double.MAX_VALUE);
        confirm.setOnAction(e -> {
            if (spots.getValue() == null || dateP.getValue() == null || sh.getValue() == null || sm.getValue() == null
                    || eh.getValue() == null || em.getValue() == null) {
                new Alert(Alert.AlertType.ERROR, "Completează toate câmpurile rezervării.").show();
                return;
            }

            try {
                LocalDateTime start = LocalDateTime.of(dateP.getValue(), LocalTime.of(sh.getValue(), sm.getValue()));
                LocalDateTime end = LocalDateTime.of(dateP.getValue(), LocalTime.of(eh.getValue(), em.getValue()));
                Reservation reservation = parkingManagementService.createReservation(currentUser, spots.getValue(), start, end);
                parkingCatalogService.addReservation(reservation);
                refreshData();
                popup.close();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, ex.getMessage()).show();
            }
        });

        Label bookingTitle = new Label("Rezervare nouă în " + currentLocation.cityName());
        bookingTitle.getStyleClass().add("section-title");

        lay.getChildren().addAll(bookingTitle, spots, bookingMap, bookingMapHint, dateP, startT, endT, infoLab, confirm);
        popup.setScene(new Scene(lay, 560, 560));
        popup.setTitle("Rezervare");
        popup.show();
    }

    private List<ParkingSpot> getSortedSpotsByDistance() {
        return allSpots.stream()
                .sorted(Comparator.comparingDouble(spot ->
                        locationService.distanceKm(currentLocation, spot.getLatitude(), spot.getLongitude())))
                .toList();
    }

    private String getNearestSpotSummary() {
        List<ParkingSpot> sortedSpots = getSortedSpotsByDistance();
        if (sortedSpots.isEmpty()) {
            return "Nicio parcare";
        }
        return formatSpotWithDistance(sortedSpots.get(0));
    }

    private String formatSpotWithDistance(ParkingSpot spot) {
        double distance = locationService.distanceKm(currentLocation, spot.getLatitude(), spot.getLongitude());
        if (distance > 1000) {
            return String.format("%s [%s] | coordonate lipsă | %.2f RON/h",
                    spot.getSpotId(), spot.getZone(), spot.getHourlyRate());
        }

        return String.format("%s [%s] | %.2f km | %.2f RON/h",
                spot.getSpotId(),
                spot.getZone(),
                distance,
                spot.getHourlyRate());
    }

    private void updateMapPreview(ParkingSpot spot, StaticMapView mapView, Label detailsLabel) {
        if (spot == null) {
            detailsLabel.setText("Selectează o parcare pentru detalii și hartă.");
            mapView.showPlaceholder("Alege un loc pentru a vedea poziția pe hartă.");
            return;
        }

        double distance = locationService.distanceKm(currentLocation, spot.getLatitude(), spot.getLongitude());
        detailsLabel.setText(String.format(
                "Loc detectat: %s | Parcare: %s | Distanță: %.2f km | Tarif: %.2f RON/h",
                currentLocation.cityName(),
                spot.getSpotId(),
                distance,
                spot.getHourlyRate()
        ));
            mapView.showMap(currentLocation, spot, spot.getSpotId() + " - " + spot.getZone());
    }

    private void openLocationDialog() {
        Dialog<LocationService.LocationInfo> dialog = new Dialog<>();
        dialog.setTitle("Schimbă locația");
        dialog.setHeaderText("Detectarea prin rețea poate fi influențată de VPN sau proxy.");

        ButtonType saveButton = new ButtonType("Salvează", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(16));

        TextField cityField = new TextField(currentLocation.cityName());
        TextField latField = new TextField(String.valueOf(currentLocation.latitude()));
        TextField lonField = new TextField(String.valueOf(currentLocation.longitude()));

        grid.add(new Label("Oraș"), 0, 0);
        grid.add(cityField, 1, 0);
        grid.add(new Label("Latitudine"), 0, 1);
        grid.add(latField, 1, 1);
        grid.add(new Label("Longitudine"), 0, 2);
        grid.add(lonField, 1, 2);

        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(buttonType -> {
            if (buttonType != saveButton) {
                return null;
            }
            return locationService.createManualLocation(
                    cityField.getText().isBlank() ? currentLocation.cityName() : cityField.getText().trim(),
                    Double.parseDouble(latField.getText().trim()),
                    Double.parseDouble(lonField.getText().trim())
            );
        });

        dialog.showAndWait().ifPresent(location -> {
            currentLocation = location;
            ParkingDataUtil.saveLocation(location);
        });
    }

    private LocationService.LocationInfo resolveInitialLocation() {
        LocationService.LocationInfo savedLocation = ParkingDataUtil.loadSavedLocation();
        if (savedLocation != null) {
            return savedLocation;
        }

        ButtonType allowButton = new ButtonType("Permite detectarea");
        ButtonType manualButton = new ButtonType("Setează manual");
        ButtonType defaultButton = new ButtonType("Folosește Timișoara");

        Alert permissionDialog = new Alert(Alert.AlertType.CONFIRMATION);
        permissionDialog.setTitle("Permisiune locație");
        permissionDialog.setHeaderText("Aplicația poate încerca să detecteze locația ta aproximativă.");
        permissionDialog.setContentText("Detectarea automată folosește rețeaua și poate fi afectată de VPN sau proxy.");
        permissionDialog.getButtonTypes().setAll(allowButton, manualButton, defaultButton);

        ButtonType selected = permissionDialog.showAndWait().orElse(defaultButton);
        if (selected == allowButton) {
            return locationService.detectCurrentLocation();
        }
        if (selected == manualButton) {
            LocationService.LocationInfo defaultLocation = locationService.createManualLocation("Timisoara", 45.7489, 21.2087);
            currentLocation = defaultLocation;
            openLocationDialog();
            return currentLocation;
        }
        return locationService.createManualLocation("Timisoara", 45.7489, 21.2087);
    }

    private void refreshData() {
        allSpots.setAll(parkingCatalogService.getAllSpots());
        allReservations.setAll(parkingCatalogService.getReservations());
    }

    public static void main(String[] args) { launch(args); }
}