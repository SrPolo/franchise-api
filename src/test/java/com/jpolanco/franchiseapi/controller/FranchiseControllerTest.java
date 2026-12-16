package com.jpolanco.franchiseapi.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jpolanco.franchiseapi.dto.request.CreateBranchRequest;
import com.jpolanco.franchiseapi.dto.request.CreateFranchiseRequest;
import com.jpolanco.franchiseapi.dto.response.BranchResponse;
import com.jpolanco.franchiseapi.dto.response.FranchiseResponse;
import com.jpolanco.franchiseapi.exception.DuplicateNameException;
import com.jpolanco.franchiseapi.exception.ResourceNotFoundException;
import com.jpolanco.franchiseapi.service.FranchiseService;

@WebMvcTest(FranchiseController.class)
class FranchiseControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private FranchiseService franchiseService;

	@Test
	void createFranchise_ReturnsCreated() throws Exception {
		when(franchiseService.createFranchise(any(CreateFranchiseRequest.class)))
				.thenReturn(new FranchiseResponse("franchise-1", "Nequi", List.of()));

		mockMvc.perform(post("/api/franchises")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Nequi" }
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value("franchise-1"))
				.andExpect(jsonPath("$.name").value("Nequi"))
				.andExpect(jsonPath("$.branches").isArray())
				.andExpect(jsonPath("$.branches").isEmpty());
	}

	@Test
	void createFranchise_WhenNameBlank_ReturnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/franchises")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "   " }
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("Bad Request"))
				.andExpect(jsonPath("$.path").value("/api/franchises"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
	}

	@Test
	void createFranchise_WhenNameDuplicated_ReturnsConflict() throws Exception {
		when(franchiseService.createFranchise(any(CreateFranchiseRequest.class)))
				.thenThrow(new DuplicateNameException("Ya existe una franquicia con el nombre 'Nequi'"));

		mockMvc.perform(post("/api/franchises")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Nequi" }
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.error").value("Conflict"))
				.andExpect(jsonPath("$.message").value("Ya existe una franquicia con el nombre 'Nequi'"))
				.andExpect(jsonPath("$.path").value("/api/franchises"));
	}

	@Test
	void addBranch_ReturnsCreated() throws Exception {
		when(franchiseService.addBranch(eq("franchise-1"), any(CreateBranchRequest.class)))
				.thenReturn(new BranchResponse("branch-1", "Centro", List.of()));

		mockMvc.perform(post("/api/franchises/franchise-1/branches")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Centro" }
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value("branch-1"))
				.andExpect(jsonPath("$.name").value("Centro"))
				.andExpect(jsonPath("$.products").isArray())
				.andExpect(jsonPath("$.products").isEmpty());
	}

	@Test
	void addBranch_WhenNameBlank_ReturnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/franchises/franchise-1/branches")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "   " }
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("Bad Request"))
				.andExpect(jsonPath("$.path").value("/api/franchises/franchise-1/branches"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
	}

	@Test
	void addBranch_WhenFranchiseMissing_ReturnsNotFound() throws Exception {
		when(franchiseService.addBranch(eq("missing"), any(CreateBranchRequest.class)))
				.thenThrow(new ResourceNotFoundException("No se encontró la franquicia con id 'missing'"));

		mockMvc.perform(post("/api/franchises/missing/branches")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Centro" }
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("Not Found"))
				.andExpect(jsonPath("$.message").value("No se encontró la franquicia con id 'missing'"))
				.andExpect(jsonPath("$.path").value("/api/franchises/missing/branches"));
	}

	@Test
	void addBranch_WhenNameDuplicated_ReturnsConflict() throws Exception {
		when(franchiseService.addBranch(eq("franchise-1"), any(CreateBranchRequest.class)))
				.thenThrow(new DuplicateNameException(
						"Ya existe una sucursal con el nombre 'Centro' en esta franquicia"));

		mockMvc.perform(post("/api/franchises/franchise-1/branches")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Centro" }
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.error").value("Conflict"))
				.andExpect(jsonPath("$.message")
						.value("Ya existe una sucursal con el nombre 'Centro' en esta franquicia"))
				.andExpect(jsonPath("$.path").value("/api/franchises/franchise-1/branches"));
	}
}
