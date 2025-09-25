package com.quickbite.product;

import com.quickbite.product.dto.CreateProductRequest;
import com.quickbite.product.dto.ProductDto;
import com.quickbite.product.dto.AdminProductDto;
import com.quickbite.product.dto.UpdateProductRequest;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import io.micrometer.core.instrument.Timer;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.quickbite.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/products")
@Tag(name = "Products", description = "Operations for querying and managing products")
public class ProductController {

    private final ProductService service;
    private final Timer productListTimer;
    public ProductController(ProductService service, Timer productListTimer) { this.service = service; this.productListTimer = productListTimer; }

    @GetMapping
    @Operation(summary = "List products (paginated)",
        description = "Returns active products optionally filtered by category, with pagination & validated sorting.",
        responses = {
            @ApiResponse(responseCode = "200", description = "Page of products",
                content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = PageResponse.class)))
        })
    @Parameters({
        @Parameter(name = "categoryId", description = "Filter by category id", required = false),
        @Parameter(name = "q", description = "Case-insensitive keyword to match name or description", required = false),
        @Parameter(name = "page", description = "Zero-based page index (>=0)", required = false),
        @Parameter(name = "size", description = "Page size (1-100)", required = false),
        @Parameter(name = "sort", description = "Sort field (allowed: name, price, id, createdAt, updatedAt)", required = false),
        @Parameter(name = "dir", description = "Sort direction asc|desc", required = false)
    })
    public PageResponse<ProductDto> list(@RequestParam(required = false) Long categoryId,
                     @RequestParam(required = false) String q,
                     @RequestParam(defaultValue = "0") int page,
                     @RequestParam(defaultValue = "20") int size,
                     @RequestParam(defaultValue = "name") String sort,
                     @RequestParam(defaultValue = "asc") String dir,
                     HttpServletRequest request,
                     HttpServletResponse response) {
        long start = System.nanoTime();
        boolean defaultFirstPage = page == 0 && (q == null || q.isBlank()) && categoryId == null && "name".equals(sort) && "asc".equalsIgnoreCase(dir);
        if (defaultFirstPage) {
            String ifNoneMatch = request.getHeader("If-None-Match");
            PageResponse<ProductDto> maybe = service.firstPageWithEtagValidation(ifNoneMatch, size);
            if (maybe == null) {
                response.setStatus(HttpServletResponse.SC_NOT_MODIFIED);
                response.setHeader("ETag", ifNoneMatch);
                productListTimer.record(System.nanoTime() - start, java.util.concurrent.TimeUnit.NANOSECONDS);
                return null;
            }
            String etag = service.currentFirstPageEtagIfCached();
            if (etag != null) {
                response.setHeader("ETag", etag);
            }
            productListTimer.record(System.nanoTime() - start, java.util.concurrent.TimeUnit.NANOSECONDS);
            return maybe;
        }
        PageResponse<ProductDto> normal = service.page(categoryId, q, page, size, sort, dir);
        productListTimer.record(System.nanoTime() - start, java.util.concurrent.TimeUnit.NANOSECONDS);
        return normal;
    }

    @GetMapping("/{id}")
    public ProductDto getPublic(@PathVariable("id") Long id) { return service.getPublic(id); }

    @GetMapping("/admin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminProductDto getAdmin(@PathVariable("id") Long id) { return service.getAdmin(id); }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductDto> create(@RequestBody @Valid CreateProductRequest req) { return ResponseEntity.ok(service.create(req)); }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductDto update(@PathVariable("id") Long id, @RequestBody @Valid UpdateProductRequest req) { return service.update(id, req); }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) { service.delete(id); return ResponseEntity.noContent().build(); }
}
