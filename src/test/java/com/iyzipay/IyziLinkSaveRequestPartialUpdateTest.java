package com.iyzipay;

import com.google.gson.Gson;
import com.iyzipay.request.IyziLinkSaveRequest;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.Assert.*;

public class IyziLinkSaveRequestPartialUpdateTest {

    @Test
    public void should_track_modified_fields_when_setters_called() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();

        assertTrue(request.getModifiedFields().isEmpty());

        request.setName("test-name");
        Set<String> modified = request.getModifiedFields();
        assertTrue(modified.contains("name"));
        assertEquals(1, modified.size());

        request.setPrice(BigDecimal.TEN);
        modified = request.getModifiedFields();
        assertTrue(modified.contains("name"));
        assertTrue(modified.contains("price"));
        assertEquals(2, modified.size());
    }

    @Test
    public void should_track_parent_class_fields() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();

        request.setLocale("tr");
        request.setConversationId("conv-123");

        Set<String> modified = request.getModifiedFields();
        assertTrue(modified.contains("locale"));
        assertTrue(modified.contains("conversationId"));
        assertEquals(2, modified.size());
    }

    @Test
    public void should_serialize_only_modified_fields_in_partial_update_mode() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setName("test-name");
        request.setPrice(new BigDecimal("29.99"));
        request.setPartialUpdate(true);

        Gson gson = GsonProvider.getGsonForRequest(request);
        String json = gson.toJson(request);

        assertTrue(json.contains("\"name\":\"test-name\""));
        assertTrue(json.contains("\"price\""));
        assertFalse(json.contains("description"));
        assertFalse(json.contains("encodedImageFile"));
        assertFalse(json.contains("currencyCode"));
        assertFalse(json.contains("addressIgnorable"));
    }

    @Test
    public void should_serialize_explicit_null_in_partial_update_mode() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setName("test-name");
        request.setDescription(null);
        request.setPartialUpdate(true);

        Gson gson = GsonProvider.getGsonForRequest(request);
        String json = gson.toJson(request);

        assertTrue(json.contains("\"name\":\"test-name\""));
        assertTrue(json.contains("\"description\":null"));
    }

    @Test
    public void should_not_serialize_unmodified_fields_in_partial_update_mode() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setPartialUpdate(true);

        Gson gson = GsonProvider.getGsonForRequest(request);
        String json = gson.toJson(request);

        assertEquals("{}", json);
    }

    @Test
    public void should_use_default_gson_when_partial_update_disabled() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setName("test-name");
        request.setDescription(null);
        request.setPartialUpdate(false);

        Gson gson = GsonProvider.getGsonForRequest(request);
        String json = gson.toJson(request);

        assertTrue(json.contains("\"name\":\"test-name\""));
        assertFalse(json.contains("description"));
    }

    @Test
    public void should_support_minimal_single_field_update() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setConversationId("conv-001");
        request.setPrice(new BigDecimal("99.99"));
        request.setPartialUpdate(true);

        Gson gson = GsonProvider.getGsonForRequest(request);
        String json = gson.toJson(request);

        assertTrue(json.contains("\"price\""));
        assertTrue(json.contains("\"conversationId\""));
        assertFalse(json.contains("name"));
        assertFalse(json.contains("description"));
        assertFalse(json.contains("currencyCode"));
    }

    @Test
    public void should_serialize_empty_string_when_explicitly_set() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setName("test-name");
        request.setDescription("");
        request.setPartialUpdate(true);

        Gson gson = GsonProvider.getGsonForRequest(request);
        String json = gson.toJson(request);

        assertTrue(json.contains("\"description\":\"\""));
    }

    @Test
    public void should_have_consistent_json_between_http_and_auth() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setLocale("tr");
        request.setConversationId("conv-123");
        request.setName("consistency-test");
        request.setPrice(BigDecimal.ONE);
        request.setDescription(null);
        request.setPartialUpdate(true);

        Gson gson = GsonProvider.getGsonForRequest(request);
        String httpJson = gson.toJson(request);

        String authJson = GsonProvider.getGsonForRequest(request).toJson(request);

        assertEquals(httpJson, authJson);
    }

    @Test
    public void should_support_backward_compatibility_mode() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setName("test");
        request.setDescription(null);
        request.setSoldLimit(null);

        assertFalse(request.isPartialUpdate());

        Gson gson = GsonProvider.getGsonForRequest(request);
        String json = gson.toJson(request);

        assertTrue(json.contains("\"name\":\"test\""));
        assertFalse(json.contains("description"));
        assertFalse(json.contains("soldLimit"));
    }

    @Test
    public void should_toggle_partial_update_mode() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setName("test");
        request.setDescription(null);

        assertFalse(request.isPartialUpdate());
        String defaultJson = GsonProvider.getGsonForRequest(request).toJson(request);
        assertFalse(defaultJson.contains("description"));

        request.setPartialUpdate(true);
        assertTrue(request.isPartialUpdate());
        String partialJson = GsonProvider.getGsonForRequest(request).toJson(request);
        assertTrue(partialJson.contains("\"description\":null"));

        request.setPartialUpdate(false);
        assertFalse(request.isPartialUpdate());
        String backToDefaultJson = GsonProvider.getGsonForRequest(request).toJson(request);
        assertFalse(backToDefaultJson.contains("description"));
    }

    @Test
    public void should_return_unmodifiable_modified_fields_set() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setName("test");

        Set<String> modifiedFields = request.getModifiedFields();

        try {
            modifiedFields.add("new-field");
            fail("Should throw UnsupportedOperationException");
        } catch (UnsupportedOperationException e) {
            // expected
        }
    }

    @Test
    public void should_not_duplicate_field_in_modified_set() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();

        request.setName("first");
        request.setName("second");
        request.setName("third");

        Set<String> modified = request.getModifiedFields();
        int count = 0;
        for (String field : modified) {
            if ("name".equals(field)) {
                count++;
            }
        }
        assertEquals(1, count);
    }
}
