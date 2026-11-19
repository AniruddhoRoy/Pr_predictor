package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.function.Supplier;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class ProjectPage extends VBox {
    public ProjectPage(Main app, JsonNode project) {
        boolean owner = text(project, "owner_id").equals(app.userId());
        var controls = bar(button("All projects", () -> app.show(() -> new ProjectsPage(app))));
        if (owner) controls.getChildren().addAll(button("Edit project", () -> ProjectsPage.edit(app, project,
                n -> app.show(() -> new ProjectPage(app, n)))), button("Delete project", () -> {
            if (confirm("Delete this project and all of its tasks, messages, repositories, database settings, saved queries, and run history?"))
                app.call(this, () -> app.api.delete("/projects/" + id(project)), n -> app.show(() -> new ProjectsPage(app)));
        }));
        var tabs = new TabPane();
        tabs.getTabs().addAll(tab("Tasks", () -> new TasksPage(app, project)),
                tab("Members", () -> new MembersPage(app, project)),
                tab("Repositories", () -> new RepositoriesPage(app, project)),
                tab("Database & SQL", () -> new QueriesPage(app, project)));
        getChildren().add(page(text(project, "name"), text(project, "description")
                + (owner ? "\nYou are the project manager." : "\nYou are a project member."), controls, tabs));
    }
    static Tab tab(String name, Supplier<Node> content) {
        var tab = new Tab(name); tab.setClosable(false);
        tab.setOnSelectionChanged(e -> { if (tab.isSelected() && tab.getContent() == null) tab.setContent(content.get()); });
        return tab;
    }
}
