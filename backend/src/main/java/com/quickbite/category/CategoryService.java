package com.quickbite.category;

import com.quickbite.audit.AuditAction;
import com.quickbite.audit.TrackAudit;
import com.quickbite.category.dto.CategoryDto;
import com.quickbite.category.dto.CreateCategoryRequest;
import com.quickbite.category.dto.UpdateCategoryRequest;
import com.quickbite.common.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import com.quickbite.common.PageResponse;

@Service
public class CategoryService {

    private final CategoryRepository repository;
    private final CategoryMapper mapper;

    public CategoryService(CategoryRepository repository, CategoryMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<CategoryDto> listActive() {
        return repository.findByActiveTrueOrderByNameAsc().stream().map(mapper::toDto).toList();
    }

    public PageResponse<CategoryDto> pageActive(int page, int size, String sort, String dir) {
        if (page < 0) throw new IllegalArgumentException("page must be >= 0");
        if (size <= 0 || size > 100) throw new IllegalArgumentException("size must be between 1 and 100");
        String sortProp = (sort == null || sort.isBlank()) ? "name" : sort;
        if (!sortProp.equals("name") && !sortProp.equals("id")) {
            sortProp = "name"; // fallback
        }
        Sort.Direction direction = (dir != null && dir.equalsIgnoreCase("desc")) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortProp));
        Page<Category> result = repository.findAllByActiveTrue(pageable);
        List<CategoryDto> dtos = result.getContent().stream().map(mapper::toDto).toList();
        return new PageResponse<>(dtos, result.getTotalElements(), result.getTotalPages(), page, size, sortProp, direction.name());
    }

    public List<CategoryDto> listAll() {
        return repository.findAllByOrderByNameAsc().stream().map(mapper::toDto).toList();
    }

    @Transactional
    @TrackAudit(action = AuditAction.CREATE, entity = "Category")
    public CategoryDto create(CreateCategoryRequest req) {
        Category c = Category.builder()
                .name(req.name())
                .description(req.description())
                .active(true)
                .build();
        Category saved = repository.save(c);
        return mapper.toDto(saved);
    }

    public CategoryDto getPublic(Long id) {
        Category c = repository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new NotFoundException("Category " + id + " not found"));
        return mapper.toDto(c);
    }

    public CategoryDto getAdmin(Long id) { return mapper.toDto(find(id)); }

    @Transactional
    @TrackAudit(action = AuditAction.UPDATE, entity = "Category", idParam = "id")
    public CategoryDto update(Long id, UpdateCategoryRequest req) {
        Category c = find(id);
        c.setName(req.name());
        c.setDescription(req.description());
        if (req.active() != null) c.setActive(req.active());
        return mapper.toDto(c);
    }

    @Transactional
    @TrackAudit(action = AuditAction.DELETE, entity = "Category", idParam = "id")
    public void delete(Long id) {
        Category c = find(id);
        c.setActive(false); // soft delete
    }

    private Category find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Category " + id + " not found"));
    }
}
