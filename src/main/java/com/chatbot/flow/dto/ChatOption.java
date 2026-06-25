package com.chatbot.flow.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Selectable menu option")
public class ChatOption {

    @Schema(example = "MOBILE")
    private String id;

    @Schema(example = "Mobile Number")
    private String label;

    public ChatOption() {
    }

    public ChatOption(String id, String label) {
        this.id = id;
        this.label = label;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }
}
