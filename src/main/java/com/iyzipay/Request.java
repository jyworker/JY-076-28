package com.iyzipay;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class Request implements PartialUpdatable {

    private String locale;
    private String conversationId;
    private transient Set<String> modifiedFields = new HashSet<String>();
    private transient boolean partialUpdate = false;

    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
        modifiedFields.add("locale");
    }

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
        modifiedFields.add("conversationId");
    }

    @Override
    public Set<String> getModifiedFields() {
        return Collections.unmodifiableSet(modifiedFields);
    }

    protected void markFieldModified(String fieldName) {
        modifiedFields.add(fieldName);
    }

    @Override
    public boolean isPartialUpdate() {
        return partialUpdate;
    }

    @Override
    public void setPartialUpdate(boolean partialUpdate) {
        this.partialUpdate = partialUpdate;
    }

    @Override
    public String toString() {
        return new ToStringRequestBuilder(this)
                .append("locale", locale)
                .append("conversationId", conversationId)
                .toString();
    }
}
