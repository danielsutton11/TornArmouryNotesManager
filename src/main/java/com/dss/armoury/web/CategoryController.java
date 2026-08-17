package com.dss.armoury.web;

import com.dss.armoury.service.CategoryService;
import com.dss.armoury.web.dto.Dtos.CategoryDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CategoryController {

    private final CategoryService categories;

    public CategoryController(CategoryService categories) {
        this.categories = categories;
    }

    /** Populates the client's ownership dropdown. Any authenticated caller may read it. */
    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return categories.all().stream()
                .map(c -> new CategoryDto(c.id(), c.label(), c.colour()))
                .toList();
    }
}
