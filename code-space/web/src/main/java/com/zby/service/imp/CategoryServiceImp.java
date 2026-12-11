package com.zby.service.imp;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zby.mapper.CategoryMapper;
import com.zby.model.pojo.Category;
import com.zby.service.CategoryService;
import com.zby.vo.CategoryVo;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryServiceImp extends ServiceImpl<CategoryMapper, Category> implements CategoryService {
    @Override
    public List<CategoryVo> selectAllCategories() {
        return baseMapper.selectAllCategories();
    }
}
