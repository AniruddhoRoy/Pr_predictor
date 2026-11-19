package com.aniruddho_roy.delete.delete.Screen;

import com.aniruddho_roy.delete.delete.Main;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import static com.aniruddho_roy.delete.delete.Backend.Api.*;
import static com.aniruddho_roy.delete.delete.additional.Constants.*;
import static com.aniruddho_roy.delete.delete.Screen.Ui.*;

public class DirectoryPage extends VBox {
    private int offset;
    public DirectoryPage(Main app) {
        var people = table("Name", "full_name", "Email", "email");
        var search = new TextField(); search.setPromptText("Search name or email");
        Runnable load = () -> app.call(people, () -> app.api.get("/user?q=" + encode(search.getText()) + "&limit=" + PAGE_SIZE + "&offset=" + offset), n -> rows(people, n));
        var next = button("Next", () -> { if (people.getItems().size() == PAGE_SIZE) { offset += PAGE_SIZE; load.run(); } });
        var previous = button("Previous", () -> { offset = Math.max(0, offset - PAGE_SIZE); load.run(); });
        Runnable find = () -> { offset = 0; load.run(); };
        search.setOnAction(e -> find.run());
        getChildren().add(page("People", "Find a teammate and start a direct conversation.",
                bar(search, button("Search", find)), people,
                bar(primary("Message selected user", () -> {
                    var person = selected(people); if (person == null) return;
                    if (id(person).equals(app.userId())) { info("Choose a teammate", "Select someone other than yourself."); return; }
                    app.navigate("Messages", () -> new MessagesPage(app, person));
                }), previous, next)));
        load.run();
    }
}
