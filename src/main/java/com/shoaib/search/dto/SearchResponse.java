package com.shoaib.search.dto;

import com.shoaib.search.model.Product;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class SearchResponse {
    private List<Product> results;
    private long total;
    private int page;
    private int size;
    private int totalPages;
    private Map<String, List<FacetEntry>> facets;

    @Data
    @Builder
    public static class FacetEntry {
        private String key;
        private long count;
    }
}
