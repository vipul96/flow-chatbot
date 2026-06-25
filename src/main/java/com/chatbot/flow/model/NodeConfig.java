package com.chatbot.flow.model;

import com.chatbot.flow.domain.enums.InputType;
import java.util.ArrayList;
import java.util.List;

public class NodeConfig {

    private List<MenuOption> options = new ArrayList<>();
    private InputType inputType;
    private String contextKey;
    private String actionKey;
    private String conditionKey;
    private String switchFlowCode;
    private Object retryMessage;
    private Integer maxAttempts;

    public List<MenuOption> getOptions() {
        return options;
    }

    public void setOptions(List<MenuOption> options) {
        this.options = options;
    }

    public InputType getInputType() {
        return inputType;
    }

    public void setInputType(InputType inputType) {
        this.inputType = inputType;
    }

    public String getContextKey() {
        return contextKey;
    }

    public void setContextKey(String contextKey) {
        this.contextKey = contextKey;
    }

    public String getActionKey() {
        return actionKey;
    }

    public void setActionKey(String actionKey) {
        this.actionKey = actionKey;
    }

    public String getConditionKey() {
        return conditionKey;
    }

    public void setConditionKey(String conditionKey) {
        this.conditionKey = conditionKey;
    }

    public String getSwitchFlowCode() {
        return switchFlowCode;
    }

    public void setSwitchFlowCode(String switchFlowCode) {
        this.switchFlowCode = switchFlowCode;
    }

    public Object getRetryMessage() {
        return retryMessage;
    }

    public void setRetryMessage(Object retryMessage) {
        this.retryMessage = retryMessage;
    }

    public Integer getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(Integer maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public static class MenuOption {
        private String id;
        private Object label;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public Object getLabel() {
            return label;
        }

        public void setLabel(Object label) {
            this.label = label;
        }
    }
}
