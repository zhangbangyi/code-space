package com.zby.controller.tag;

import com.zby.common.utils.ResultUtil;
import com.zby.service.TagService;
import com.zby.vo.TagVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @author wuyanzhu
 */
@RestController
@RequestMapping("/tag")
@Tag(name = "标签管理")
public class TagController {
    private static final int DEFAULT_HOT_LIMIT = 12;
    private static final int MAX_HOT_LIMIT = 50;

    @Autowired
    private TagService tagService;

    @GetMapping("/hot")
    @Operation(summary = "热门标签")
    public ResultUtil<List<TagVo>> hotTags(@RequestParam(value = "limit", defaultValue = "12") int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), MAX_HOT_LIMIT);
        return ResultUtil.success(tagService.selectHotTags(safeLimit));
    }

    @GetMapping("/list")
    @Operation(summary = "全部标签")
    public ResultUtil<List<TagVo>> listTags() {
        return ResultUtil.success(tagService.selectAllTags());
    }
}
