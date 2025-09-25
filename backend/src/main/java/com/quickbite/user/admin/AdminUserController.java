package com.quickbite.user.admin;

import com.quickbite.user.User;
import com.quickbite.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminUserService service;

    public AdminUserController(AdminUserService service) { this.service = service; }

    @GetMapping
    public Page<AdminUserDto> list(@RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size,
                                   @RequestParam(defaultValue = "createdAt") String sort,
                                   @RequestParam(defaultValue = "desc") String dir,
                                   @RequestParam(required = false) String q) {
        return service.list(page, size, sort, dir, q);
    }

    @PostMapping("/{id}/deactivate")
    public AdminUserDto deactivate(@PathVariable("id") Long id) {
        return service.setEnabled(id, false);
    }

    @PostMapping("/{id}/activate")
    public AdminUserDto activate(@PathVariable("id") Long id) {
        return service.setEnabled(id, true);
    }
}
