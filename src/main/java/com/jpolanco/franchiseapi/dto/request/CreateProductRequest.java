package com.jpolanco.franchiseapi.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateProductRequest {

	@NotBlank(message = "el nombre no puede estar en blanco")
	private String name;

	@NotNull(message = "el stock es obligatorio")
	@Min(value = 0, message = "debe ser mayor o igual a 0")
	private Integer stock;
}
