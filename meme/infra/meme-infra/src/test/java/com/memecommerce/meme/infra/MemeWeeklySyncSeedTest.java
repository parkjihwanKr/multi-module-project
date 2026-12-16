package com.memecommerce.meme.infra;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.meme.port.usecase.request.CreateMemeRequest;
import java.util.HashSet;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MemeWeeklySyncSeedTest {
  @Test
  void seedUsesBackendTextPolicyAndNineAllowedOneRestrictedMeme() throws Exception {
    try (var stream = getClass().getResourceAsStream("/seed-memes.json")) {
      assertNotNull(stream);
      var entries = new ObjectMapper().readTree(stream);
      assertEquals(10, entries.size());
      var ids = new HashSet<String>();
      var names = new HashSet<String>();
      for (int index = 0; index < entries.size(); index++) {
        var entry = entries.get(index);
        String name = entry.get("name").asText();
        String description = entry.get("description").asText();
        assertTrue(name.length() <= 20);
        assertTrue(description.length() <= 100);
        assertTrue(names.add(name));
        assertTrue(ids.add(UUID.fromString(entry.get("id").asText()).toString()));
        boolean allowed = index < 9;
        assertEquals(allowed, entry.get("allowDerivative").asBoolean());
        assertEquals(allowed, entry.get("allowCommercialUse").asBoolean());
        assertDoesNotThrow(() -> CreateMemeRequest.of("weekly-sync-seed", name, description, allowed, allowed));
        // Mock names and descriptions also have to satisfy the same policy.
        assertTrue((name + " (이전)").length() <= 20);
        assertDoesNotThrow(() -> CreateMemeRequest.of("weekly-sync-seed", name + " (이전)",
            "동기화 전 설명. " + description, allowed, allowed));
      }
    }
  }
}
