package rs.vozni355.b.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import rs.vozni355.b.domain.VehicleCategory;
import rs.vozni355.b.domain.VehicleStatus;
import rs.vozni355.b.service.ConflictException;
import rs.vozni355.b.service.ResourceNotFoundException;
import rs.vozni355.b.service.VehicleService;
import rs.vozni355.b.web.dto.VehicleResponse;

/** Web layer only: service is mocked, we check status codes, validation and the error format. */
@WebMvcTest(VehicleController.class)
class VehicleControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private VehicleService vehicleService;

    @Test
    void missingVehicleGivesProblemDetail404() throws Exception {
        when(vehicleService.get(99L)).thenThrow(new ResourceNotFoundException("Vehicle 99 not found"));

        mvc.perform(get("/api/vehicles/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Vehicle 99 not found"))
                .andExpect(jsonPath("$.instance").value("/api/vehicles/99"));
    }

    @Test
    void invalidBodyIsRejectedBeforeTheService() throws Exception {
        String body = """
                {"registration": "", "make": "Fiat", "model": "Tipo", "productionYear": 1900,
                 "category": "CAR", "dailyRate": 0}
                """;
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("registration")))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("productionYear")));
        verifyNoInteractions(vehicleService);
    }

    @Test
    void unknownEnumInBodyIs400() throws Exception {
        String body = """
                {"registration": "X-355", "make": "Fiat", "model": "Tipo", "productionYear": 2020,
                 "category": "SPACESHIP", "dailyRate": 10}
                """;
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownStatusFilterIs400() throws Exception {
        mvc.perform(get("/api/vehicles").param("status", "FLYING"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tooLargePageSizeIs400() throws Exception {
        mvc.perform(get("/api/vehicles").param("size", "1000"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void conflictFromServiceIs409() throws Exception {
        when(vehicleService.create(any())).thenThrow(new ConflictException("Fleet capacity of 15 vehicles is reached"));
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content(validBody()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Fleet capacity of 15 vehicles is reached"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        when(vehicleService.create(any())).thenReturn(new VehicleResponse(42, "WM-355-01", "Fiat", "Tipo", 2024,
                VehicleCategory.CAR, VehicleStatus.AVAILABLE, 0, 0, 10000, new BigDecimal("4000.00"), 0));

        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content(validBody()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/vehicles/42")))
                .andExpect(jsonPath("$.registration").value("WM-355-01"));
    }

    private static String validBody() {
        return """
                {"registration": "WM-355-01", "make": "Fiat", "model": "Tipo", "productionYear": 2024,
                 "category": "CAR", "dailyRate": 4000.00}
                """;
    }
}
