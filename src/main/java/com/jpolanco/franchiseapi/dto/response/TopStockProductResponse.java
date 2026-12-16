package com.jpolanco.franchiseapi.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TopStockProductResponse {

	private String branchId;
	private String branchName;
	private String productId;
	private String productName;
	private int stock;
}
