package com.zby.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 站内消息类型：决定文案与图标，取消动作会按类型撤回对应通知 */
@AllArgsConstructor
@Getter
public enum MessageTypeEnum implements BaseEnum {
    COMMENT(1, "评论"),
    REPLY(2, "回复"),
    LIKE(3, "点赞"),
    COLLECT(4, "收藏"),
    SYSTEM(5, "系统");

    @EnumValue
    private final Integer code;

    @JsonValue
    private final String name;
}
