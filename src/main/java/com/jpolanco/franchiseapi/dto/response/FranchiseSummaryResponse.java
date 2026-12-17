package com.jpolanco.franchiseapi.dto.response;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FranchiseSummaryResponse {

	private String id;
	private String name;
	private List<BranchSummaryResponse> branches = new ArrayList<>();
}
