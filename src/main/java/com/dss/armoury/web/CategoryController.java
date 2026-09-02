package com.dss.armoury.web;

import com.dss.armoury.auth.AuthContext;
import com.dss.armoury.config.ArmouryProperties.Category;
import com.dss.armoury.domain.Role;
import com.dss.armoury.service.CategoryService;
import com.dss.armoury.web.dto.Dtos.CategoryColourUpdate;
import com.dss.armoury.web.dto.Dtos.CategoryDto;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CategoryController {

    private final CategoryService categories;

    public CategoryController(CategoryService categories) {
        this.categories = categories;
    }

    /**
     * Populates the client's ownership dropdown and the settings colour editor.
     * Colours are resolved for the caller's tenant. Any faction member may read.
     */
    @GetMapping("/categories")
    public List<CategoryDto> categories(AuthContext auth) {
        requireMember(auth);
        return categories.all(auth.tenantId()).stream()
                .map(c -> new CategoryDto(c.id(), c.label(), c.colour()))
                .toList();
    }

    /**
     * Set this tenant's colour for one category. Leadership only. A blank colour
     * reverts the category to its shared default.
     */
    @PutMapping("/categories/{id}")
    public CategoryDto setColour(@PathVariable String id,
                                 @RequestBody(required = false) CategoryColourUpdate body,
                                 AuthContext auth) {
        requireLeadership(auth);
        try {
            Category c = categories.setColour(auth.tenantId(), id, body == null ? null : body.colour());
            return new CategoryDto(c.id(), c.label(), c.colour());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    private void requireMember(AuthContext auth) {
        if (auth == null || auth.factionBlocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a faction member");
        }
    }

    private void requireLeadership(AuthContext auth) {
        if (auth == null || auth.role() != Role.LEADERSHIP) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Leadership access required");
        }
    }
}