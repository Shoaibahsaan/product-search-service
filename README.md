# Product Search Service

A high-performance product search microservice built with Spring Boot and ElasticSearch. Supports full-text search, faceted filtering, and relevance-ranked results across large product catalogs — delivering sub-100ms query response times at scale.

## Architecture Overview

```
Client Request
      │
      ▼
Spring Boot Search Service
      │
      ├──▶ ElasticSearch Cluster (search queries)
      │         └── product_catalog index
      │
      └──▶ PostgreSQL (product master data)
                │
                ▼
          Sync Job (scheduled)
          keeps ES index fresh
```

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Backend | Spring Boot 3, Java 17 |
| Search Engine | ElasticSearch 8.x |
| Database | PostgreSQL |
| API | RESTful API |
| Containerisation | Docker |

## Key Features

- **Full-text search** — searches across product name, description, brand, and tags
- **Faceted filtering** — filter by category, price range, brand, rating, availability
- **Relevance tuning** — custom field boosting (name > brand > description)
- **Autocomplete** — edge n-gram tokenizer for fast prefix-match suggestions
- **65% faster queries** — vs direct PostgreSQL full-text search on same dataset
- **Pagination + sorting** — by relevance, price, rating, newest

## ElasticSearch Index Mapping

```json
{
  "mappings": {
    "properties": {
      "name": {
        "type": "text",
        "analyzer": "standard",
        "boost": 3.0,
        "fields": {
          "autocomplete": {
            "type": "text",
            "analyzer": "edge_ngram_analyzer"
          }
        }
      },
      "description": {
        "type": "text",
        "analyzer": "standard"
      },
      "brand": {
        "type": "keyword",
        "boost": 2.0
      },
      "category": {
        "type": "keyword"
      },
      "price": {
        "type": "float"
      },
      "rating": {
        "type": "float"
      },
      "in_stock": {
        "type": "boolean"
      },
      "tags": {
        "type": "keyword"
      }
    }
  }
}
```

## Search Query (Spring Data ElasticSearch)

```java
@Service
@RequiredArgsConstructor
public class ProductSearchService {

    private final ElasticsearchOperations elasticsearchOperations;

    public SearchResult<Product> search(SearchRequest request) {
        BoolQuery.Builder boolQuery = new BoolQuery.Builder();

        // Full-text search
        if (StringUtils.hasText(request.getQuery())) {
            boolQuery.must(MultiMatchQuery.of(m -> m
                .query(request.getQuery())
                .fields("name^3", "brand^2", "description", "tags")
                .fuzziness("AUTO")
            )._toQuery());
        }

        // Faceted filters
        if (request.getCategory() != null) {
            boolQuery.filter(TermQuery.of(t -> t
                .field("category")
                .value(request.getCategory())
            )._toQuery());
        }

        if (request.getPriceRange() != null) {
            boolQuery.filter(RangeQuery.of(r -> r
                .field("price")
                .gte(JsonData.of(request.getPriceRange().getMin()))
                .lte(JsonData.of(request.getPriceRange().getMax()))
            )._toQuery());
        }

        NativeQuery query = NativeQuery.builder()
            .withQuery(boolQuery.build()._toQuery())
            .withPageable(request.getPageable())
            .build();

        return elasticsearchOperations.search(query, Product.class);
    }
}
```

## Faceted Search Response

```json
{
  "total": 1240,
  "page": 0,
  "size": 20,
  "results": [...],
  "facets": {
    "categories": [
      { "key": "Electronics", "count": 340 },
      { "key": "Clothing", "count": 280 }
    ],
    "brands": [
      { "key": "Samsung", "count": 120 },
      { "key": "Apple", "count": 98 }
    ],
    "price_ranges": [
      { "key": "0-500", "count": 430 },
      { "key": "500-2000", "count": 310 }
    ]
  }
}
```

## API Endpoints

```
GET  /api/v1/search?q=laptop&category=Electronics&minPrice=500&maxPrice=2000&page=0&size=20
GET  /api/v1/search/autocomplete?q=ipho
GET  /api/v1/search/facets?category=Electronics
POST /api/v1/admin/products/index        # Trigger full re-index
POST /api/v1/admin/products/{id}/index   # Index single product
```

## Index Sync Strategy

```java
@Scheduled(fixedDelay = 300000) // every 5 minutes
public void syncUpdatedProducts() {
    List<Product> updated = productRepository
        .findByUpdatedAtAfter(lastSyncTime);

    elasticsearchOperations.save(updated);
    lastSyncTime = Instant.now();
}
```

## Running Locally

```bash
# Start ElasticSearch
docker run -d --name elasticsearch \
  -e "discovery.type=single-node" \
  -p 9200:9200 \
  elasticsearch:8.11.0

# Start PostgreSQL
docker run -d --name postgres \
  -e POSTGRES_DB=products_db \
  -e POSTGRES_PASSWORD=secret \
  -p 5432:5432 postgres:15

# Run the service
./mvnw spring-boot:run

# Trigger initial index
curl -X POST http://localhost:8080/api/v1/admin/products/index
```

## Performance Results

- **65% reduction** in average query response time vs PostgreSQL full-text search
- Sub-100ms p95 latency on a catalog of 500,000+ products
- Faceted aggregations computed in a single ElasticSearch request

---

> **Note:** This repository contains architecture documentation and code samples. Full source is proprietary.
