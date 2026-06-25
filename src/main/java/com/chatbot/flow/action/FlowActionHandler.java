package com.chatbot.flow.action;

import java.util.Map;

public interface FlowActionHandler {

    String getActionKey();

    void execute(Map<String, Object> context);
}
