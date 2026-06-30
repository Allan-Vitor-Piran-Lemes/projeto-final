package br.edu.utfpr.pb.pw45s.server.controller;

import br.edu.utfpr.pb.pw45s.server.dto.CategoryDTO;
import br.edu.utfpr.pb.pw45s.server.mapper.CategoryMapper;
import br.edu.utfpr.pb.pw45s.server.model.Category;
import br.edu.utfpr.pb.pw45s.server.service.ICategoryService;
import br.edu.utfpr.pb.pw45s.server.service.ICrudService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Categorias", description = "Operações de gerenciamento de categorias de produtos")
@RestController
@RequestMapping("categories")
public class CategoryController extends CrudController<Category, CategoryDTO, Long> {
    private final CategoryMapper categoryMapper;
    private static ICategoryService categoryService;

    public CategoryController(ICategoryService categoryService, CategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
        CategoryController.categoryService = categoryService;
    }

    @Override
    protected ICrudService<Category, Long> getService() {
        return categoryService;
    }

    @Override
    protected CategoryDTO toDto(Category entity) {
        return categoryMapper.toDto(entity);
    }

    @Override
    protected Category toEntity(CategoryDTO dto) {
        return categoryMapper.toEntity(dto);
    }
}