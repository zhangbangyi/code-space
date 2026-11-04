package com.zby.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 收藏 / 取消收藏后的最新状态
 */
@Data
@AllArgsConstructor
public class CollectResponse {
    /**
     * 操作后当前用户是否处于已收藏状态
     */
    private boolean collected;

    /**
     * 操作后该文章的收藏总数
     */
    private Integer collectCount;
}
