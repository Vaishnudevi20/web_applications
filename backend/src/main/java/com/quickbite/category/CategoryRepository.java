package com.quickbite.category;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CategoryRepository extends JpaRepository<Category, Long> {
	List<Category> findByActiveTrueOrderByNameAsc();
	List<Category> findAllByOrderByNameAsc();
	Optional<Category> findByIdAndActiveTrue(Long id);
    Page<Category> findAllByActiveTrue(Pageable pageable);
}
