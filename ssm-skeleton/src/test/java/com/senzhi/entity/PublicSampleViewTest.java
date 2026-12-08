package com.senzhi.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;

public class PublicSampleViewTest {
    @Test
    public void exposesOnlyThePublicGalleryFields() {
        PublicSampleView view = new PublicSampleView();
        view.setSampleId(8);
        view.setFileId(21);
        view.setFileUrl("/api/file/21/content");
        view.setMediaType("IMAGE");
        view.setCollectedAt(LocalDateTime.of(2026, 12, 1, 10, 30));

        JsonNode json = new ObjectMapper().valueToTree(view);
        Set<String> keys = new HashSet<>();
        json.fieldNames().forEachRemaining(keys::add);
        assertEquals(new HashSet<>(Arrays.asList("sampleId", "fileUrl", "mediaType", "collectedAtText")), keys);
        assertEquals("/api/file/21/content", json.get("fileUrl").asText());
        assertEquals("2026-12-01 10:30:00", json.get("collectedAtText").asText());
    }
}
