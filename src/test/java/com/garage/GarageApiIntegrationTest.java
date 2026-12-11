package com.garage;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class GarageApiIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void endToEndVehicleHistoryAndAssessmentFlow() throws Exception {
        // 1. Register an Audi A5 with CSUA engine and PNE gearbox (matching seeded DB catalogue)
        String vehicleJson = """
                {
                  "vin": "WAUZZZ8T0GA000201",
                  "make": "Audi",
                  "model": "A5",
                  "modelYear": 2016,
                  "engineCode": "CSUA",
                  "gearboxCode": "PNE",
                  "fuelType": "DIESEL",
                  "transmissionType": "MANUAL",
                  "currentMileageKm": 178500
                }
                """;

        MvcResult created = mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vin").value("WAUZZZ8T0GA000201"))
                .andReturn();

        Long vehicleId = extractId(created.getResponse().getContentAsString());

        // 2. Log one recent oil change (leaving other items with limited history)
        String recordJson = """
                {
                  "componentCode": "OIL_CHANGE",
                  "serviceDate": "2026-06-01",
                  "mileageKm": 160000
                }
                """;

        mockMvc.perform(post("/api/vehicles/{id}/service-records", vehicleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recordJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.componentCode").value("OIL_CHANGE"));

        // 3. Request assessment: oil change is overdue (18,500 km > 15,000 km), limited history is flagged,
        //    and CSUA/PNE known issues at 178,500 km are surfaced with source & confidence.
        mockMvc.perform(get("/api/vehicles/{id}/assessment", vehicleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.limitedHistory").value(true))
                .andExpect(jsonPath("$.dueItems.length()").value(greaterThanOrEqualTo(6)))
                .andExpect(jsonPath("$.dueItems[?(@.componentCode=='OIL_CHANGE')].status").value(hasItem("OVERDUE")))
                .andExpect(jsonPath("$.flaggedIssues[?(@.componentCode=='WATER_PUMP')].source").isNotEmpty())
                .andExpect(jsonPath("$.flaggedIssues[?(@.componentCode=='DMF_CLUTCH')].confidence").value(hasItem("HIGH")));
    }

    @Test
    void returnsClearErrorForInvalidVinAndBackwardsMileage() throws Exception {
        String badVinJson = """
                {
                  "vin": "INVALID_O_VIN_123",
                  "make": "BMW",
                  "model": "320d",
                  "modelYear": 2014,
                  "engineCode": "N47",
                  "fuelType": "DIESEL",
                  "transmissionType": "MANUAL",
                  "currentMileageKm": 150000
                }
                """;

        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badVinJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("I, O, or Q")));

        String validVehicleJson = """
                {
                  "vin": "WBA3D320X0F000202",
                  "make": "BMW",
                  "model": "320d",
                  "modelYear": 2014,
                  "engineCode": "N47",
                  "fuelType": "DIESEL",
                  "transmissionType": "MANUAL",
                  "currentMileageKm": 150000
                }
                """;

        MvcResult created = mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validVehicleJson))
                .andExpect(status().isCreated())
                .andReturn();

        Long vehicleId = extractId(created.getResponse().getContentAsString());

        mockMvc.perform(patch("/api/vehicles/{id}/mileage", vehicleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentMileageKm\": 140000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("backwards")));
    }

    @Test
    void supportsAddingNewCarModelDataWithoutChangingCode() throws Exception {
        String newInterval = """
                {
                  "profileKey": "B58",
                  "componentCode": "SPARK_PLUGS",
                  "componentName": "Spark plugs",
                  "everyKm": 60000,
                  "everyMonths": 48,
                  "severity": "RELIABILITY",
                  "source": "BMW service schedule",
                  "confidence": "HIGH"
                }
                """;

        mockMvc.perform(post("/api/catalogue/intervals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newInterval))
                .andExpect(status().isCreated());

        String newIssue = """
                {
                  "profileKey": "B58",
                  "componentCode": "OIL_FILTER_HOUSING",
                  "title": "Plastic oil filter housing coolant leak",
                  "description": "Inspect around the filter housing for coolant seepage.",
                  "typicalFromKm": 80000,
                  "typicalToKm": 150000,
                  "severity": "RELIABILITY",
                  "source": "BMW specialist reports",
                  "confidence": "HIGH"
                }
                """;

        mockMvc.perform(post("/api/catalogue/issues")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newIssue))
                .andExpect(status().isCreated());

        String vehicleJson = """
                {
                  "vin": "WBA5U7C00LF000203",
                  "make": "BMW",
                  "model": "M340i",
                  "modelYear": 2020,
                  "engineCode": "B58",
                  "fuelType": "PETROL",
                  "transmissionType": "AUTOMATIC",
                  "currentMileageKm": 95000
                }
                """;

        MvcResult created = mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson))
                .andExpect(status().isCreated())
                .andReturn();

        Long vehicleId = extractId(created.getResponse().getContentAsString());

        mockMvc.perform(get("/api/vehicles/{id}/assessment", vehicleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dueItems[0].componentCode").value("SPARK_PLUGS"))
                .andExpect(jsonPath("$.flaggedIssues[0].componentCode").value("OIL_FILTER_HOUSING"))
                .andExpect(jsonPath("$.flaggedIssues[0].status").value("CHECK_NOW"));
    }

    @Test
    void exposesOpenApiSpecification() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Garage API"));
    }

    private Long extractId(String json) {
        int start = json.indexOf("\"id\":") + 5;
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) {
            end++;
        }
        return Long.parseLong(json.substring(start, end));
    }
}
