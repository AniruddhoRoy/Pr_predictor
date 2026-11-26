package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Navigator;
import com.aniruddho_roy.delete.delete.api.LlmApi;
import com.aniruddho_roy.delete.delete.api.ProjectApi;
import com.aniruddho_roy.delete.delete.api.UserApi;
import com.aniruddho_roy.delete.delete.ui.*;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import static com.aniruddho_roy.delete.delete.additional.Constants.*;

public class PullRequestAnalysis extends BaseScreen {
    private record Model(String id, String name, int cost) {
        @Override public String toString() { return name + " (" + cost + " credits)"; }
    }

    private final String projectId;
    private final String repoId;
    private final int number;
    private final Card content = new Card();
    private final ComboBox<Model> models = new ComboBox<>();
    private final ActionButton run = new ActionButton("Run analysis", this::analyze, true);
    private final HBox choices = new HBox(8, models, run);
    private final Label error = new Label();

    public PullRequestAnalysis(Navigator navigator, String projectId, String repoId, String repoName,
                               int number, String prTitle, Runnable returnToList) {
        super(navigator);
        this.projectId = projectId;
        this.repoId = repoId;
        this.number = number;
        ((Sidebar) getLeft()).setActive("Projects");

        ActionButton back = new ActionButton("Back to pull requests", returnToList, false);
        back.setId("pr-analysis-back");
        Label title = new Label("#" + number + " " + prTitle);
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 26; -fx-font-weight: bold; -fx-text-fill: " + COLORS.get("text") + ";");
        models.setId("pr-analysis-model");
        run.setId("pr-analysis-run");
        error.setId("pr-analysis-error");
        error.setStyle("-fx-text-fill: " + COLORS.get("error") + ";");
        error.setWrapText(true);
        VBox.setVgrow(content, Priority.ALWAYS);
        VBox page = new VBox(14, back, new Label(repoName + " · Pull request analysis"), title, content);
        page.setPadding(new Insets(28));
        setCenter(page);
        loadModels();
    }

    private void loading(String text) {
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setId("pr-analysis-loader");
        spinner.setPrefSize(30, 30);
        Label status = new Label(text);
        status.setId("pr-analysis-status");
        HBox row = new HBox(12, spinner, status);
        row.setAlignment(Pos.CENTER_LEFT);
        content.getChildren().setAll(row);
    }

    private void loadModels() {
        loading("Loading AI models…");
        Thread.startVirtualThread(() -> {
            try {
                JsonNode available = new LlmApi().listModels();
                Platform.runLater(() -> {
                    models.getItems().clear();
                    for (JsonNode model : available) {
                        if (model.path("is_active").asBoolean()) {
                            int cost = model.path("is_shared").asBoolean() ? SHARED_MODEL_CREDIT_COST : 0;
                            models.getItems().add(new Model(model.path("id").asText(), model.path("name").asText(), cost));
                        }
                    }
                    if (models.getItems().isEmpty()) {
                        modelError("No active AI models available.");
                        return;
                    }
                    models.getSelectionModel().selectFirst();
                    content.getChildren().setAll(new Label("Choose an AI model"), choices);
                });
            } catch (Exception failure) {
                Platform.runLater(() -> modelError(reason(failure)));
            }
        });
    }

    private void modelError(String text) {
        error.setText(text);
        content.getChildren().setAll(error, new ActionButton("Reload models", this::loadModels, false));
    }

    private void analyze() {
        Model model = models.getValue();
        if (model == null || run.isDisabled()) return;
        run.setDisable(true);
        loading("Analyzing pull request…");
        Thread.startVirtualThread(() -> {
            try {
                if (model.cost() > 0 && new UserApi().myCredits().path("usage_limit").asInt() < model.cost()) {
                    Platform.runLater(() -> analysisError("This analysis requires " + model.cost() + " AI credits."));
                    return;
                }
                JsonNode result = new ProjectApi().analyzePullRequest(projectId, repoId, number, model.id());
                Platform.runLater(() -> showResult(result));
            } catch (Exception failure) {
                Platform.runLater(() -> analysisError(reason(failure)));
            }
        });
    }

    private void analysisError(String text) {
        error.setText(text);
        run.setDisable(false);
        content.getChildren().setAll(error, choices);
    }

    private void showResult(JsonNode result) {
        Label status = new Label("Analysis complete · " + result.path("cost").asInt() + " credits used");
        status.setId("pr-analysis-status");
        TextArea analysis = new TextArea(result.path("analysis").asText());
        for (JsonNode warning : result.path("warnings")) analysis.appendText("\n\n" + warning.asText());
        analysis.setId("pulls-result");
        analysis.setWrapText(true);
        analysis.setEditable(false);
        VBox.setVgrow(analysis, Priority.ALWAYS);
        content.getChildren().setAll(status, analysis);
    }

    private String reason(Exception failure) {
        String message = failure.getMessage();
        return message == null || message.isBlank() ? "Could not complete the request." : message;
    }
}
