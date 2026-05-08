package com.wms.modules.master;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wms.modules.auth.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WarehouseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    private String token;

    @BeforeEach
    void setUp() {
        token = jwtService.generateAccessToken(1L, "admin");
    }

    @Test
    void create_warehouse_success() throws Exception {
        Map<String, Object> warehouse = Map.of(
            "warehouseCode", "WH001",
            "warehouseName", "Main Warehouse",
            "warehouseType", "NORMAL",
            "address", "Shanghai",
            "contact", "John",
            "phone", "13800000001"
        );

        mockMvc.perform(post("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(warehouse)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void list_warehouses_with_pagination() throws Exception {
        // Create a warehouse first
        mockMvc.perform(post("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseCode", "WH002",
                    "warehouseName", "Test Warehouse"
                ))))
            .andExpect(status().isOk());

        // List with pagination
        mockMvc.perform(get("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .param("page", "1")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data").exists());
    }

    @Test
    void get_warehouse_by_id() throws Exception {
        // Create
        MvcResult createResult = mockMvc.perform(post("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseCode", "WH003",
                    "warehouseName", "Get Test Warehouse"
                ))))
            .andExpect(status().isOk())
            .andReturn();

        // Get by id
        mockMvc.perform(get("/api/warehouses/1")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void update_warehouse() throws Exception {
        // Create first
        mockMvc.perform(post("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseCode", "WH004",
                    "warehouseName", "Update Test"
                ))))
            .andExpect(status().isOk());

        // Update
        mockMvc.perform(put("/api/warehouses/1")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "id", 1,
                    "warehouseName", "Updated Name"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void delete_warehouse() throws Exception {
        // Create
        mockMvc.perform(post("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseCode", "WH005",
                    "warehouseName", "Delete Test"
                ))))
            .andExpect(status().isOk());

        // Delete
        mockMvc.perform(delete("/api/warehouses/1")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void create_warehouse_without_auth_returns_403() throws Exception {
        mockMvc.perform(post("/api/warehouses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseCode", "WH999",
                    "warehouseName", "No Auth"
                ))))
            .andExpect(status().isForbidden());
    }
}
