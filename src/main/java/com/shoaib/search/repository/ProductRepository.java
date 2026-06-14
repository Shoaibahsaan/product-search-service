package com.shoaib.search.repository;

import com.shoaib.search.model.Product;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends ElasticsearchRepository<Product, String> {

    List<Product> findByCategory(String category);

    List<Product> findByBrand(String brand);

    List<Product> findByInStock(Boolean inStock);

    List<Product> findByPriceBetween(Double minPrice, Double maxPrice);
}
