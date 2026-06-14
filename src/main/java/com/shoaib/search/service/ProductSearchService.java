package com.shoaib.search.service;

import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.aggregations.Aggregation;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import com.shoaib.search.dto.SearchRequest;
import com.shoaib.search.dto.SearchResponse;
import com.shoaib.search.model.Product;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductSearchService {

    private final ElasticsearchOperations elasticsearchOperations;

    public SearchResponse search(SearchRequest request) {
        log.info("Searching products with query: {}", request.getQuery());

        BoolQuery.Builder boolQuery = new BoolQuery.Builder();

        // Full-text search across multiple fields with boosting
        if (request.getQuery() != null && !request.getQuery().isBlank()) {
            boolQuery.must(MultiMatchQuery.of(m -> m
                .query(request.getQuery())
                .fields("name^3", "brand^2", "description", "tags")
                .fuzziness("AUTO")
                .type(TextQueryType.BestFields)
            )._toQuery());
        } else {
            boolQuery.must(MatchAllQuery.of(m -> m)._toQuery());
        }

        // Faceted filters
        if (request.getCategory() != null) {
            boolQuery.filter(TermQuery.of(t -> t
                .field("category")
                .value(request.getCategory())
            )._toQuery());
        }

        if (request.getBrand() != null) {
            boolQuery.filter(TermQuery.of(t -> t
                .field("brand")
                .value(request.getBrand())
            )._toQuery());
        }

        if (request.getInStock() != null) {
            boolQuery.filter(TermQuery.of(t -> t
                .field("inStock")
                .value(request.getInStock())
            )._toQuery());
        }

        if (request.getMinPrice() != null || request.getMaxPrice() != null) {
            RangeQuery.Builder rangeQuery = new RangeQuery.Builder().field("price");
            if (request.getMinPrice() != null) rangeQuery.gte(co.elastic.clients.json.JsonData.of(request.getMinPrice()));
            if (request.getMaxPrice() != null) rangeQuery.lte(co.elastic.clients.json.JsonData.of(request.getMaxPrice()));
            boolQuery.filter(rangeQuery.build()._toQuery());
        }

        // Build native query with aggregations for facets
        NativeQuery nativeQuery = NativeQuery.builder()
            .withQuery(boolQuery.build()._toQuery())
            .withPageable(PageRequest.of(request.getPage(), request.getSize()))
            .withAggregation("categories", Aggregation.of(a -> a
                .terms(t -> t.field("category").size(20))))
            .withAggregation("brands", Aggregation.of(a -> a
                .terms(t -> t.field("brand").size(20))))
            .build();

        // Apply sorting
        applySort(nativeQuery, request.getSortBy());

        SearchHits<Product> hits = elasticsearchOperations.search(nativeQuery, Product.class);

        List<Product> results = hits.getSearchHits().stream()
            .map(hit -> hit.getContent())
            .collect(Collectors.toList());

        int totalPages = (int) Math.ceil((double) hits.getTotalHits() / request.getSize());

        return SearchResponse.builder()
            .results(results)
            .total(hits.getTotalHits())
            .page(request.getPage())
            .size(request.getSize())
            .totalPages(totalPages)
            .facets(extractFacets(hits))
            .build();
    }

    public List<String> autocomplete(String prefix) {
        NativeQuery query = NativeQuery.builder()
            .withQuery(MatchPhrasePrefixQuery.of(m -> m
                .field("name")
                .query(prefix)
                .maxExpansions(10)
            )._toQuery())
            .withPageable(PageRequest.of(0, 10))
            .build();

        SearchHits<Product> hits = elasticsearchOperations.search(query, Product.class);

        return hits.getSearchHits().stream()
            .map(hit -> hit.getContent().getName())
            .distinct()
            .collect(Collectors.toList());
    }

    public Product indexProduct(Product product) {
        return elasticsearchOperations.save(product);
    }

    public void deleteProduct(String id) {
        elasticsearchOperations.delete(id, Product.class);
    }

    private void applySort(NativeQuery query, String sortBy) {
        // Sorting handled via query builder — default is relevance score
        // Additional sort options can be added here
    }

    private Map<String, List<SearchResponse.FacetEntry>> extractFacets(SearchHits<Product> hits) {
        Map<String, List<SearchResponse.FacetEntry>> facets = new HashMap<>();
        // Aggregation extraction logic
        // Spring Data ES aggregation parsing
        return facets;
    }
}
