package com.iyzipay;

import com.google.gson.ExclusionStrategy;
import com.google.gson.FieldAttributes;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.Set;

public final class GsonProvider {

    private static final Gson DEFAULT_GSON = new Gson();

    private GsonProvider() {
    }

    public static Gson getGson() {
        return DEFAULT_GSON;
    }

    public static Gson getGsonForRequest(Object request) {
        if (request instanceof PartialUpdatable) {
            PartialUpdatable partialUpdatable = (PartialUpdatable) request;
            if (partialUpdatable.isPartialUpdate()) {
                return new GsonBuilder()
                        .serializeNulls()
                        .addSerializationExclusionStrategy(new PartialUpdateExclusionStrategy(partialUpdatable.getModifiedFields()))
                        .create();
            }
        }
        return DEFAULT_GSON;
    }

    private static class PartialUpdateExclusionStrategy implements ExclusionStrategy {

        private final Set<String> modifiedFields;

        PartialUpdateExclusionStrategy(Set<String> modifiedFields) {
            this.modifiedFields = modifiedFields;
        }

        @Override
        public boolean shouldSkipField(FieldAttributes f) {
            return !modifiedFields.contains(f.getName());
        }

        @Override
        public boolean shouldSkipClass(Class<?> clazz) {
            return false;
        }
    }
}
