package com.jpolanco.franchiseapi.repository;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.jpolanco.franchiseapi.model.Franchise;

public interface FranchiseRepository extends MongoRepository<Franchise, String> {

	boolean existsByName(String name);

	boolean existsByNameAndIdNot(String name, String id);
}
