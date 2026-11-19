package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.layout.VBox;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;

public class ProjectMessagesPage extends VBox {
    final Main app;
    final MessageThread thread;
    public ProjectMessagesPage(Main app, JsonNode project) {
        this.app = app; thread = new MessageThread(app);
        thread.setPrefHeight(420); thread.messages.setPrefHeight(220);
        thread.open("/conversation/projects/" + id(project) + "/messages", text(project, "name"),
                "Project conversation · visible to all project members");
        getChildren().add(thread);
    }
    void startPolling() { app.poll(thread::refresh); }
}
