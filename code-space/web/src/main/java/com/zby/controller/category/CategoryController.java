package com.zby.controller.category;

import com.zby.common.utils.ResultUtil;
import com.zby.service.CategoryService;
import com.zby.vo.CategoryVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/category")
@Tag(name = "文章分类")
public class CategoryController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/list")
    @Operation(summary = "文章分类列表")
    public ResultUtil<List<CategoryVo>> listCategories() {
        return ResultUtil.success(categoryService.selectAllCategories());
    }
}
