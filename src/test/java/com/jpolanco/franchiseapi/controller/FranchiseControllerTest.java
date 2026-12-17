package com.jpolanco.franchiseapi.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import com.jpolanco.franchiseapi.dto.request.CreateProductRequest;
import com.jpolanco.franchiseapi.dto.request.UpdateNameRequest;
import com.jpolanco.franchiseapi.dto.request.UpdateStockRequest;
import com.jpolanco.franchiseapi.dto.response.BranchResponse;
import com.jpolanco.franchiseapi.dto.response.BranchSummaryResponse;
import com.jpolanco.franchiseapi.dto.response.FranchiseResponse;
import com.jpolanco.franchiseapi.dto.response.FranchiseSummaryResponse;
import com.jpolanco.franchiseapi.dto.response.ProductResponse;
import com.jpolanco.franchiseapi.dto.response.TopStockProductResponse;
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
	void listFranchises_ReturnsOk() throws Exception {
		when(franchiseService.listFranchises()).thenReturn(List.of(
				new FranchiseSummaryResponse(
						"franchise-1",
						"Nequi",
						List.of(new BranchSummaryResponse("branch-1", "Centro")))));

		mockMvc.perform(get("/api/franchises"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value("franchise-1"))
				.andExpect(jsonPath("$[0].name").value("Nequi"))
				.andExpect(jsonPath("$[0].branches[0].id").value("branch-1"))
				.andExpect(jsonPath("$[0].branches[0].name").value("Centro"))
				.andExpect(jsonPath("$[0].branches[0].products").doesNotExist());
	}

	@Test
	void listBranches_ReturnsOk() throws Exception {
		when(franchiseService.listBranches("franchise-1")).thenReturn(List.of(
				new BranchResponse(
						"branch-1",
						"Centro",
						List.of(new ProductResponse("product-1", "Café", 40)))));

		mockMvc.perform(get("/api/franchises/franchise-1/branches"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value("branch-1"))
				.andExpect(jsonPath("$[0].name").value("Centro"))
				.andExpect(jsonPath("$[0].products[0].id").value("product-1"))
				.andExpect(jsonPath("$[0].products[0].stock").value(40));
	}

	@Test
	void listBranches_WhenFranchiseMissing_ReturnsNotFound() throws Exception {
		when(franchiseService.listBranches("missing"))
				.thenThrow(new ResourceNotFoundException("No se encontró la franquicia con id 'missing'"));

		mockMvc.perform(get("/api/franchises/missing/branches"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));
	}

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

	@Test
	void addProduct_ReturnsCreated() throws Exception {
		when(franchiseService.addProduct(eq("franchise-1"), eq("branch-1"), any(CreateProductRequest.class)))
				.thenReturn(new ProductResponse("product-1", "Café", 10));

		mockMvc.perform(post("/api/franchises/franchise-1/branches/branch-1/products")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Café", "stock": 10 }
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value("product-1"))
				.andExpect(jsonPath("$.name").value("Café"))
				.andExpect(jsonPath("$.stock").value(10));
	}

	@Test
	void addProduct_WhenNameBlank_ReturnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/franchises/franchise-1/branches/branch-1/products")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "   ", "stock": 10 }
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("Bad Request"))
				.andExpect(jsonPath("$.path").value("/api/franchises/franchise-1/branches/branch-1/products"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
	}

	@Test
	void addProduct_WhenStockNegative_ReturnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/franchises/franchise-1/branches/branch-1/products")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Café", "stock": -1 }
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("Bad Request"))
				.andExpect(jsonPath("$.path").value("/api/franchises/franchise-1/branches/branch-1/products"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("stock"));
	}

	@Test
	void addProduct_WhenBranchMissing_ReturnsNotFound() throws Exception {
		when(franchiseService.addProduct(eq("franchise-1"), eq("missing"), any(CreateProductRequest.class)))
				.thenThrow(new ResourceNotFoundException("No se encontró la sucursal con id 'missing'"));

		mockMvc.perform(post("/api/franchises/franchise-1/branches/missing/products")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Café", "stock": 10 }
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("Not Found"))
				.andExpect(jsonPath("$.message").value("No se encontró la sucursal con id 'missing'"))
				.andExpect(jsonPath("$.path").value("/api/franchises/franchise-1/branches/missing/products"));
	}

	@Test
	void addProduct_WhenNameDuplicated_ReturnsConflict() throws Exception {
		when(franchiseService.addProduct(eq("franchise-1"), eq("branch-1"), any(CreateProductRequest.class)))
				.thenThrow(new DuplicateNameException(
						"Ya existe un producto con el nombre 'Café' en esta sucursal"));

		mockMvc.perform(post("/api/franchises/franchise-1/branches/branch-1/products")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Café", "stock": 10 }
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.error").value("Conflict"))
				.andExpect(jsonPath("$.message")
						.value("Ya existe un producto con el nombre 'Café' en esta sucursal"))
				.andExpect(jsonPath("$.path").value("/api/franchises/franchise-1/branches/branch-1/products"));
	}

	@Test
	void deleteProduct_ReturnsNoContent() throws Exception {
		doNothing().when(franchiseService).deleteProduct("franchise-1", "branch-1", "product-1");

		mockMvc.perform(delete("/api/franchises/franchise-1/branches/branch-1/products/product-1"))
				.andExpect(status().isNoContent());
	}

	@Test
	void deleteProduct_WhenProductMissing_ReturnsNotFound() throws Exception {
		doThrow(new ResourceNotFoundException("No se encontró el producto con id 'missing'"))
				.when(franchiseService).deleteProduct("franchise-1", "branch-1", "missing");

		mockMvc.perform(delete("/api/franchises/franchise-1/branches/branch-1/products/missing"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("Not Found"))
				.andExpect(jsonPath("$.message").value("No se encontró el producto con id 'missing'"))
				.andExpect(jsonPath("$.path")
						.value("/api/franchises/franchise-1/branches/branch-1/products/missing"));
	}

	@Test
	void updateStock_ReturnsOk() throws Exception {
		when(franchiseService.updateStock(
						eq("franchise-1"), eq("branch-1"), eq("product-1"), any(UpdateStockRequest.class)))
				.thenReturn(new ProductResponse("product-1", "Café", 25));

		mockMvc.perform(patch("/api/franchises/franchise-1/branches/branch-1/products/product-1/stock")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "stock": 25 }
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value("product-1"))
				.andExpect(jsonPath("$.name").value("Café"))
				.andExpect(jsonPath("$.stock").value(25));
	}

	@Test
	void updateStock_WhenStockNegative_ReturnsBadRequest() throws Exception {
		mockMvc.perform(patch("/api/franchises/franchise-1/branches/branch-1/products/product-1/stock")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "stock": -1 }
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("Bad Request"))
				.andExpect(jsonPath("$.path")
						.value("/api/franchises/franchise-1/branches/branch-1/products/product-1/stock"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("stock"));
	}

	@Test
	void updateStock_WhenProductMissing_ReturnsNotFound() throws Exception {
		when(franchiseService.updateStock(
						eq("franchise-1"), eq("branch-1"), eq("missing"), any(UpdateStockRequest.class)))
				.thenThrow(new ResourceNotFoundException("No se encontró el producto con id 'missing'"));

		mockMvc.perform(patch("/api/franchises/franchise-1/branches/branch-1/products/missing/stock")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "stock": 25 }
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("Not Found"))
				.andExpect(jsonPath("$.message").value("No se encontró el producto con id 'missing'"))
				.andExpect(jsonPath("$.path")
						.value("/api/franchises/franchise-1/branches/branch-1/products/missing/stock"));
	}

	@Test
	void getTopStockProducts_ReturnsOk() throws Exception {
		when(franchiseService.getTopStockProducts("franchise-1"))
				.thenReturn(List.of(
						new TopStockProductResponse("branch-1", "Centro", "product-1", "Café", 40),
						new TopStockProductResponse("branch-2", "Norte", "product-2", "Agua", 25)));

		mockMvc.perform(get("/api/franchises/franchise-1/top-stock-products"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isArray())
				.andExpect(jsonPath("$[0].branchId").value("branch-1"))
				.andExpect(jsonPath("$[0].branchName").value("Centro"))
				.andExpect(jsonPath("$[0].productId").value("product-1"))
				.andExpect(jsonPath("$[0].productName").value("Café"))
				.andExpect(jsonPath("$[0].stock").value(40))
				.andExpect(jsonPath("$[1].branchId").value("branch-2"))
				.andExpect(jsonPath("$[1].branchName").value("Norte"))
				.andExpect(jsonPath("$[1].productId").value("product-2"))
				.andExpect(jsonPath("$[1].productName").value("Agua"))
				.andExpect(jsonPath("$[1].stock").value(25));
	}

	@Test
	void getTopStockProducts_WhenFranchiseMissing_ReturnsNotFound() throws Exception {
		when(franchiseService.getTopStockProducts("missing"))
				.thenThrow(new ResourceNotFoundException("No se encontró la franquicia con id 'missing'"));

		mockMvc.perform(get("/api/franchises/missing/top-stock-products"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("Not Found"))
				.andExpect(jsonPath("$.message").value("No se encontró la franquicia con id 'missing'"))
				.andExpect(jsonPath("$.path").value("/api/franchises/missing/top-stock-products"));
	}

	@Test
	void updateFranchiseName_ReturnsOk() throws Exception {
		when(franchiseService.updateFranchiseName(eq("franchise-1"), any(UpdateNameRequest.class)))
				.thenReturn(new FranchiseResponse("franchise-1", "Nequi Plus", List.of()));

		mockMvc.perform(patch("/api/franchises/franchise-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Nequi Plus" }
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value("franchise-1"))
				.andExpect(jsonPath("$.name").value("Nequi Plus"))
				.andExpect(jsonPath("$.branches").isArray())
				.andExpect(jsonPath("$.branches").isEmpty());
	}

	@Test
	void updateFranchiseName_WhenNameBlank_ReturnsBadRequest() throws Exception {
		mockMvc.perform(patch("/api/franchises/franchise-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "   " }
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("Bad Request"))
				.andExpect(jsonPath("$.path").value("/api/franchises/franchise-1"))
				.andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
	}

	@Test
	void updateFranchiseName_WhenNameDuplicated_ReturnsConflict() throws Exception {
		when(franchiseService.updateFranchiseName(eq("franchise-1"), any(UpdateNameRequest.class)))
				.thenThrow(new DuplicateNameException("Ya existe una franquicia con el nombre 'Daviplata'"));

		mockMvc.perform(patch("/api/franchises/franchise-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Daviplata" }
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.error").value("Conflict"))
				.andExpect(jsonPath("$.message").value("Ya existe una franquicia con el nombre 'Daviplata'"))
				.andExpect(jsonPath("$.path").value("/api/franchises/franchise-1"));
	}

	@Test
	void updateBranchName_ReturnsOk() throws Exception {
		when(franchiseService.updateBranchName(
						eq("franchise-1"), eq("branch-1"), any(UpdateNameRequest.class)))
				.thenReturn(new BranchResponse("branch-1", "Norte", List.of()));

		mockMvc.perform(patch("/api/franchises/franchise-1/branches/branch-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Norte" }
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value("branch-1"))
				.andExpect(jsonPath("$.name").value("Norte"))
				.andExpect(jsonPath("$.products").isArray())
				.andExpect(jsonPath("$.products").isEmpty());
	}

	@Test
	void updateBranchName_WhenBranchMissing_ReturnsNotFound() throws Exception {
		when(franchiseService.updateBranchName(
						eq("franchise-1"), eq("missing"), any(UpdateNameRequest.class)))
				.thenThrow(new ResourceNotFoundException("No se encontró la sucursal con id 'missing'"));

		mockMvc.perform(patch("/api/franchises/franchise-1/branches/missing")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Norte" }
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("Not Found"))
				.andExpect(jsonPath("$.message").value("No se encontró la sucursal con id 'missing'"))
				.andExpect(jsonPath("$.path").value("/api/franchises/franchise-1/branches/missing"));
	}

	@Test
	void updateBranchName_WhenNameDuplicated_ReturnsConflict() throws Exception {
		when(franchiseService.updateBranchName(
						eq("franchise-1"), eq("branch-1"), any(UpdateNameRequest.class)))
				.thenThrow(new DuplicateNameException(
						"Ya existe una sucursal con el nombre 'Norte' en esta franquicia"));

		mockMvc.perform(patch("/api/franchises/franchise-1/branches/branch-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Norte" }
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.error").value("Conflict"))
				.andExpect(jsonPath("$.message")
						.value("Ya existe una sucursal con el nombre 'Norte' en esta franquicia"))
				.andExpect(jsonPath("$.path").value("/api/franchises/franchise-1/branches/branch-1"));
	}

	@Test
	void updateProductName_ReturnsOk() throws Exception {
		when(franchiseService.updateProductName(
						eq("franchise-1"),
						eq("branch-1"),
						eq("product-1"),
						any(UpdateNameRequest.class)))
				.thenReturn(new ProductResponse("product-1", "Capuchino", 10));

		mockMvc.perform(patch("/api/franchises/franchise-1/branches/branch-1/products/product-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Capuchino" }
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value("product-1"))
				.andExpect(jsonPath("$.name").value("Capuchino"))
				.andExpect(jsonPath("$.stock").value(10));
	}

	@Test
	void updateProductName_WhenProductMissing_ReturnsNotFound() throws Exception {
		when(franchiseService.updateProductName(
						eq("franchise-1"),
						eq("branch-1"),
						eq("missing"),
						any(UpdateNameRequest.class)))
				.thenThrow(new ResourceNotFoundException("No se encontró el producto con id 'missing'"));

		mockMvc.perform(patch("/api/franchises/franchise-1/branches/branch-1/products/missing")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Capuchino" }
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("Not Found"))
				.andExpect(jsonPath("$.message").value("No se encontró el producto con id 'missing'"))
				.andExpect(jsonPath("$.path")
						.value("/api/franchises/franchise-1/branches/branch-1/products/missing"));
	}

	@Test
	void updateProductName_WhenNameDuplicated_ReturnsConflict() throws Exception {
		when(franchiseService.updateProductName(
						eq("franchise-1"),
						eq("branch-1"),
						eq("product-1"),
						any(UpdateNameRequest.class)))
				.thenThrow(new DuplicateNameException(
						"Ya existe un producto con el nombre 'Té' en esta sucursal"));

		mockMvc.perform(patch("/api/franchises/franchise-1/branches/branch-1/products/product-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{ "name": "Té" }
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.error").value("Conflict"))
				.andExpect(jsonPath("$.message")
						.value("Ya existe un producto con el nombre 'Té' en esta sucursal"))
				.andExpect(jsonPath("$.path")
						.value("/api/franchises/franchise-1/branches/branch-1/products/product-1"));
	}
}
