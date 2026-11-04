package com.zby.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LikeResponse {
    /**
     * 操作后的最新点赞状态
     * - true: 当前用户已点赞
     * - false: 当前用户未点赞
     */
    private boolean liked;

    /**
     * 操作后的最新点赞总数
     */
    private long likeCount;
}
