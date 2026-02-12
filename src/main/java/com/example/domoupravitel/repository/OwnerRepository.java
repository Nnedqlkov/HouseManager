package com.example.domoupravitel.repository;

import com.example.domoupravitel.model.Owner;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OwnerRepository extends JpaRepository<Owner, Long> {
}
