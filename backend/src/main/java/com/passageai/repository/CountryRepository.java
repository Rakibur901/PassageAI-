package com.passageai.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.passageai.model.Country;

public interface CountryRepository extends JpaRepository<Country, UUID> {
    Optional<Country> findByCountryCode(String countryCode);
}
