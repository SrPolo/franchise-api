package com.jpolanco.franchiseapi.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jpolanco.franchiseapi.dto.request.CreateBranchRequest;
import com.jpolanco.franchiseapi.dto.request.CreateFranchiseRequest;
import com.jpolanco.franchiseapi.dto.request.CreateProductRequest;
import com.jpolanco.franchiseapi.dto.request.UpdateNameRequest;
import com.jpolanco.franchiseapi.dto.request.UpdateStockRequest;
import com.jpolanco.franchiseapi.dto.response.BranchResponse;
import com.jpolanco.franchiseapi.dto.response.FranchiseResponse;
import com.jpolanco.franchiseapi.dto.response.FranchiseSummaryResponse;
import com.jpolanco.franchiseapi.dto.response.ProductResponse;
import com.jpolanco.franchiseapi.dto.response.TopStockProductResponse;
import com.jpolanco.franchiseapi.service.FranchiseService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/franchises")
public class FranchiseController {

	private final FranchiseService franchiseService;

	public FranchiseController(FranchiseService franchiseService) {
		this.franchiseService = franchiseService;
	}

	@GetMapping
	public ResponseEntity<List<FranchiseSummaryResponse>> listFranchises() {
		return ResponseEntity.ok(franchiseService.listFranchises());
	}

	@PostMapping
	public ResponseEntity<FranchiseResponse> createFranchise(
			@Valid @RequestBody CreateFranchiseRequest request) {
		FranchiseResponse response = franchiseService.createFranchise(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@GetMapping("/{franchiseId}/branches")
	public ResponseEntity<List<BranchResponse>> listBranches(@PathVariable String franchiseId) {
		return ResponseEntity.ok(franchiseService.listBranches(franchiseId));
	}

	@PostMapping("/{franchiseId}/branches")
	public ResponseEntity<BranchResponse> addBranch(
			@PathVariable String franchiseId,
			@Valid @RequestBody CreateBranchRequest request) {
		BranchResponse response = franchiseService.addBranch(franchiseId, request);
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@PostMapping("/{franchiseId}/branches/{branchId}/products")
	public ResponseEntity<ProductResponse> addProduct(
			@PathVariable String franchiseId,
			@PathVariable String branchId,
			@Valid @RequestBody CreateProductRequest request) {
		ProductResponse response = franchiseService.addProduct(franchiseId, branchId, request);
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@DeleteMapping("/{franchiseId}/branches/{branchId}/products/{productId}")
	public ResponseEntity<Void> deleteProduct(
			@PathVariable String franchiseId,
			@PathVariable String branchId,
			@PathVariable String productId) {
		franchiseService.deleteProduct(franchiseId, branchId, productId);
		return ResponseEntity.noContent().build();
	}

	@PatchMapping("/{franchiseId}/branches/{branchId}/products/{productId}/stock")
	public ResponseEntity<ProductResponse> updateStock(
			@PathVariable String franchiseId,
			@PathVariable String branchId,
			@PathVariable String productId,
			@Valid @RequestBody UpdateStockRequest request) {
		ProductResponse response = franchiseService.updateStock(franchiseId, branchId, productId, request);
		return ResponseEntity.ok(response);
	}

	@GetMapping("/{franchiseId}/top-stock-products")
	public ResponseEntity<List<TopStockProductResponse>> getTopStockProducts(
			@PathVariable String franchiseId) {
		List<TopStockProductResponse> response = franchiseService.getTopStockProducts(franchiseId);
		return ResponseEntity.ok(response);
	}

	@PatchMapping("/{franchiseId}")
	public ResponseEntity<FranchiseResponse> updateFranchiseName(
			@PathVariable String franchiseId,
			@Valid @RequestBody UpdateNameRequest request) {
		FranchiseResponse response = franchiseService.updateFranchiseName(franchiseId, request);
		return ResponseEntity.ok(response);
	}

	@PatchMapping("/{franchiseId}/branches/{branchId}")
	public ResponseEntity<BranchResponse> updateBranchName(
			@PathVariable String franchiseId,
			@PathVariable String branchId,
			@Valid @RequestBody UpdateNameRequest request) {
		BranchResponse response = franchiseService.updateBranchName(franchiseId, branchId, request);
		return ResponseEntity.ok(response);
	}

	@PatchMapping("/{franchiseId}/branches/{branchId}/products/{productId}")
	public ResponseEntity<ProductResponse> updateProductName(
			@PathVariable String franchiseId,
			@PathVariable String branchId,
			@PathVariable String productId,
			@Valid @RequestBody UpdateNameRequest request) {
		ProductResponse response = franchiseService.updateProductName(
				franchiseId, branchId, productId, request);
		return ResponseEntity.ok(response);
	}
}
