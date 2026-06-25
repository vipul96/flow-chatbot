package com.chatbot.flow.action;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class FlowActionRegistry {

    private final Map<String, FlowActionHandler> handlers;

    public FlowActionRegistry(List<FlowActionHandler> handlerList) {
        this.handlers = handlerList.stream()
                .collect(Collectors.toMap(FlowActionHandler::getActionKey, Function.identity()));
    }

    public void execute(String actionKey, Map<String, Object> context) {
        FlowActionHandler handler = handlers.get(actionKey);
        if (handler == null) {
            throw new IllegalStateException("No handler registered for action: " + actionKey);
        }
        handler.execute(context);
    }
}
