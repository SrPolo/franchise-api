package com.jpolanco.franchiseapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.jpolanco.franchiseapi.dto.request.CreateFranchiseRequest;
import com.jpolanco.franchiseapi.dto.response.FranchiseResponse;
import com.jpolanco.franchiseapi.exception.DuplicateNameException;
import com.jpolanco.franchiseapi.model.Franchise;
import com.jpolanco.franchiseapi.repository.FranchiseRepository;

@ExtendWith(MockitoExtension.class)
class FranchiseServiceTest {

	@Mock
	private FranchiseRepository franchiseRepository;

	@InjectMocks
	private FranchiseService franchiseService;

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
}
