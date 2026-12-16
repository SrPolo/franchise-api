package com.jpolanco.franchiseapi.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateFranchiseRequest {

	@NotBlank(message = "el nombre no puede estar en blanco")
	private String name;
}
