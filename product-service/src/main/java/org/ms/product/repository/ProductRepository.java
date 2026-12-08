package org.ms.product.repository;

import java.util.List;

import org.ms.product.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findAllByOrderById();
}
