package com.defensepoint.resourceserver;

import com.defensepoint.resourceserver.dto.PincodeRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PincodeResourceIT {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Test
    void create_and_retrieve_and_count_and_delete() throws Exception {
        PincodeRequest req = new PincodeRequest("1234");
        String body = objectMapper.writeValueAsString(req);
        String location = mockMvc.perform(post("/api/pincode")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pincode").value("1234"));

        mockMvc.perform(get("/api/pincode/count"))
                .andExpect(status().isOk())
                .andExpect(content().string(notNullValue()));

        PincodeRequest upd = new PincodeRequest("5678");
        mockMvc.perform(put(location)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(upd)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pincode").value("5678"));

        mockMvc.perform(get("/api/pincode/search").param("query", "567"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].pincode", hasItem("5678")));

        mockMvc.perform(delete(location))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(location))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicate_create_returns_conflict() throws Exception {
        PincodeRequest req = new PincodeRequest("7777");
        String json = objectMapper.writeValueAsString(req);

        mockMvc.perform(post("/api/pincode")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/pincode")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict());
    }

    @Test
    void invalid_payload_returns_400() throws Exception {
        PincodeRequest req = new PincodeRequest("12ab");
        mockMvc.perform(post("/api/pincode")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }
}
