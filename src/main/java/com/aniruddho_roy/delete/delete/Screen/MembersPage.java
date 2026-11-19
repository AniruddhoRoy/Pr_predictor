package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class MembersPage extends VBox {
    final Main app; final JsonNode project; final String path;
    final TableView<JsonNode> members = table("Name", "full_name", "Email", "email", "Joined", "joined_at");
    final TableView<JsonNode> codes = table("Code", "code", "Status", "status");
    public MembersPage(Main app, JsonNode project) {
        this.app = app; this.project = project; path = "/projects/" + id(project);
        var content = page("Members", "The project owner manages the team.", bar(button("Refresh", this::reload)), members);
        if (text(project, "owner_id").equals(app.userId())) {
            content.getChildren().addAll(bar(primary("Find and add a member", () -> {
                var find = new Form("Find a user"); find.text("q", "Name or email", "", true);
                find.show().ifPresent(search -> app.call(this, () -> app.api.get(path + "/users?q=" + encode(text(search, "q"))), users -> {
                    if (users.isEmpty()) { info("No matches", "No matching users outside this project were found."); return; }
                    var f = new Form("Add member"); f.choice("user_id", "User", users, "full_name", "", false);
                    f.show().ifPresent(d -> app.call(this, () -> app.api.post(path + "/members", d), n -> reload()));
                }));
            }), button("Remove member", () -> {
                var member = selected(members); if (member == null) return;
                if (text(member, "user_id").equals(text(project, "owner_id"))) { info("Project manager", "The owner cannot be removed."); return; }
                if (confirm("Remove " + text(member, "full_name") + " from the project?"))
                    app.call(this, () -> app.api.delete(path + "/members/" + text(member, "user_id")), n -> reload());
            })), label("Joining codes", "heading"), codes,
            bar(primary("Create code", () -> editCode(null)), button("Edit code", () -> {
                var code = selected(codes); if (code != null) editCode(code);
            }), button("Copy code", () -> {
                var code = selected(codes); if (code == null) return;
                var value = new ClipboardContent(); value.putString(text(code, "code")); Clipboard.getSystemClipboard().setContent(value);
            })));
        }
        getChildren().add(content); reload();
    }
    void reload() {
        app.call(members, () -> app.api.get(path + "/members"), n -> rows(members, n));
        if (text(project, "owner_id").equals(app.userId()))
            app.call(codes, () -> app.api.get(path + "/join-codes"), n -> rows(codes, n));
    }
    void editCode(JsonNode code) {
        var f = new Form(code == null ? "Create joining code" : "Edit joining code");
        f.text("code", "Code to share", text(code, "code"), true);
        f.choice("status", "Status", code == null ? "active" : text(code, "status"), "active", "inactive");
        f.show().ifPresent(d -> app.call(codes, () -> code == null ? app.api.post(path + "/join-codes", d)
                : app.api.put(path + "/join-codes/" + id(code), d), n -> reload()));
    }
}
