package com.dss.armoury.service;

import com.dss.armoury.config.ArmouryProperties;
import com.dss.armoury.config.ArmouryProperties.Category;
import com.dss.armoury.domain.CategoryColour;
import com.dss.armoury.domain.CategoryColourRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The set of categories (ids + labels) is a shared taxonomy defined in
 * application.yml. Colours are per-tenant: each faction may override the
 * default colour of any category, stored in the category_colour table.
 * Resolution = YAML category with its colour swapped for the tenant's
 * override when one exists.
 */
@Service
public class CategoryService {

    private static final Pattern HEX = Pattern.compile("^#([0-9a-fA-F]{3}|[0-9a-fA-F]{6})$");

    private final ArmouryProperties props;
    private final CategoryColourRepository overrides;

    public CategoryService(ArmouryProperties props, CategoryColourRepository overrides) {
        this.props = props;
        this.overrides = overrides;
    }

    /** The bare taxonomy with default colours, tenant-independent. */
    public List<Category> defaults() {
        return props.getCategories();
    }

    /** Categories for a tenant, with per-tenant colour overrides applied. */
    @Transactional(readOnly = true)
    public List<Category> all(Long tenantId) {
        Map<String, String> ov = overrides.findByTenantId(tenantId).stream()
                .collect(Collectors.toMap(CategoryColour::getCategoryId, CategoryColour::getColour));
        return props.getCategories().stream()
                .map(c -> ov.containsKey(c.id())
                        ? new Category(c.id(), c.label(), ov.get(c.id()))
                        : c)
                .toList();
    }

    /** Resolve one category for a tenant (colour override applied). */
    @Transactional(readOnly = true)
    public Optional<Category> find(Long tenantId, String id) {
        if (id == null || id.isBlank()) return Optional.empty();
        Optional<Category> base = props.getCategories().stream()
                .filter(c -> c.id().equalsIgnoreCase(id))
                .findFirst();
        if (base.isEmpty()) return base;
        Category c = base.get();
        return overrides.findByTenantIdAndCategoryId(tenantId, c.id())
                .map(o -> Optional.of(new Category(c.id(), c.label(), o.getColour())))
                .orElse(base);
    }

    /** True if the id is part of the shared taxonomy. */
    public boolean isKnownCategory(String id) {
        return id != null && props.getCategories().stream()
                .anyMatch(c -> c.id().equalsIgnoreCase(id));
    }

    /**
     * Set (or clear) a tenant's colour override for one category. A null/blank
     * colour removes the override, reverting that category to the YAML default.
     * Returns the resolved category after the change.
     */
    @Transactional
    public Category setColour(Long tenantId, String categoryId, String colour) {
        Category base = props.getCategories().stream()
                .filter(c -> c.id().equalsIgnoreCase(categoryId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown category: " + categoryId));

        String trimmed = colour == null ? null : colour.trim();

        if (trimmed == null || trimmed.isEmpty()) {
            overrides.findByTenantIdAndCategoryId(tenantId, base.id())
                    .ifPresent(overrides::delete);
            return base; // reverted to default
        }

        if (!HEX.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Colour must be a hex value like #e67e22");
        }

        CategoryColour row = overrides.findByTenantIdAndCategoryId(tenantId, base.id())
                .orElseGet(() -> {
                    CategoryColour c = new CategoryColour();
                    c.setTenantId(tenantId);
                    c.setCategoryId(base.id());
                    return c;
                });
        row.setColour(trimmed);
        overrides.save(row);
        return new Category(base.id(), base.label(), trimmed);
    }
}