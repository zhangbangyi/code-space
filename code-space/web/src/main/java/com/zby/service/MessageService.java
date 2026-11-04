package com.zby.service;

import com.zby.common.utils.ResultUtil;
import com.zby.model.enums.MessageTypeEnum;
import com.zby.model.pojo.Comment;
import com.zby.model.pojo.Message;

import java.util.List;

/**
 * 站内消息：事件侧写入、接收者读取
 *
 * 通知是附属效果，任何情况下都不该让评论/点赞本身失败，所以写入方法全部返回 void 且内部吞异常。
 */
public interface MessageService {

    /** 新评论落库后调用：根评论通知文章作者，回复只通知被回复人（避免一次评论发两条） */
    void notifyOnComment(Comment comment);

    /**
     * 点赞/收藏切换后调用
     *
     * active=false 时撤回此前那条通知，避免"取消点赞"在消息列表里留下永久的假记录。
     */
    void notifyOnInteraction(Integer articleId, Integer actorId, MessageTypeEnum type, boolean active);

    ResultUtil<List<Message>> getMyMessages(Integer userId, boolean onlyUnread, int limit);

    ResultUtil<Integer> getUnreadCount(Integer userId);

    /** 标记已读/未读；消息不存在或不属于当前用户时抛业务异常 */
    int markRead(Integer userId, Integer messageId, boolean read);

    int markAllRead(Integer userId);

    int deleteMessage(Integer userId, Integer messageId);

    int clearMessages(Integer userId);

    /** 管理员发送系统通知，receiverId 为空表示发给全站用户 */
    int sendSystemMessage(Integer receiverId, String title, String content);
}
