package com.jpolanco.franchiseapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
import com.jpolanco.franchiseapi.exception.DuplicateNameException;
import com.jpolanco.franchiseapi.exception.ResourceNotFoundException;
import com.jpolanco.franchiseapi.model.Branch;
import com.jpolanco.franchiseapi.model.Franchise;
import com.jpolanco.franchiseapi.model.Product;
import com.jpolanco.franchiseapi.repository.FranchiseRepository;

@ExtendWith(MockitoExtension.class)
class FranchiseServiceTest {

	@Mock
	private FranchiseRepository franchiseRepository;

	@InjectMocks
	private FranchiseService franchiseService;

	@Test
	void listFranchises_ReturnsSummariesWithoutProducts() {
		Branch branch = new Branch("branch-1", "Centro", List.of(new Product("product-1", "Café", 10)));
		Franchise franchise = new Franchise("franchise-1", "Nequi", List.of(branch));
		when(franchiseRepository.findAll()).thenReturn(List.of(franchise));

		List<FranchiseSummaryResponse> response = franchiseService.listFranchises();

		assertThat(response).hasSize(1);
		assertThat(response.getFirst().getId()).isEqualTo("franchise-1");
		assertThat(response.getFirst().getName()).isEqualTo("Nequi");
		assertThat(response.getFirst().getBranches()).hasSize(1);
		assertThat(response.getFirst().getBranches().getFirst().getId()).isEqualTo("branch-1");
		assertThat(response.getFirst().getBranches().getFirst().getName()).isEqualTo("Centro");
	}

	@Test
	void listBranches_ReturnsBranchesWithProducts() {
		Product product = new Product("product-1", "Café", 40);
		Branch branch = new Branch("branch-1", "Centro", List.of(product));
		Franchise franchise = new Franchise("franchise-1", "Nequi", List.of(branch));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		List<BranchResponse> response = franchiseService.listBranches("franchise-1");

		assertThat(response).hasSize(1);
		assertThat(response.getFirst().getId()).isEqualTo("branch-1");
		assertThat(response.getFirst().getName()).isEqualTo("Centro");
		assertThat(response.getFirst().getProducts()).hasSize(1);
		assertThat(response.getFirst().getProducts().getFirst().getStock()).isEqualTo(40);
	}

	@Test
	void listBranches_WhenFranchiseMissing_ThrowsResourceNotFoundException() {
		when(franchiseRepository.findById("missing")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> franchiseService.listBranches("missing"))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing");
	}

	@Test
	void createFranchise_persistsTrimmedNameAndReturnsResponse() {
		CreateFranchiseRequest request = new CreateFranchiseRequest("  Nequi  ");
		when(franchiseRepository.existsByName("Nequi")).thenReturn(false);
		when(franchiseRepository.save(any(Franchise.class))).thenAnswer(invocation -> {
			Franchise franchise = invocation.getArgument(0);
			franchise.setId("franchise-1");
			return franchise;
		});

		FranchiseResponse response = franchiseService.createFranchise(request);

		assertThat(response.getId()).isEqualTo("franchise-1");
		assertThat(response.getName()).isEqualTo("Nequi");
		assertThat(response.getBranches()).isEmpty();

		ArgumentCaptor<Franchise> captor = ArgumentCaptor.forClass(Franchise.class);
		verify(franchiseRepository).save(captor.capture());
		assertThat(captor.getValue().getName()).isEqualTo("Nequi");
		assertThat(captor.getValue().getBranches()).isEqualTo(new ArrayList<>());
	}

