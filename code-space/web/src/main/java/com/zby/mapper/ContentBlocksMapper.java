package com.zby.mapper;

import com.zby.model.pojo.ContentBlocks;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ContentBlocksMapper {
    int addContentBlocks(ContentBlocks contentBlocks);
}
