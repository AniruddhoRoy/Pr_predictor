package com.aniruddho_roy.delete.delete;

import com.aniruddho_roy.delete.delete.Screen.*;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.stream.Collectors;
import static com.aniruddho_roy.delete.delete.additional.Constants.COLORS;

public class Navigator {
    private static final String DROPDOWN_STYLESHEET = Navigator.class.getResource("/css/dropdowns.css").toExternalForm();
    private static final String PALETTE = COLORS.entrySet().stream()
            .map(color -> "-app-" + color.getKey() + ": " + color.getValue() + ";")
            .collect(Collectors.joining());
    /*
    * COLORS.entrySet().stream(): COLORS is presumably a Map<String, String> (e.g. "primary" -> "#3498db").
    * entrySet() gives its key/value pairs, and .stream() turns them into a stream you can transform.
    * .map(color -> "-app-" + color.getKey() + ": " + color.getValue() + ";"): each entry becomes a CSS custom property declaration.
    * For "primary" -> "#3498db" you get:-app-primary: #3498db;
    * .collect(Collectors.joining()): concatenates all those strings into one, with no separator between them.
    * */
    private final Stage stage;
    private final Scene mainScene;

    public Navigator(Stage stage, Scene mainScene) {
        this.stage = stage;
        this.mainScene = mainScene;
    }

    public void navigate(Scene scene) {
//        if (!scene.getStylesheets().contains(DROPDOWN_STYLESHEET)) {
//            Parent root = scene.getRoot();
//            root.setStyle(PALETTE + root.getStyle());
//            scene.getStylesheets().add(DROPDOWN_STYLESHEET);
//        }
        stage.setScene(scene);
    }

//    private void show(Parent screen) {
//        Scene current = stage.getScene();
//        if (current == null || !stage.isShowing()) {
//            navigate(new Scene(screen));
//        } else {
//            navigate(new Scene(screen, current.getWidth(), current.getHeight()));
//        }
//    }
    private void show(Parent screen){
        mainScene.setRoot(screen);
        stage.setScene(mainScene);
    }

//    public void loadMainScreen() {
//        navigate(mainScene);
//    }

    public void loadAuthScreen() {
        show(new Auth(this));
    }

    public void loadDashboardScreen() {
        show(new Dashboard(this));
    }

    public void loadAccountScreen() {
        show(new Account(this));
    }

    public void loadProjectsScreen() {
        show(new Projects(this));
    }

//    public void loadProjectDetailsScreen() {
//        loadProjectsScreen();
//    }

    public void loadProjectDetailsScreen(String projectId) {
        show(new ProjectDetails(this, projectId));
    }

    public void loadProjectMessagesScreen(String projectId, String name) {
        show(Messages.forProject(this, projectId, name));
    }

//    public void loadPullRequestsScreen() {
//        show(new PullRequests(this));
//    }

    public void loadPullRequestAnalysisScreen(String projectId, String repoId, String repoName, int number, String prTitle) {
        Parent pullList = mainScene.getRoot();
        show(new PullRequestAnalysis(this, projectId, repoId, repoName, number, prTitle, () -> show(pullList)));
    }

    public void loadProjectTasksScreen(String projectId, String projectName) {
        show(new ProjectTasks(this, projectId, projectName));
    }

    public void loadProjectMembersScreen(String projectId, String projectName) {
        show(new ProjectMembers(this, projectId, projectName));
    }

    public void loadProjectRepositoriesScreen(String projectId, String projectName) {
        show(new ProjectRepositories(this, projectId, projectName));
    }

//    public void loadDatabaseConnectionsScreen() {
//        loadProjectsScreen();
//    }

    public void loadDatabaseConnectionsScreen(String projectId, String projectName) {
        show(new DatabaseConnections(this, projectId, projectName));
    }

//    public void loadSQLWorkspaceScreen() {
//        loadProjectsScreen();
//    }

    public void loadSQLWorkspaceScreen(String projectId, String projectName, String connectionId, String connectionName) {
        show(new SQLWorkspace(this, projectId, projectName, connectionId, connectionName));
    }

//    public void loadSavedQueriesScreen() {
//        loadProjectsScreen();
//    }

    public void loadSavedQueriesScreen(String projectId, String projectName, String connectionId, String connectionName) {
        show(new SavedQueries(this, projectId, projectName, connectionId, connectionName));
    }

    public void loadPrivateTasksScreen() {
        show(new PrivateTasks(this));
    }

    public void loadMessagesScreen() {
        show(new Messages(this));
    }

    public void loadMessagesScreen(String userId, String fullName) {
        show(new Messages(this, userId, fullName));
    }

    public void loadAIModelsScreen() {
        show(new AIModels(this));
    }

    public void loadCreditsPlansScreen() {
        show(new CreditsPlans(this));
    }

    public void loadPeopleScreen() {
        show(new People(this));
    }

    public void loadSupportScreen(String ticketId) {
        show(new Support(this, ticketId));
    }

    public void loadSupportScreen() {
        show(new Support(this));
    }
}
