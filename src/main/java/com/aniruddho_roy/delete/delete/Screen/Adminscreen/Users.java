package com.aniruddho_roy.delete.delete.Screen.Adminscreen;

import com.aniruddho_roy.delete.delete.api.UserApi;
import com.aniruddho_roy.delete.delete.ui.ActionButton;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import java.util.HashMap;
import java.util.Map;

class Users extends AdminSection {
    private final String myId;

    Users(String myId) {
        super("Users");
        this.myId = myId;
        actions.getChildren().add(new ActionButton("Create", () -> edit(NEW), true));
    }

    void list() throws Exception {
        JsonNode users = new UserApi().listUsers("", 51, offset);
        for (int i = 0; i < Math.min(50, users.size()); i++) {
            JsonNode user = users.get(i);
            String id = user.required("id").asText();
            String name = user.path("full_name").asText() + " · " + user.path("email").asText();
            HBox line = row(name + (user.path("is_admin").asBoolean() ? " · Admin" : ""),
                    new ActionButton("Edit", () -> edit(user), false));
            if (!myId.equals(id)) line.getChildren().add(deleteButton(name, () -> api.deleteUser(id)));
        }
        pages(users.size());
    }

    private void edit(JsonNode user) {
        startForm();
        String id = user.path("id").asText();
        TextField name = field("Full name", user.path("full_name").asText());
        TextField email = field("Email", user.path("email").asText());
        PasswordField password = new PasswordField();
        body.getChildren().addAll(new Label(user == NEW ? "Password" : "New password (optional)"), password);
        CheckBox admin = check("Administrator", user.path("is_admin").asBoolean());
        admin.setDisable(myId.equals(id));
        formButtons(() -> {
            if (user == NEW) {
                api.createUser(name.getText(), email.getText(), password.getText(), admin.isSelected());
            } else {
                Map<String, Object> values = new HashMap<>(Map.of("full_name", name.getText(),
                        "email", email.getText(), "is_admin", admin.isSelected()));
                if (!password.getText().isEmpty()) values.put("password", password.getText());
                api.updateUser(id, values);
            }
        });
    }
}