	@Test
	void createFranchise_WhenNameExists_ThrowsDuplicateNameException() {
		CreateFranchiseRequest request = new CreateFranchiseRequest("Nequi");
		when(franchiseRepository.existsByName("Nequi")).thenReturn(true);

		assertThatThrownBy(() -> franchiseService.createFranchise(request))
				.isInstanceOf(DuplicateNameException.class)
				.hasMessageContaining("Nequi");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void addBranch_persistsTrimmedNameAndReturnsResponse() {
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>());
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));
		when(franchiseRepository.save(any(Franchise.class))).thenAnswer(invocation -> invocation.getArgument(0));

		BranchResponse response = franchiseService.addBranch(
				"franchise-1",
				new CreateBranchRequest("  Centro  "));

		assertThat(response.getId()).isNotBlank();
		assertThat(response.getName()).isEqualTo("Centro");
		assertThat(response.getProducts()).isEmpty();

		ArgumentCaptor<Franchise> captor = ArgumentCaptor.forClass(Franchise.class);
		verify(franchiseRepository).save(captor.capture());
		assertThat(captor.getValue().getBranches()).hasSize(1);
		assertThat(captor.getValue().getBranches().getFirst().getName()).isEqualTo("Centro");
		assertThat(captor.getValue().getBranches().getFirst().getId()).isEqualTo(response.getId());
	}

	@Test
	void addBranch_WhenFranchiseMissing_ThrowsResourceNotFoundException() {
		when(franchiseRepository.findById("missing")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> franchiseService.addBranch("missing", new CreateBranchRequest("Centro")))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void addBranch_WhenNameExists_ThrowsDuplicateNameException() {
		Branch existing = new Branch("branch-1", "Centro", List.of());
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>(List.of(existing)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		assertThatThrownBy(() -> franchiseService.addBranch(
						"franchise-1",
						new CreateBranchRequest("Centro")))
				.isInstanceOf(DuplicateNameException.class)
				.hasMessageContaining("Centro");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void addProduct_persistsTrimmedNameAndReturnsResponse() {
		Branch branch = new Branch("branch-1", "Centro", new ArrayList<>());
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>(List.of(branch)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));
		when(franchiseRepository.save(any(Franchise.class))).thenAnswer(invocation -> invocation.getArgument(0));

		ProductResponse response = franchiseService.addProduct(
				"franchise-1",
				"branch-1",
				new CreateProductRequest("  Café  ", 10));

		assertThat(response.getId()).isNotBlank();
		assertThat(response.getName()).isEqualTo("Café");
		assertThat(response.getStock()).isEqualTo(10);

		ArgumentCaptor<Franchise> captor = ArgumentCaptor.forClass(Franchise.class);
		verify(franchiseRepository).save(captor.capture());
		assertThat(captor.getValue().getBranches().getFirst().getProducts()).hasSize(1);
		assertThat(captor.getValue().getBranches().getFirst().getProducts().getFirst().getName())
				.isEqualTo("Café");
		assertThat(captor.getValue().getBranches().getFirst().getProducts().getFirst().getStock())
				.isEqualTo(10);
		assertThat(captor.getValue().getBranches().getFirst().getProducts().getFirst().getId())
				.isEqualTo(response.getId());
	}

	@Test
	void addProduct_WhenFranchiseMissing_ThrowsResourceNotFoundException() {
		when(franchiseRepository.findById("missing")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> franchiseService.addProduct(
						"missing",
						"branch-1",
						new CreateProductRequest("Café", 10)))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void addProduct_WhenBranchMissing_ThrowsResourceNotFoundException() {
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>());
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		assertThatThrownBy(() -> franchiseService.addProduct(
						"franchise-1",
						"missing-branch",
						new CreateProductRequest("Café", 10)))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing-branch");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void addProduct_WhenNameExists_ThrowsDuplicateNameException() {
		Product existing = new Product("product-1", "Café", 5);
		Branch branch = new Branch("branch-1", "Centro", new ArrayList<>(List.of(existing)));
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>(List.of(branch)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		assertThatThrownBy(() -> franchiseService.addProduct(
						"franchise-1",
						"branch-1",
						new CreateProductRequest("Café", 10)))
				.isInstanceOf(DuplicateNameException.class)
				.hasMessageContaining("Café");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void deleteProduct_removesProductAndPersists() {
		Product product = new Product("product-1", "Café", 10);
		Branch branch = new Branch("branch-1", "Centro", new ArrayList<>(List.of(product)));
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>(List.of(branch)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));
		when(franchiseRepository.save(any(Franchise.class))).thenAnswer(invocation -> invocation.getArgument(0));

		franchiseService.deleteProduct("franchise-1", "branch-1", "product-1");

		ArgumentCaptor<Franchise> captor = ArgumentCaptor.forClass(Franchise.class);
		verify(franchiseRepository).save(captor.capture());
		assertThat(captor.getValue().getBranches().getFirst().getProducts()).isEmpty();
	}

	@Test
	void deleteProduct_WhenFranchiseMissing_ThrowsResourceNotFoundException() {
		when(franchiseRepository.findById("missing")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> franchiseService.deleteProduct("missing", "branch-1", "product-1"))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void deleteProduct_WhenBranchMissing_ThrowsResourceNotFoundException() {
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>());
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		assertThatThrownBy(() -> franchiseService.deleteProduct("franchise-1", "missing-branch", "product-1"))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing-branch");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void deleteProduct_WhenProductMissing_ThrowsResourceNotFoundException() {
		Branch branch = new Branch("branch-1", "Centro", new ArrayList<>());
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>(List.of(branch)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		assertThatThrownBy(() -> franchiseService.deleteProduct("franchise-1", "branch-1", "missing-product"))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing-product");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void updateStock_updatesStockAndReturnsResponse() {
		Product product = new Product("product-1", "Café", 10);
		Branch branch = new Branch("branch-1", "Centro", new ArrayList<>(List.of(product)));
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>(List.of(branch)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));
		when(franchiseRepository.save(any(Franchise.class))).thenAnswer(invocation -> invocation.getArgument(0));

		ProductResponse response = franchiseService.updateStock(
				"franchise-1",
				"branch-1",
				"product-1",
				new UpdateStockRequest(25));

		assertThat(response.getId()).isEqualTo("product-1");
		assertThat(response.getName()).isEqualTo("Café");
		assertThat(response.getStock()).isEqualTo(25);

		ArgumentCaptor<Franchise> captor = ArgumentCaptor.forClass(Franchise.class);
		verify(franchiseRepository).save(captor.capture());
		assertThat(captor.getValue().getBranches().getFirst().getProducts().getFirst().getStock())
				.isEqualTo(25);
	}

	@Test
	void updateStock_WhenFranchiseMissing_ThrowsResourceNotFoundException() {
		when(franchiseRepository.findById("missing")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> franchiseService.updateStock(
						"missing",
						"branch-1",
						"product-1",
						new UpdateStockRequest(25)))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void updateStock_WhenBranchMissing_ThrowsResourceNotFoundException() {
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>());
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		assertThatThrownBy(() -> franchiseService.updateStock(
						"franchise-1",
						"missing-branch",
						"product-1",
						new UpdateStockRequest(25)))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing-branch");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void updateStock_WhenProductMissing_ThrowsResourceNotFoundException() {
		Branch branch = new Branch("branch-1", "Centro", new ArrayList<>());
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>(List.of(branch)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		assertThatThrownBy(() -> franchiseService.updateStock(
						"franchise-1",
						"branch-1",
						"missing-product",
						new UpdateStockRequest(25)))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing-product");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void updateFranchiseName_persistsTrimmedNameAndReturnsResponse() {
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>());
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));
		when(franchiseRepository.existsByNameAndIdNot("Nequi Plus", "franchise-1")).thenReturn(false);
		when(franchiseRepository.save(any(Franchise.class))).thenAnswer(invocation -> invocation.getArgument(0));

		FranchiseResponse response = franchiseService.updateFranchiseName(
				"franchise-1",
				new UpdateNameRequest("  Nequi Plus  "));

		assertThat(response.getId()).isEqualTo("franchise-1");
		assertThat(response.getName()).isEqualTo("Nequi Plus");
		assertThat(response.getBranches()).isEmpty();

		ArgumentCaptor<Franchise> captor = ArgumentCaptor.forClass(Franchise.class);
		verify(franchiseRepository).save(captor.capture());
		assertThat(captor.getValue().getName()).isEqualTo("Nequi Plus");
	}

	@Test
	void updateFranchiseName_WhenFranchiseMissing_ThrowsResourceNotFoundException() {
		when(franchiseRepository.findById("missing")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> franchiseService.updateFranchiseName(
						"missing",
						new UpdateNameRequest("Nequi Plus")))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void updateFranchiseName_WhenNameExists_ThrowsDuplicateNameException() {
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>());
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));
		when(franchiseRepository.existsByNameAndIdNot("Daviplata", "franchise-1")).thenReturn(true);

		assertThatThrownBy(() -> franchiseService.updateFranchiseName(
						"franchise-1",
						new UpdateNameRequest("Daviplata")))
				.isInstanceOf(DuplicateNameException.class)
				.hasMessageContaining("Daviplata");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void updateBranchName_persistsTrimmedNameAndReturnsResponse() {
		Branch branch = new Branch("branch-1", "Centro", new ArrayList<>());
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>(List.of(branch)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));
		when(franchiseRepository.save(any(Franchise.class))).thenAnswer(invocation -> invocation.getArgument(0));

		BranchResponse response = franchiseService.updateBranchName(
				"franchise-1",
				"branch-1",
				new UpdateNameRequest("  Norte  "));

		assertThat(response.getId()).isEqualTo("branch-1");
		assertThat(response.getName()).isEqualTo("Norte");
		assertThat(response.getProducts()).isEmpty();

		ArgumentCaptor<Franchise> captor = ArgumentCaptor.forClass(Franchise.class);
		verify(franchiseRepository).save(captor.capture());
		assertThat(captor.getValue().getBranches().getFirst().getName()).isEqualTo("Norte");
	}

	@Test
	void updateBranchName_WhenBranchMissing_ThrowsResourceNotFoundException() {
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>());
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		assertThatThrownBy(() -> franchiseService.updateBranchName(
						"franchise-1",
						"missing-branch",
						new UpdateNameRequest("Norte")))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing-branch");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void updateBranchName_WhenNameExists_ThrowsDuplicateNameException() {
		Branch centro = new Branch("branch-1", "Centro", new ArrayList<>());
		Branch norte = new Branch("branch-2", "Norte", new ArrayList<>());
		Franchise franchise = new Franchise(
				"franchise-1", "Nequi", new ArrayList<>(List.of(centro, norte)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		assertThatThrownBy(() -> franchiseService.updateBranchName(
						"franchise-1",
						"branch-1",
						new UpdateNameRequest("Norte")))
				.isInstanceOf(DuplicateNameException.class)
				.hasMessageContaining("Norte");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void updateProductName_persistsTrimmedNameAndReturnsResponse() {
		Product product = new Product("product-1", "Café", 10);
		Branch branch = new Branch("branch-1", "Centro", new ArrayList<>(List.of(product)));
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>(List.of(branch)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));
		when(franchiseRepository.save(any(Franchise.class))).thenAnswer(invocation -> invocation.getArgument(0));

		ProductResponse response = franchiseService.updateProductName(
				"franchise-1",
				"branch-1",
				"product-1",
				new UpdateNameRequest("  Capuchino  "));

		assertThat(response.getId()).isEqualTo("product-1");
		assertThat(response.getName()).isEqualTo("Capuchino");
		assertThat(response.getStock()).isEqualTo(10);

		ArgumentCaptor<Franchise> captor = ArgumentCaptor.forClass(Franchise.class);
		verify(franchiseRepository).save(captor.capture());
		assertThat(captor.getValue().getBranches().getFirst().getProducts().getFirst().getName())
				.isEqualTo("Capuchino");
	}

	@Test
	void updateProductName_WhenProductMissing_ThrowsResourceNotFoundException() {
		Branch branch = new Branch("branch-1", "Centro", new ArrayList<>());
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>(List.of(branch)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		assertThatThrownBy(() -> franchiseService.updateProductName(
						"franchise-1",
						"branch-1",
						"missing-product",
						new UpdateNameRequest("Capuchino")))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing-product");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void updateProductName_WhenNameExists_ThrowsDuplicateNameException() {
		Product cafe = new Product("product-1", "Café", 10);
		Product te = new Product("product-2", "Té", 5);
		Branch branch = new Branch("branch-1", "Centro", new ArrayList<>(List.of(cafe, te)));
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>(List.of(branch)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		assertThatThrownBy(() -> franchiseService.updateProductName(
						"franchise-1",
						"branch-1",
						"product-1",
						new UpdateNameRequest("Té")))
				.isInstanceOf(DuplicateNameException.class)
				.hasMessageContaining("Té");

		verify(franchiseRepository, never()).save(any());
	}

	@Test
	void getTopStockProducts_returnsTopProductForSingleBranch() {
		Product low = new Product("product-1", "Té", 5);
		Product high = new Product("product-2", "Café", 40);
		Branch branch = new Branch("branch-1", "Centro", new ArrayList<>(List.of(low, high)));
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>(List.of(branch)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		List<TopStockProductResponse> response = franchiseService.getTopStockProducts("franchise-1");

		assertThat(response).hasSize(1);
		assertThat(response.getFirst().getBranchId()).isEqualTo("branch-1");
		assertThat(response.getFirst().getBranchName()).isEqualTo("Centro");
		assertThat(response.getFirst().getProductId()).isEqualTo("product-2");
		assertThat(response.getFirst().getProductName()).isEqualTo("Café");
		assertThat(response.getFirst().getStock()).isEqualTo(40);
	}

	@Test
	void getTopStockProducts_returnsTopProductPerBranch() {
		Branch centro = new Branch(
				"branch-1",
				"Centro",
				new ArrayList<>(List.of(
						new Product("product-1", "Café", 40),
						new Product("product-2", "Té", 10))));
		Branch norte = new Branch(
				"branch-2",
				"Norte",
				new ArrayList<>(List.of(
						new Product("product-3", "Gaseosa", 15),
						new Product("product-4", "Agua", 25))));
		Franchise franchise = new Franchise(
				"franchise-1", "Nequi", new ArrayList<>(List.of(centro, norte)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		List<TopStockProductResponse> response = franchiseService.getTopStockProducts("franchise-1");

		assertThat(response).hasSize(2);
		assertThat(response.get(0).getBranchName()).isEqualTo("Centro");
		assertThat(response.get(0).getProductName()).isEqualTo("Café");
		assertThat(response.get(0).getStock()).isEqualTo(40);
		assertThat(response.get(1).getBranchName()).isEqualTo("Norte");
		assertThat(response.get(1).getProductName()).isEqualTo("Agua");
		assertThat(response.get(1).getStock()).isEqualTo(25);
	}

	@Test
	void getTopStockProducts_skipsEmptyBranches() {
		Branch withProducts = new Branch(
				"branch-1",
				"Centro",
				new ArrayList<>(List.of(new Product("product-1", "Café", 40))));
		Branch empty = new Branch("branch-2", "Norte", new ArrayList<>());
		Franchise franchise = new Franchise(
				"franchise-1", "Nequi", new ArrayList<>(List.of(withProducts, empty)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		List<TopStockProductResponse> response = franchiseService.getTopStockProducts("franchise-1");

		assertThat(response).hasSize(1);
		assertThat(response.getFirst().getBranchName()).isEqualTo("Centro");
	}

	@Test
	void getTopStockProducts_WhenTie_ReturnsFirstProductInOrder() {
		Product first = new Product("product-1", "Café", 20);
		Product second = new Product("product-2", "Té", 20);
		Branch branch = new Branch("branch-1", "Centro", new ArrayList<>(List.of(first, second)));
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>(List.of(branch)));
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		List<TopStockProductResponse> response = franchiseService.getTopStockProducts("franchise-1");

		assertThat(response).hasSize(1);
		assertThat(response.getFirst().getProductId()).isEqualTo("product-1");
		assertThat(response.getFirst().getProductName()).isEqualTo("Café");
	}

	@Test
	void getTopStockProducts_WhenNoBranches_ReturnsEmptyList() {
		Franchise franchise = new Franchise("franchise-1", "Nequi", new ArrayList<>());
		when(franchiseRepository.findById("franchise-1")).thenReturn(Optional.of(franchise));

		List<TopStockProductResponse> response = franchiseService.getTopStockProducts("franchise-1");

		assertThat(response).isEmpty();
	}

	@Test
	void getTopStockProducts_WhenFranchiseMissing_ThrowsResourceNotFoundException() {
		when(franchiseRepository.findById("missing")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> franchiseService.getTopStockProducts("missing"))
				.isInstanceOf(ResourceNotFoundException.class)
				.hasMessageContaining("missing");
	}
}
