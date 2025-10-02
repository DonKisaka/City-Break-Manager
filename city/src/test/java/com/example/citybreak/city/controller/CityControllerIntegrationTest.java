package com.example.citybreak.city.controller;

import com.example.citybreak.city.model.City;
import com.example.citybreak.city.model.User;
import com.example.citybreak.city.repository.CityRepository;
import com.example.citybreak.city.repository.UserRepository;
import com.example.citybreak.city.service.AuthenticationService;
import com.example.citybreak.city.dto.CreateUserDto;
import com.example.citybreak.city.dto.AuthenticationResponseDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(locations = "classpath:application-test.properties")
public class CityControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CityRepository cityRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthenticationService authenticationService;

    private String jwtToken;
    private User testUser;

    @BeforeEach
    public void setUp() {
        // Clean up
        cityRepository.deleteAll();
        userRepository.deleteAll();

        // Create a test user and get JWT token
        CreateUserDto createUserDto = new CreateUserDto(
                "test@example.com",
                "password123",
                "testuser"
        );
        
        AuthenticationResponseDto response = authenticationService.signup(createUserDto);
        jwtToken = response.token();
        testUser = userRepository.findByEmail("test@example.com").orElseThrow();
    }

    @Test
    public void testCreateCity_ShouldReturn201Created() throws Exception {
        // Given
        City newCity = new City();
        newCity.setName("Paris");
        newCity.setCountry("France");
        newCity.setDetails("City of Light");

        // When & Then
        MvcResult result = mockMvc.perform(post("/api/v1/cities")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newCity)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Paris"))
                .andExpect(jsonPath("$.country").value("France"))
                .andExpect(jsonPath("$.details").value("City of Light"))
                .andReturn();

        // Verify city was saved in database
        assertThat(cityRepository.findByUserId(testUser.getId())).hasSize(1);
        City savedCity = cityRepository.findByUserId(testUser.getId()).get(0);
        assertThat(savedCity.getName()).isEqualTo("Paris");
        assertThat(savedCity.getCountry()).isEqualTo("France");
        assertThat(savedCity.getDetails()).isEqualTo("City of Light");
    }

    @Test
    public void testCreateCity_WithoutAuthentication_ShouldReturn403() throws Exception {
        // Given
        City newCity = new City();
        newCity.setName("Paris");
        newCity.setCountry("France");

        // When & Then
        mockMvc.perform(post("/api/v1/cities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newCity)))
                .andExpect(status().isForbidden());
    }

    @Test
    public void testCreateCity_DuplicateName_ShouldReturn409Conflict() throws Exception {
        // Given - Create first city
        City firstCity = new City();
        firstCity.setName("London");
        firstCity.setCountry("UK");
        
        mockMvc.perform(post("/api/v1/cities")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(firstCity)))
                .andExpect(status().isCreated());

        // When & Then - Try to create duplicate
        City duplicateCity = new City();
        duplicateCity.setName("London");
        duplicateCity.setCountry("UK");

        mockMvc.perform(post("/api/v1/cities")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicateCity)))
                .andExpect(status().isConflict());
    }

    @Test
    public void testCreateCity_WithInvalidData_ShouldReturn400() throws Exception {
        // Given - City with blank name
        City invalidCity = new City();
        invalidCity.setName("");  // Invalid: blank name
        invalidCity.setCountry("France");

        // When & Then
        mockMvc.perform(post("/api/v1/cities")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidCity)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void testGetAllCities_ShouldReturnUserCitiesOnly() throws Exception {
        // Given
        City city1 = new City();
        city1.setName("Tokyo");
        city1.setCountry("Japan");

        City city2 = new City();
        city2.setName("Kyoto");
        city2.setCountry("Japan");

        mockMvc.perform(post("/api/v1/cities")
                .header("Authorization", "Bearer " + jwtToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(city1)));

        mockMvc.perform(post("/api/v1/cities")
                .header("Authorization", "Bearer " + jwtToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(city2)));

        // When & Then
        mockMvc.perform(get("/api/v1/cities")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Tokyo"))
                .andExpect(jsonPath("$[1].name").value("Kyoto"));
    }
}


