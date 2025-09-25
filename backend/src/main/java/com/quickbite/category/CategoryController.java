package com.quickbite.category;

import com.quickbite.category.dto.CategoryDto;
import com.quickbite.category.dto.CreateCategoryRequest;
import com.quickbite.category.dto.UpdateCategoryRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import com.quickbite.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/categories")
@Tag(name = "Categories", description = "Category operations including pagination")
public class CategoryController {

    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @GetMapping
    public List<CategoryDto> listActive() { return service.listActive(); }

    @GetMapping("/paged")
    @Operation(summary = "List active categories (paginated)")
    @Parameters({
            @Parameter(name = "page", description = "Zero-based page index (>=0)"),
            @Parameter(name = "size", description = "Page size (1-100)"),
            @Parameter(name = "sort", description = "Sort field (name|id)"),
            @Parameter(name = "dir", description = "Sort direction asc|desc")
    })
    public PageResponse<CategoryDto> page(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "20") int size,
                                          @RequestParam(required = false) String sort,
                                          @RequestParam(required = false) String dir) {
        return service.pageActive(page, size, sort, dir);
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public List<CategoryDto> listAll() { return service.listAll(); }

    @GetMapping("/{id}")
    public CategoryDto getPublic(@PathVariable("id") Long id) { return service.getPublic(id); }

    @GetMapping("/admin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryDto getAdmin(@PathVariable("id") Long id) { return service.getAdmin(id); }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CategoryDto> create(@RequestBody @Valid CreateCategoryRequest req) {
        return ResponseEntity.ok(service.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryDto update(@PathVariable("id") Long id, @RequestBody @Valid UpdateCategoryRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
