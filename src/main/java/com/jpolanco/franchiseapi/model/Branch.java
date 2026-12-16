package com.jpolanco.franchiseapi.model;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Branch {

	private String id;
	private String name;
	private List<Product> products = new ArrayList<>();
}
