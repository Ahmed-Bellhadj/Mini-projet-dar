package com.campusflow.client;

import com.campusflow.messaging.EventSubscriber;
import com.campusflow.network.Response;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/** The interface is deliberately separate from TCP and messaging business logic. */
public final class ClientApplication extends Application {
    private final ClientConnection api = new ClientConnection();
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final ObservableList<String> activity = FXCollections.observableArrayList();
    private List<Map<String, Object>> incidents = List.of();
    private ClientSession session; private EventSubscriber subscriber;

    @Override public void start(Stage stage) { stage.setTitle("CampusFlow — Campus incident coordination"); stage.setMinWidth(1040); stage.setMinHeight(680); showLogin(stage); stage.show(); }

    private void showLogin(Stage stage) {
        Label logo = label("CAMPUSFLOW", "login-logo");
        Label headline = label("Coordinate campus incidents\nin one place.", "login-headline");
        Label copy = label("Report issues, coordinate support teams, and follow every update in real time.", "login-support"); copy.setWrapText(true);
        VBox marketing = new VBox(18, logo, headline, copy, label("●  Real-time incident activity\n●  Role-based coordination\n●  Persistent audit history", "marketing-list")); marketing.getStyleClass().add("login-marketing");
        TextField username = new TextField("student"); username.setPromptText("Your username");
        PasswordField password = new PasswordField(); password.setText("Campus123!"); password.setPromptText("Your password");
        Label error = label("", "form-error"); error.setWrapText(true);
        Button login = new Button("Sign in to CampusFlow"); login.setMaxWidth(Double.MAX_VALUE); login.getStyleClass().add("primary-button");
        VBox form = new VBox(10, label("Welcome back", "login-title"), label("Use a demo account or your assigned credentials.", "muted-label"), spacer(12), label("USERNAME", "field-label"), username, label("PASSWORD", "field-label"), password, error, login, spacer(8), label("Demo: student / staff / admin — Campus123!", "muted-label")); form.setPadding(new Insets(44)); form.setPrefWidth(410); form.getStyleClass().add("login-card");
        login.setOnAction(e -> authenticate(stage, username.getText(), password.getText(), login, error)); password.setOnAction(e -> login.fire());
        HBox shell = new HBox(marketing, new StackPane(form)); shell.getStyleClass().add("login-shell"); HBox.setHgrow(marketing, Priority.ALWAYS); HBox.setHgrow(shell.getChildren().get(1), Priority.ALWAYS); stage.setScene(scene(shell, 1120, 700));
    }

    private void authenticate(Stage stage, String username, String password, Button login, Label error) { login.setDisable(true); error.setText(""); io.submit(() -> { try { Response r = api.request("LOGIN", null, Map.of("username", username, "password", password)); if (!r.success()) throw new Exception(r.message()); @SuppressWarnings("unchecked") Map<String,Object> d=(Map<String,Object>)r.data(); @SuppressWarnings("unchecked") Map<String,Object> u=(Map<String,Object>)d.get("user"); session=new ClientSession(String.valueOf(d.get("token")),u); Platform.runLater(()->showDashboard(stage)); } catch(Exception ex) { Platform.runLater(()->{error.setText(ex.getMessage());login.setDisable(false);}); } }); }

