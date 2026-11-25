package com.aniruddho_roy.delete.delete;

import com.aniruddho_roy.delete.delete.Screen.*;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Navigator {
    private final Stage stage;
    private final Scene mainScene;

    public Navigator(Stage stage, Scene mainScene) {
        this.stage = stage;
        this.mainScene = mainScene;
    }

    public void navigate(Scene scene) {
        stage.setScene(scene);
    }

    public void loadMainScreen() {
        navigate(mainScene);
    }

    public void loadAuthScreen() {
        navigate(new Scene(new Auth(this)));
    }

    public void loadDashboardScreen() {
        navigate(new Scene(new Dashboard(this)));
    }

    public void loadAccountScreen() {
        navigate(new Scene(new Account(this)));
    }

    public void loadProjectsScreen() {
        navigate(new Scene(new Projects(this)));
    }

    public void loadProjectDetailsScreen() {
        navigate(new Scene(new ProjectDetails(this)));
    }

    public void loadPullRequestsScreen() {
        navigate(new Scene(new PullRequests(this)));
    }

    public void loadDatabaseConnectionsScreen() {
        navigate(new Scene(new DatabaseConnections(this)));
    }

    public void loadSQLWorkspaceScreen() {
        navigate(new Scene(new SQLWorkspace(this)));
    }

    public void loadSavedQueriesScreen() {
        navigate(new Scene(new SavedQueries(this)));
    }

    public void loadPrivateTasksScreen() {
        navigate(new Scene(new PrivateTasks(this)));
    }

    public void loadMessagesScreen() {
        navigate(new Scene(new Messages(this)));
    }

    public void loadAIModelsScreen() {
        navigate(new Scene(new AIModels(this)));
    }

    public void loadCreditsPlansScreen() {
        navigate(new Scene(new CreditsPlans(this)));
    }

    public void loadPeopleScreen() {
        navigate(new Scene(new People(this)));
    }

    public void loadSupportScreen() {
        navigate(new Scene(new Support(this)));
    }
}
