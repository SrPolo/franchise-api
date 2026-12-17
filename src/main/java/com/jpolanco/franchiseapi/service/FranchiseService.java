package com.jpolanco.franchiseapi.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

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
import com.jpolanco.franchiseapi.model.Branch;
import com.jpolanco.franchiseapi.model.Franchise;
import com.jpolanco.franchiseapi.model.Product;
import com.jpolanco.franchiseapi.repository.FranchiseRepository;

@Service
public class FranchiseService {

	private final FranchiseRepository franchiseRepository;

	public FranchiseService(FranchiseRepository franchiseRepository) {
		this.franchiseRepository = franchiseRepository;
	}

	public List<FranchiseSummaryResponse> listFranchises() {
		return franchiseRepository.findAll().stream()
				.map(this::toFranchiseSummaryResponse)
				.toList();
	}

	public List<BranchResponse> listBranches(String franchiseId) {
		Franchise franchise = franchiseRepository.findById(franchiseId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la franquicia con id '" + franchiseId + "'"));

		if (franchise.getBranches() == null) {
			return List.of();
		}

		return franchise.getBranches().stream()
				.map(this::toBranchResponse)
				.toList();
	}

	public FranchiseResponse createFranchise(CreateFranchiseRequest request) {
		String name = request.getName().trim();

		if (franchiseRepository.existsByName(name)) {
			throw new DuplicateNameException("Ya existe una franquicia con el nombre '" + name + "'");
		}

		Franchise franchise = new Franchise();
		franchise.setName(name);
		franchise.setBranches(new ArrayList<>());

		Franchise saved = franchiseRepository.save(franchise);
		return toFranchiseResponse(saved);
	}

	public BranchResponse addBranch(String franchiseId, CreateBranchRequest request) {
		Franchise franchise = franchiseRepository.findById(franchiseId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la franquicia con id '" + franchiseId + "'"));

		String name = request.getName().trim();
		ensureBranchNameAvailable(franchise, name, null);

		Branch branch = new Branch();
		branch.setId(UUID.randomUUID().toString());
		branch.setName(name);
		branch.setProducts(new ArrayList<>());

		franchise.getBranches().add(branch);
		franchiseRepository.save(franchise);

		return toBranchResponse(branch);
	}

	public ProductResponse addProduct(String franchiseId, String branchId, CreateProductRequest request) {
		Franchise franchise = franchiseRepository.findById(franchiseId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la franquicia con id '" + franchiseId + "'"));

		Branch branch = franchise.getBranches().stream()
				.filter(b -> b.getId().equals(branchId))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la sucursal con id '" + branchId + "'"));

		String name = request.getName().trim();
		ensureProductNameAvailable(branch, name, null);

		Product product = new Product();
		product.setId(UUID.randomUUID().toString());
		product.setName(name);
		product.setStock(request.getStock());

		branch.getProducts().add(product);
		franchiseRepository.save(franchise);

		return toProductResponse(product);
	}

	public void deleteProduct(String franchiseId, String branchId, String productId) {
		Franchise franchise = franchiseRepository.findById(franchiseId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la franquicia con id '" + franchiseId + "'"));

		Branch branch = franchise.getBranches().stream()
				.filter(b -> b.getId().equals(branchId))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la sucursal con id '" + branchId + "'"));

		boolean removed = branch.getProducts().removeIf(product -> product.getId().equals(productId));
		if (!removed) {
			throw new ResourceNotFoundException(
					"No se encontró el producto con id '" + productId + "'");
		}

		franchiseRepository.save(franchise);
	}

	public ProductResponse updateStock(
			String franchiseId, String branchId, String productId, UpdateStockRequest request) {
		Franchise franchise = franchiseRepository.findById(franchiseId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la franquicia con id '" + franchiseId + "'"));

		Branch branch = franchise.getBranches().stream()
				.filter(b -> b.getId().equals(branchId))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la sucursal con id '" + branchId + "'"));

		Product product = branch.getProducts().stream()
				.filter(p -> p.getId().equals(productId))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró el producto con id '" + productId + "'"));

		product.setStock(request.getStock());
		franchiseRepository.save(franchise);

		return toProductResponse(product);
	}

	public FranchiseResponse updateFranchiseName(String franchiseId, UpdateNameRequest request) {
		Franchise franchise = franchiseRepository.findById(franchiseId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la franquicia con id '" + franchiseId + "'"));

		String name = request.getName().trim();
		if (franchiseRepository.existsByNameAndIdNot(name, franchiseId)) {
			throw new DuplicateNameException("Ya existe una franquicia con el nombre '" + name + "'");
		}

		franchise.setName(name);
		Franchise saved = franchiseRepository.save(franchise);
		return toFranchiseResponse(saved);
	}

	public BranchResponse updateBranchName(String franchiseId, String branchId, UpdateNameRequest request) {
		Franchise franchise = franchiseRepository.findById(franchiseId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la franquicia con id '" + franchiseId + "'"));

		Branch branch = franchise.getBranches().stream()
				.filter(b -> b.getId().equals(branchId))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la sucursal con id '" + branchId + "'"));

		String name = request.getName().trim();
		ensureBranchNameAvailable(franchise, name, branchId);

		branch.setName(name);
		franchiseRepository.save(franchise);

		return toBranchResponse(branch);
	}

	public ProductResponse updateProductName(
			String franchiseId, String branchId, String productId, UpdateNameRequest request) {
		Franchise franchise = franchiseRepository.findById(franchiseId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la franquicia con id '" + franchiseId + "'"));

		Branch branch = franchise.getBranches().stream()
				.filter(b -> b.getId().equals(branchId))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la sucursal con id '" + branchId + "'"));

		Product product = branch.getProducts().stream()
				.filter(p -> p.getId().equals(productId))
				.findFirst()
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró el producto con id '" + productId + "'"));

		String name = request.getName().trim();
		ensureProductNameAvailable(branch, name, productId);

		product.setName(name);
		franchiseRepository.save(franchise);

		return toProductResponse(product);
	}

	public List<TopStockProductResponse> getTopStockProducts(String franchiseId) {
		Franchise franchise = franchiseRepository.findById(franchiseId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró la franquicia con id '" + franchiseId + "'"));

		if (franchise.getBranches() == null) {
			return List.of();
		}

		return franchise.getBranches().stream()
				.flatMap(branch -> {
					if (branch.getProducts() == null) {
						return Stream.empty();
					}
					return branch.getProducts().stream()
							.max(Comparator.comparingInt(Product::getStock))
							.map(product -> new TopStockProductResponse(
									branch.getId(),
									branch.getName(),
									product.getId(),
									product.getName(),
									product.getStock()))
							.stream();
				})
				.toList();
	}

	private void ensureBranchNameAvailable(Franchise franchise, String name, String excludeBranchId) {
		boolean nameExists = franchise.getBranches().stream()
				.anyMatch(branch -> !Objects.equals(branch.getId(), excludeBranchId)
						&& branch.getName().equals(name));

		if (nameExists) {
			throw new DuplicateNameException(
					"Ya existe una sucursal con el nombre '" + name + "' en esta franquicia");
		}
	}

	private void ensureProductNameAvailable(Branch branch, String name, String excludeProductId) {
		boolean nameExists = branch.getProducts().stream()
				.anyMatch(product -> !Objects.equals(product.getId(), excludeProductId)
						&& product.getName().equals(name));

		if (nameExists) {
			throw new DuplicateNameException(
					"Ya existe un producto con el nombre '" + name + "' en esta sucursal");
		}
	}

	private FranchiseSummaryResponse toFranchiseSummaryResponse(Franchise franchise) {
		List<BranchSummaryResponse> branches = franchise.getBranches() == null
				? List.of()
				: franchise.getBranches().stream()
						.map(branch -> new BranchSummaryResponse(branch.getId(), branch.getName()))
						.toList();

		return new FranchiseSummaryResponse(franchise.getId(), franchise.getName(), branches);
	}

	private FranchiseResponse toFranchiseResponse(Franchise franchise) {
		List<BranchResponse> branches = franchise.getBranches() == null
				? List.of()
				: franchise.getBranches().stream().map(this::toBranchResponse).toList();

		return new FranchiseResponse(franchise.getId(), franchise.getName(), branches);
	}

	private BranchResponse toBranchResponse(Branch branch) {
		List<ProductResponse> products = branch.getProducts() == null
				? List.of()
				: branch.getProducts().stream().map(this::toProductResponse).toList();

		return new BranchResponse(branch.getId(), branch.getName(), products);
	}

	private ProductResponse toProductResponse(Product product) {
		return new ProductResponse(product.getId(), product.getName(), product.getStock());
	}
}
