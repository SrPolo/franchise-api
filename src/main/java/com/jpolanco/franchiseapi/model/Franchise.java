package com.jpolanco.franchiseapi.model;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "franchises")
public class Franchise {

	@Id
	private String id;

	@Indexed(unique = true)
	private String name;

	private List<Branch> branches = new ArrayList<>();
}
