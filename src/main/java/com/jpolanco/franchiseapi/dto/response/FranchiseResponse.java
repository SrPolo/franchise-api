package com.jpolanco.franchiseapi.dto.response;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FranchiseResponse {

	private String id;
	private String name;
	private List<BranchResponse> branches = new ArrayList<>();
}
