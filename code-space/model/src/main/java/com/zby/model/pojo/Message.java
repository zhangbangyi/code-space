package com.zby.model.pojo;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zby.model.enums.MessageTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.AutoColumn;
import org.dromara.autotable.annotation.AutoTable;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

/**
 * 站内消息：一条记录只属于一个接收者，由评论/回复/点赞/收藏等事件生成
 *
 * @TableName message
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("message")
@AutoTable(value = "message", comment = "站内消息")
@TableIndex(name = "idx_message_receiver", fields = {"receiverId", "deleted", "createdAt"})
@Schema(description = "站内消息")
public class Message extends BasePojo {

    @Schema(description = "接收者用户ID")
    @AutoColumn(value = "receiver_id", notNull = true, comment = "接收者用户ID")
    private Integer receiverId;

    @Schema(description = "触发者用户ID，系统通知为空")
    @AutoColumn(value = "sender_id", comment = "触发者用户ID，系统通知为空")
    private Integer senderId;

    @Schema(description = "触发者昵称快照，改名不影响历史消息")
    @AutoColumn(value = "sender_name", length = 100, comment = "触发者昵称快照")
    private String senderName;

    @Schema(description = "消息类型")
    @AutoColumn(value = "type", type = MysqlTypeConstant.TINYINT, notNull = true,
            comment = "1-评论，2-回复，3-点赞，4-收藏，5-系统")
    private MessageTypeEnum type;

    @Schema(description = "消息标题")
    @AutoColumn(value = "title", length = 200, notNull = true, comment = "消息标题")
    private String title;

    @Schema(description = "消息正文")
    @AutoColumn(value = "content", length = 500, comment = "消息正文")
    private String content;

    @Schema(description = "关联文章ID，用于跳转")
    @AutoColumn(value = "article_id", comment = "关联文章ID")
    private Integer articleId;

    /**
     * 字段名必须就叫 isRead：MyBatis-Plus 生成 `列 AS 属性` 的别名，
     * 属性叫 read 时会输出 `is_read AS read`，而 read 是 MySQL 保留字，直接语法报错。
     */
    @Schema(description = "是否已读")
    @TableField("is_read")
    @AutoColumn(value = "is_read", defaultValue = "0", notNull = true, comment = "0-未读，1-已读")
    private Boolean isRead;
}
