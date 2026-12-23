package com.eln.cloudplatform.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CloudPlatformApiIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    private JsonNode postJson(String path, String body, int expectedStatus) throws Exception {
        MvcResult result = mockMvc.perform(post(path)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus))
                .andReturn();
        String content = result.getResponse().getContentAsString();
        return content.isBlank() ? null : objectMapper.readTree(content);
    }

    @Test
    void tenantDeploymentUsageAndCostFlow() throws Exception {
        String name = "acme-" + UUID.randomUUID();
        JsonNode tenant = postJson("/api/tenants",
                "{\"name\":\"" + name + "\",\"planTier\":\"PRO\"}", 201);
        long tenantId = tenant.get("id").asLong();

        JsonNode deployment = postJson("/api/deployments",
                "{\"tenantId\":" + tenantId + ",\"regionCode\":\"ca-central-1\","
                        + "\"instanceName\":\"api\",\"type\":\"COMPUTE\","
                        + "\"sizeTier\":\"MEDIUM\",\"version\":\"2.0.0\"}", 201);
        org.junit.jupiter.api.Assertions.assertEquals("SUCCEEDED",
                deployment.get("status").asText());
        long instanceId = deployment.get("instanceId").asLong();

        mockMvc.perform(get("/api/instances/" + instanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("RUNNING"))
                .andExpect(jsonPath("$.regionCode").value("ca-central-1"));

        mockMvc.perform(get("/api/tenants/" + tenantId + "/quota"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsed").value(1))
                .andExpect(jsonPath("$.totalLimit").value(20));

        postJson("/api/usage", "{\"instanceId\":" + instanceId
                + ",\"metric\":\"REQUESTS\",\"quantity\":500000}", 201);

        mockMvc.perform(get("/api/tenants/" + tenantId + "/usage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalByMetric.REQUESTS").value(500000.0));

        // COMPUTE MEDIUM: 0.05*2*730 = 73.0 ; 500k requests * 0.000002 = 1.0
        mockMvc.perform(get("/api/tenants/" + tenantId + "/cost-estimate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instancesMonthlyEstimate").value(73.0))
                .andExpect(jsonPath("$.usageCostTotal").value(1.0))
                .andExpect(jsonPath("$.totalMonthlyEstimate").value(74.0));

        mockMvc.perform(post("/api/instances/" + instanceId + "/stop"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("STOPPED"));
        mockMvc.perform(post("/api/instances/" + instanceId + "/stop"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").exists());
        mockMvc.perform(post("/api/instances/" + instanceId + "/start"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("RUNNING"));
    }

    @Test
    void quotaViolationReturns409() throws Exception {
        String name = "free-" + UUID.randomUUID();
        JsonNode tenant = postJson("/api/tenants",
                "{\"name\":\"" + name + "\",\"planTier\":\"FREE\"}", 201);
        long tenantId = tenant.get("id").asLong();
        String[] types = {"COMPUTE", "STORAGE", "QUEUE"};
        for (int i = 0; i < types.length; i++) {
            postJson("/api/deployments", "{\"tenantId\":" + tenantId
                    + ",\"regionCode\":\"us-east-1\",\"instanceName\":\"i" + i
                    + "\",\"type\":\"" + types[i]
                    + "\",\"sizeTier\":\"SMALL\",\"version\":\"1.0.0\"}", 201);
        }
        mockMvc.perform(post("/api/deployments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tenantId\":" + tenantId
                                + ",\"regionCode\":\"us-east-1\",\"instanceName\":\"extra\""
                                + ",\"type\":\"CACHE\",\"sizeTier\":\"SMALL\""
                                + ",\"version\":\"1.0.0\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void validationAndNotFoundErrors() throws Exception {
        mockMvc.perform(post("/api/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"planTier\":\"PRO\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/tenants/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
        mockMvc.perform(get("/api/regions/nope-1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void seededDataAndStatsAreAvailable() throws Exception {
        mockMvc.perform(get("/api/regions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(greaterThanOrEqualTo(4)));
        mockMvc.perform(get("/api/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantCount").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.regions.length()").value(greaterThanOrEqualTo(4)));
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/api/pricing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instanceHourlyRates.COMPUTE.SMALL").value(0.05));
    }

    @Test
    void instanceFilteringAndPagination() throws Exception {
        mockMvc.perform(get("/api/instances").param("state", "RUNNING")
                        .param("type", "COMPUTE").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
        mockMvc.perform(get("/api/deployments").param("status", "SUCCEEDED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }
}
