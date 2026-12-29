package dev.warindustry.core.command;

import java.util.List;

public record ReloadResult(boolean success, List<String> messages) {

    public ReloadResult {
        messages = List.copyOf(messages);
    }
}