    private void showDashboard(Stage stage) {
        TableView<Map<String,Object>> table = incidentTable();
        TextField search = new TextField(); search.setPromptText("Search by title, category or location"); search.getStyleClass().add("search-field");
        ComboBox<String> status = new ComboBox<>(FXCollections.observableArrayList("All statuses", "OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED")); status.getSelectionModel().selectFirst();
        ComboBox<String> priority = new ComboBox<>(FXCollections.observableArrayList("All priorities", "CRITICAL", "HIGH", "MEDIUM", "LOW")); priority.getSelectionModel().selectFirst();
        Label total=metric("0","TOTAL INCIDENTS"), open=metric("0","OPEN"), progress=metric("0","IN PROGRESS"), resolved=metric("0","RESOLVED");
        Runnable filter=()->applyFilters(table,search.getText(),status.getValue(),priority.getValue(),total,open,progress,resolved);
        search.textProperty().addListener((o,a,b)->filter.run()); status.valueProperty().addListener((o,a,b)->filter.run()); priority.valueProperty().addListener((o,a,b)->filter.run());
        Button refresh=button("↻  Refresh","secondary-button"), report=button("＋  Report incident","primary-button"), claim=button("Claim selected","secondary-button"), resolve=button("Resolve selected","success-button");
        boolean worker=!"STUDENT".equals(session.role()); claim.setVisible(worker);claim.setManaged(worker);resolve.setVisible(worker);resolve.setManaged(worker); boolean canReport=!"STAFF".equals(session.role());report.setVisible(canReport);report.setManaged(canReport);
        refresh.setOnAction(e->load(filter)); report.setOnAction(e->incidentDialog(filter)); claim.setOnAction(e->selectedAction(table,"CLAIM",Map.of(),filter)); resolve.setOnAction(e->selectedAction(table,"UPDATE_STATUS",Map.of("status","RESOLVED"),filter));
        VBox heading=new VBox(4,label("Incident overview","page-title"),label("Monitor, prioritize and coordinate campus support.","muted-label")); Region gap=new Region();HBox.setHgrow(gap,Priority.ALWAYS);HBox actions=new HBox(10,refresh,report,claim,resolve);actions.setAlignment(Pos.CENTER_RIGHT); HBox header=new HBox(16,heading,gap,actions);header.setAlignment(Pos.CENTER_LEFT);
        HBox cards=new HBox(14,card("All incidents",total,"metric-blue"),card("Needs attention",open,"metric-orange"),card("Being handled",progress,"metric-purple"),card("Resolved",resolved,"metric-green")); for(javafx.scene.Node card:cards.getChildren())HBox.setHgrow(card,Priority.ALWAYS);
        HBox filters=new HBox(10,search,status,priority);HBox.setHgrow(search,Priority.ALWAYS); VBox main=new VBox(20,header,cards,filters,label("INCIDENT QUEUE","section-label"),table);main.setPadding(new Insets(30));VBox.setVgrow(table,Priority.ALWAYS); BorderPane root=new BorderPane(main);root.setLeft(sidebar()); startEvents();load(filter);stage.setScene(scene(root,1320,800));
    }

    private VBox sidebar() { Label brand=label("CAMPUSFLOW","sidebar-brand"), role=label(session.role()+" PORTAL","role-label"); Label active=label("▦   Incident overview","nav-active"), current=label("◷   Current incidents","nav-item"), history=label("☷   Activity history","nav-item"); ListView<String> stream=new ListView<>(activity);stream.setPlaceholder(label("No live events yet","muted-label"));stream.getStyleClass().add("activity-list");VBox.setVgrow(stream,Priority.ALWAYS);Label identity=label(session.user().get("fullName")+"\n"+session.user().get("email"),"user-identity");VBox box=new VBox(12,brand,role,spacer(22),active,current,history,spacer(18),label("LIVE ACTIVITY","sidebar-section"),stream,new Separator(),identity);box.setPadding(new Insets(24,16,20,16));box.setPrefWidth(270);box.getStyleClass().add("sidebar");return box; }

    private TableView<Map<String,Object>> incidentTable() { TableView<Map<String,Object>> table=new TableView<>();table.setPlaceholder(label("No incidents match these filters.","muted-label"));table.getStyleClass().add("incident-table");table.getColumns().add(textColumn("#","id",58));table.getColumns().add(textColumn("TITLE","title",260));table.getColumns().add(textColumn("CATEGORY","category",130));table.getColumns().add(textColumn("LOCATION","location",150));TableColumn<Map<String,Object>,String> p=textColumn("PRIORITY","priority",115);p.setCellFactory(c->badgeCell("priority-"));table.getColumns().add(p);TableColumn<Map<String,Object>,String>s=textColumn("STATUS","status",130);s.setCellFactory(c->badgeCell("status-"));table.getColumns().add(s);return table; }
    private TableColumn<Map<String,Object>,String> textColumn(String name,String key,double width){TableColumn<Map<String,Object>,String> c=new TableColumn<>(name);c.setMinWidth(width);c.setCellValueFactory(cell->new SimpleStringProperty(String.valueOf(cell.getValue().get(key))));return c;}
    private TableCell<Map<String,Object>,String> badgeCell(String prefix){return new TableCell<>(){@Override protected void updateItem(String item,boolean empty){super.updateItem(item,empty);getStyleClass().removeIf(x->x.startsWith("status-")||x.startsWith("priority-"));if(empty||item==null)setText(null);else{setText(item.replace('_',' '));getStyleClass().add(prefix+item.toLowerCase());}}};}

