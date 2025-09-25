package com.quickbite.product;

import com.quickbite.audit.AuditAction;
import com.quickbite.audit.TrackAudit;
import com.quickbite.category.Category;
import com.quickbite.category.CategoryRepository;
import com.quickbite.common.NotFoundException;
import com.quickbite.product.dto.CreateProductRequest;
import com.quickbite.product.dto.ProductDto;
import com.quickbite.product.dto.UpdateProductRequest;
import com.quickbite.product.dto.AdminProductDto;
import org.springframework.stereotype.Service;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import com.quickbite.common.PageResponse;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import org.springframework.data.jpa.domain.Specification;

@Service
public class ProductService {

    private final ProductRepository repository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper mapper;

    private record CachedFirstPage(PageResponse<ProductDto> page, String etag) {}
    private final Cache<String, CachedFirstPage> firstPageCache = Caffeine.newBuilder()
        .maximumSize(1)
        .expireAfterWrite(java.time.Duration.ofMinutes(5))
        .build();

    public ProductService(ProductRepository repository, CategoryRepository categoryRepository, ProductMapper mapper) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
        this.mapper = mapper;
    }

    private static final List<String> ALLOWED_SORTS = List.of("name","price","id","createdAt","updatedAt");

    @Transactional(readOnly = true)
    public PageResponse<ProductDto> page(Long categoryId, String q, int page, int size, String sort, String dir) {
        if (size <= 0) size = 20;
        if (size > 100) size = 100; // cap
        if (page < 0) page = 0;
            // validate page & size boundaries
            if (page < 0) {
                throw new IllegalArgumentException("page must be >= 0");
            }
            if (size <= 0 || size > 100) {
                throw new IllegalArgumentException("size must be between 1 and 100");
            }
        String sortProp = (sort == null || sort.isBlank()) ? "name" : sort;
        if (!ALLOWED_SORTS.contains(sortProp)) {
            sortProp = "name"; // fallback
        }
        Sort.Direction direction = (dir != null && dir.equalsIgnoreCase("desc")) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortProp));
        boolean cacheable = categoryId == null && page == 0 && sortProp.equals("name") && direction == Sort.Direction.ASC;
        if (cacheable) {
            CachedFirstPage cached = firstPageCache.getIfPresent("firstPage");
            if (cached != null && cached.page().size() == size) {
                return cached.page();
            }
        }

        Specification<Product> spec = (root, query, cb) -> cb.isTrue(root.get("active"));
        if (categoryId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId));
        }
        if (q != null && !q.isBlank()) {
            String pattern = "%" + q.trim().toLowerCase() + "%";
            Specification<Product> textSpec = (root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("description")), pattern)
            );
            spec = spec.and(textSpec);
        }

        Page<Product> result = repository.findAll(spec, pageable);
        List<ProductDto> dtos = result.getContent().stream().map(mapper::toDto).toList();
        PageResponse<ProductDto> response = new PageResponse<>(dtos, result.getTotalElements(), result.getTotalPages(), page, size, sortProp, direction.name());
        if (cacheable && (q == null || q.isBlank()) && categoryId == null) {
            String etag = computeEtag(dtos);
            firstPageCache.put("firstPage", new CachedFirstPage(response, etag));
        }
        return response;
    }

    public String currentFirstPageEtagIfCached() {
        CachedFirstPage c = firstPageCache.getIfPresent("firstPage");
        return c == null ? null : c.etag();
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductDto> firstPageWithEtagValidation(String ifNoneMatch, int size) {
        CachedFirstPage cached = firstPageCache.getIfPresent("firstPage");
        if (cached != null && cached.page().size() == size) {
            if (ifNoneMatch != null && ifNoneMatch.equals(cached.etag())) {
                return null; // signal not modified
            }
            return cached.page();
        }
        // build fresh first page
        PageResponse<ProductDto> fresh = page(null, null, 0, size, "name", "asc");
        CachedFirstPage newlyCached = firstPageCache.getIfPresent("firstPage");
        if (newlyCached != null) {
            // page() already cached it
            return newlyCached.page();
        }
        String etag = computeEtag(fresh.content());
        firstPageCache.put("firstPage", new CachedFirstPage(fresh, etag));
        return fresh;
    }

    private String computeEtag(List<ProductDto> dtos) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            StringBuilder sb = new StringBuilder();
            for (ProductDto d : dtos) {
                sb.append(d.id()).append(':').append(d.updatedAt()).append(';');
            }
            byte[] hash = md.digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return '"' + hex.substring(0, 32) + '"'; // truncate for brevity, quote per RFC
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    @Transactional(readOnly = true)
    public ProductDto getPublic(Long id) {
        Product p = repository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new NotFoundException("Product " + id + " not found"));
        return mapper.toDto(p);
    }

    public AdminProductDto getAdmin(Long id) { return mapper.toAdminDto(find(id)); }

    @Transactional
    @TrackAudit(action = AuditAction.CREATE, entity = "Product")
    public ProductDto create(CreateProductRequest req) {
        Category category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new NotFoundException("Category " + req.categoryId() + " not found"));
    Product p = Product.builder()
                .name(req.name())
                .description(req.description())
                .price(req.price())
                .category(category)
                .imagePath(req.imagePath())
                .active(true)
        .stock(req.stock())
                .build();
        ProductDto dto = mapper.toDto(repository.save(p));
        firstPageCache.invalidateAll();
        return dto;
    }

    @Transactional
    @TrackAudit(action = AuditAction.UPDATE, entity = "Product", idParam = "id")
    public ProductDto update(Long id, UpdateProductRequest req) {
        Product p = find(id);
        Category category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new NotFoundException("Category " + req.categoryId() + " not found"));
        p.setName(req.name());
        p.setDescription(req.description());
        p.setPrice(req.price());
        p.setCategory(category);
        p.setImagePath(req.imagePath());
        if (req.active() != null) p.setActive(req.active());
        if (req.stock() != null) p.setStock(req.stock());
        ProductDto dto = mapper.toDto(p);
        firstPageCache.invalidateAll();
        return dto;
    }

    @Transactional
    @TrackAudit(action = AuditAction.DELETE, entity = "Product", idParam = "id")
    public void delete(Long id) {
        Product p = find(id);
        p.setActive(false);
        firstPageCache.invalidateAll();
    }

    private Product find(Long id) { return repository.findById(id).orElseThrow(() -> new NotFoundException("Product " + id + " not found")); }
}
