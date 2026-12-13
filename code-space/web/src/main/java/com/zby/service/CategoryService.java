package com.zby.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.zby.model.pojo.Category;
import com.zby.vo.CategoryVo;

import java.util.List;

public interface CategoryService extends IService<Category> {
    List<CategoryVo> selectAllCategories();
}