    private void applyFilters(TableView<Map<String,Object>> table,String query,String status,String priority,Label total,Label open,Label progress,Label resolved){String needle=query==null?"":query.trim().toLowerCase();List<Map<String,Object>> visible=incidents.stream().filter(row->{String text=(row.get("title")+" "+row.get("category")+" "+row.get("location")).toLowerCase();return text.contains(needle)&&("All statuses".equals(status)||status.equals(String.valueOf(row.get("status"))))&&("All priorities".equals(priority)||priority.equals(String.valueOf(row.get("priority"))));}).collect(Collectors.toList());table.setItems(FXCollections.observableArrayList(visible));total.setText(incidents.size()+"\nTOTAL INCIDENTS");open.setText(count("OPEN")+"\nOPEN");progress.setText(count("IN_PROGRESS")+"\nIN PROGRESS");resolved.setText(count("RESOLVED")+"\nRESOLVED");}
    private long count(String status){return incidents.stream().filter(row->status.equals(String.valueOf(row.get("status")))).count();}
    private void selectedAction(TableView<Map<String,Object>> table,String action,Map<String,Object> extra,Runnable refresh){Map<String,Object> selected=table.getSelectionModel().getSelectedItem();if(selected==null){activity.add(0,"Select an incident before choosing an action.");return;}Map<String,Object>d=new HashMap<>(extra);d.put("incidentId",((Number)selected.get("id")).longValue());io.submit(()->{try{Response r=api.request(action,session.token(),d);if(!r.success())throw new Exception(r.message());Platform.runLater(()->load(refresh));}catch(Exception e){Platform.runLater(()->activity.add(0,"Action failed: "+e.getMessage()));}});}
    private void load(Runnable refresh){io.submit(()->{try{Response r=api.request("LIST_INCIDENTS",session.token(),Map.of());if(!r.success())throw new Exception(r.message());@SuppressWarnings("unchecked") List<Map<String,Object>> rows=(List<Map<String,Object>>)r.data();incidents=rows;Platform.runLater(refresh);}catch(Exception e){Platform.runLater(()->activity.add(0,"Connection error: "+e.getMessage()));}});}
    private void incidentDialog(Runnable refresh){Dialog<ButtonType>d=new Dialog<>();d.setTitle("Report an incident");d.setHeaderText("Give support teams the information they need.");TextField title=new TextField();title.setPromptText("e.g. Projector unavailable in Room B204");TextArea description=new TextArea();description.setPromptText("Describe the issue, impact and any relevant details.");description.setPrefRowCount(4);ComboBox<String> category=new ComboBox<>(FXCollections.observableArrayList("Equipment","Network","Electricity","Facility"));category.getSelectionModel().selectFirst();Spinner<Integer> location=new Spinner<>(1,3,1),affected=new Spinner<>(1,500,1);GridPane form=new GridPane();form.setHgap(12);form.setVgap(12);form.setPadding(new Insets(12,0,0,0));form.addRow(0,label("Title","field-label"),title);form.addRow(1,label("Category","field-label"),category);form.addRow(2,label("Location ID","field-label"),location);form.addRow(3,label("Affected users","field-label"),affected);form.addRow(4,label("Description","field-label"),description);GridPane.setHgrow(title,Priority.ALWAYS);GridPane.setHgrow(description,Priority.ALWAYS);d.getDialogPane().setContent(form);d.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL,ButtonType.OK);d.showAndWait().filter(b->b==ButtonType.OK).ifPresent(b->io.submit(()->{try{if(title.getText().isBlank()||description.getText().isBlank())throw new IllegalArgumentException("Title and description are required.");Response r=api.request("CREATE_INCIDENT",session.token(),Map.of("title",title.getText().trim(),"description",description.getText().trim(),"category",category.getValue(),"locationId",location.getValue(),"affectedUsers",affected.getValue()));if(!r.success())throw new Exception(r.message());Platform.runLater(()->{activity.add(0,"Incident reported successfully.");load(refresh);});}catch(Exception e){Platform.runLater(()->activity.add(0,"Could not report incident: "+e.getMessage()));}}));}
    private Label label(String text,String style){Label l=new Label(text);l.getStyleClass().add(style);return l;} private Button button(String text,String style){Button b=new Button(text);b.getStyleClass().add(style);return b;} private Label metric(String value,String caption){return label(value+"\n"+caption,"metric-value");}private VBox card(String title,Label value,String accent){VBox card=new VBox(10,label(title,"card-title"),value);card.getStyleClass().addAll("stat-card",accent);return card;}private Region spacer(double height){Region r=new Region();r.setPrefHeight(height);return r;}
    private void startEvents(){subscriber=new EventSubscriber();try{subscriber.start(e->Platform.runLater(()->activity.add(0,e.timestamp()+" — "+e.message())));}catch(Exception e){activity.add("Live activity unavailable: start Artemis first.");}}
    private Scene scene(javafx.scene.Parent root,int width,int height){Scene scene=new Scene(root,width,height);scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/css/campusflow.css")).toExternalForm());return scene;} @Override public void stop(){if(subscriber!=null)subscriber.close();api.close();io.shutdownNow();}public static void main(String[] args){launch(args);}
}
