package com.voltex.userservice.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.voltex.userservice.entity.user;

@Repository
public interface userRepository extends JpaRepository<user, Long> {

	Optional<user> findByEmail(String email);

	boolean existsByEmail(String email);
	
	Optional<user> findByIdAndActiveTrue(Long id); //look up an account only when it is active 

}
