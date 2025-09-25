package com.quickbite.product;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
	List<Product> findByActiveTrueOrderByNameAsc();
	List<Product> findByActiveTrueAndCategory_IdOrderByNameAsc(Long categoryId);
	Optional<Product> findByIdAndActiveTrue(Long id);
    Page<Product> findAllByActiveTrue(Pageable pageable);
    Page<Product> findAllByActiveTrueAndCategory_Id(Long categoryId, Pageable pageable);
}
