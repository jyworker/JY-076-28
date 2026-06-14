package com.iyzipay;

import com.google.gson.Gson;
import com.iyzipay.request.IyziLinkSaveRequest;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class IyziLinkPartialUpdateConcurrentTest {

    @Test
    public void should_support_sequential_partial_updates() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setPartialUpdate(true);
        request.setConversationId("conv-seq-001");
        request.setLocale("tr");
        request.setName("initial-name");
        request.setPrice(BigDecimal.ONE);

        Gson gson = GsonProvider.getGsonForRequest(request);
        String json = gson.toJson(request);

        assertTrue(json.contains("\"name\":\"initial-name\""));
        assertTrue(json.contains("\"price\""));
        assertFalse(json.contains("description"));
        assertFalse(json.contains("soldLimit"));
        assertEquals(4, request.getModifiedFields().size());
    }

    @Test
    public void should_correctly_track_all_field_types() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setPartialUpdate(true);

        request.setName("test");
        request.setDescription("desc");
        request.setBase64EncodedImage("img");
        request.setPrice(BigDecimal.TEN);
        request.setCurrency("TRY");
        request.setAddressIgnorable(true);
        request.setSoldLimit(100);
        request.setInstallmentRequested(false);

        Set<String> modified = request.getModifiedFields();
        assertTrue(modified.contains("name"));
        assertTrue(modified.contains("description"));
        assertTrue(modified.contains("base64EncodedImage"));
        assertTrue(modified.contains("price"));
        assertTrue(modified.contains("currency"));
        assertTrue(modified.contains("addressIgnorable"));
        assertTrue(modified.contains("soldLimit"));
        assertTrue(modified.contains("installmentRequested"));
        assertEquals(8, modified.size());

        Gson gson = GsonProvider.getGsonForRequest(request);
        String json = gson.toJson(request);

        assertTrue(json.contains("\"name\":\"test\""));
        assertTrue(json.contains("\"description\":\"desc\""));
        assertTrue(json.contains("\"encodedImageFile\":\"img\""));
        assertTrue(json.contains("\"price\""));
        assertTrue(json.contains("\"currencyCode\":\"TRY\""));
        assertTrue(json.contains("\"addressIgnorable\":true"));
        assertTrue(json.contains("\"soldLimit\":100"));
        assertTrue(json.contains("\"installmentRequested\":false"));
    }

    @Test
    public void should_mix_null_and_non_null_fields_in_partial_update() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setPartialUpdate(true);

        request.setName("keep-name");
        request.setDescription(null);
        request.setPrice(BigDecimal.TEN);
        request.setSoldLimit(null);

        Gson gson = GsonProvider.getGsonForRequest(request);
        String json = gson.toJson(request);

        assertTrue(json.contains("\"name\":\"keep-name\""));
        assertTrue(json.contains("\"description\":null"));
        assertTrue(json.contains("\"price\""));
        assertTrue(json.contains("\"soldLimit\":null"));
        assertFalse(json.contains("currencyCode"));
        assertFalse(json.contains("addressIgnorable"));
    }

    @Test
    public void should_clear_field_and_update_another_in_same_request() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setPartialUpdate(true);

        request.setDescription(null);
        request.setPrice(new BigDecimal("19.99"));

        Gson gson = GsonProvider.getGsonForRequest(request);
        String json = gson.toJson(request);

        assertTrue(json.contains("\"description\":null"));
        assertTrue(json.contains("\"price\""));
        assertTrue(new BigDecimal("19.99").compareTo(new BigDecimal(json.replaceAll(".*\"price\":([0-9.]+).*", "$1"))) == 0);
    }

    @Test
    public void should_not_break_with_null_values_for_boolean_fields() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setPartialUpdate(true);

        request.setAddressIgnorable(null);
        request.setInstallmentRequested(null);

        Gson gson = GsonProvider.getGsonForRequest(request);
        String json = gson.toJson(request);

        assertTrue(json.contains("\"addressIgnorable\":null"));
        assertTrue(json.contains("\"installmentRequested\":null"));
    }

    @Test
    public void should_handle_concurrent_setter_calls() throws InterruptedException {
        final int threadCount = 10;
        final int iterationsPerThread = 100;
        final IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setPartialUpdate(true);

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        final CountDownLatch latch = new CountDownLatch(threadCount);
        final AtomicInteger errorCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            final int threadIndex = i;
            executor.submit(new Runnable() {
                @Override
                public void run() {
                    try {
                        for (int j = 0; j < iterationsPerThread; j++) {
                            request.setName("name-" + threadIndex + "-" + j);
                            request.setDescription("desc-" + threadIndex + "-" + j);
                            request.setPrice(new BigDecimal(threadIndex + "." + j));
                            request.setSoldLimit(threadIndex * j);
                            request.setAddressIgnorable(threadIndex % 2 == 0);
                            request.setInstallmentRequested(threadIndex % 2 == 1);
                            request.setCurrency("CUR" + threadIndex);
                            request.setBase64EncodedImage("img" + j);
                        }
                    } catch (Exception e) {
                        errorCount.incrementAndGet();
                    } finally {
                        latch.countDown();
                    }
                }
            });
        }

        latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        assertEquals(0, errorCount.get());

        Set<String> modified = request.getModifiedFields();
        assertTrue(modified.contains("name"));
        assertTrue(modified.contains("description"));
        assertTrue(modified.contains("price"));
        assertTrue(modified.contains("soldLimit"));
        assertTrue(modified.contains("addressIgnorable"));
        assertTrue(modified.contains("installmentRequested"));
        assertTrue(modified.contains("currency"));
        assertTrue(modified.contains("base64EncodedImage"));

        Gson gson = GsonProvider.getGsonForRequest(request);
        String json = gson.toJson(request);

        assertNotNull(json);
        assertTrue(json.length() > 0);
    }

    @Test
    public void should_consistently_serialize_same_request_multiple_times() {
        IyziLinkSaveRequest request = new IyziLinkSaveRequest();
        request.setPartialUpdate(true);
        request.setName("consistent");
        request.setDescription(null);
        request.setPrice(BigDecimal.ONE);

        Gson gson = GsonProvider.getGsonForRequest(request);

        List<String> jsons = new ArrayList<String>();
        for (int i = 0; i < 10; i++) {
            jsons.add(gson.toJson(request));
        }

        String first = jsons.get(0);
        for (String json : jsons) {
            assertEquals(first, json);
        }
    }

    @Test
    public void should_work_with_gson_provider_for_non_partial_updatable() {
        Object nonPartial = new Object();
        Gson gson = GsonProvider.getGsonForRequest(nonPartial);
        assertNotNull(gson);
        String json = gson.toJson(new SimpleObj("test", 42));
        assertTrue(json.contains("\"name\":\"test\""));
        assertTrue(json.contains("\"value\":42"));
    }

    @Test
    public void should_work_with_null_request() {
        Gson gson = GsonProvider.getGsonForRequest(null);
        assertNotNull(gson);
    }

    private static class SimpleObj {
        String name;
        int value;

        SimpleObj(String name, int value) {
            this.name = name;
            this.value = value;
        }
    }
}
