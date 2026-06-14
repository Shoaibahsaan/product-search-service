package com.shoaib.search.controller;

import com.shoaib.search.dto.SearchRequest;
import com.shoaib.search.dto.SearchResponse;
import com.shoaib.search.model.Product;
import com.shoaib.search.service.ProductSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SearchController {

    private final ProductSearchService searchService;

    /**
     * Full-text product search with faceted filtering
     * GET /api/v1/search?q=laptop&category=Electronics&minPrice=500&maxPrice=2000&page=0&size=20
     */
    @GetMapping
    public ResponseEntity<SearchResponse> search(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String brand,
        @RequestParam(required = false) Double minPrice,
        @RequestParam(required = false) Double maxPrice,
        @RequestParam(required = false) Boolean inStock,
        @RequestParam(defaultValue = "relevance") String sortBy,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        SearchRequest request = new SearchRequest();
        request.setQuery(q);
        request.setCategory(category);
        request.setBrand(brand);
        request.setMinPrice(minPrice);
        request.setMaxPrice(maxPrice);
        request.setInStock(inStock);
        request.setSortBy(sortBy);
        request.setPage(page);
        request.setSize(size);

        SearchResponse response = searchService.search(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Autocomplete suggestions
     * GET /api/v1/search/autocomplete?q=ipho
     */
    @GetMapping("/autocomplete")
    public ResponseEntity<List<String>> autocomplete(@RequestParam String q) {
        List<String> suggestions = searchService.autocomplete(q);
        return ResponseEntity.ok(suggestions);
    }

    /**
     * Index a single product (admin)
     * POST /api/v1/search/index
     */
    @PostMapping("/index")
    public ResponseEntity<Product> indexProduct(@RequestBody Product product) {
        Product indexed = searchService.indexProduct(product);
        return ResponseEntity.ok(indexed);
    }

    /**
     * Delete a product from index (admin)
     * DELETE /api/v1/search/index/{id}
     */
    @DeleteMapping("/index/{id}")
    public ResponseEntity<Void> deleteFromIndex(@PathVariable String id) {
        searchService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }
}
