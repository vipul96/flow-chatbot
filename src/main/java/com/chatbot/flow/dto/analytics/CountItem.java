package com.chatbot.flow.dto.analytics;

public class CountItem {

    private String label;
    private long count;

    public CountItem() {
    }

    public CountItem(String label, long count) {
        this.label = label;
        this.count = count;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public long getCount() {
        return count;
    }

    public void setCount(long count) {
        this.count = count;
    }
}
