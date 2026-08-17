package com.dss.armoury.service;

import com.dss.armoury.config.ArmouryProperties;
import com.dss.armoury.config.ArmouryProperties.Category;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CategoryService {

    private final ArmouryProperties props;

    public CategoryService(ArmouryProperties props) {
        this.props = props;
    }

    public List<Category> all() {
        return props.getCategories();
    }

    public Optional<Category> find(String id) {
        if (id == null || id.isBlank()) return Optional.empty();
        return props.getCategories().stream()
                .filter(c -> c.id().equalsIgnoreCase(id))
                .findFirst();
    }
}
