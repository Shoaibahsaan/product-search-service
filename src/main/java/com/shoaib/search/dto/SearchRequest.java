package com.shoaib.search.dto;

import lombok.Data;

@Data
public class SearchRequest {
    private String query;
    private String category;
    private String brand;
    private Double minPrice;
    private Double maxPrice;
    private Boolean inStock;
    private String sortBy = "relevance"; // relevance, price_asc, price_desc, rating
    private int page = 0;
    private int size = 20;
}
