package com.zby.service.imp;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.zby.common.exception.BlogException;
import com.zby.common.utils.ResultUtil;
import com.zby.mapper.ArticleMapper;
import com.zby.mapper.CommentMapper;
import com.zby.mapper.MessageMapper;
import com.zby.mapper.UserMapper;
import com.zby.model.enums.MessageTypeEnum;
import com.zby.model.pojo.Article;
import com.zby.model.pojo.Comment;
import com.zby.model.pojo.Message;
import com.zby.model.pojo.User;
import com.zby.service.MessageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author wuyanzhu
 */
@Service
public class MessageServiceImp implements MessageService {
    private static final Logger log = LoggerFactory.getLogger(MessageServiceImp.class);

    /** 消息正文里引用评论内容的最大展示长度 */
    private static final int SNIPPET_LENGTH = 60;
    private static final int DEFAULT_LIST_LIMIT = 50;
    private static final int MAX_LIST_LIMIT = 200;
    /** 系统通知发给全站时的扫描上限，防止误操作把消息表写爆 */
    private static final int MAX_BROADCAST_USERS = 5000;

    @Autowired
    private MessageMapper messageMapper;
    @Autowired
    private ArticleMapper articleMapper;
    @Autowired
    private CommentMapper commentMapper;
    @Autowired
    private UserMapper userMapper;

    @Override
    public void notifyOnComment(Comment comment) {
        if (comment == null || comment.getArticleId() == null) {
            return;
        }
        try {
            Article article = articleMapper.selectById(comment.getArticleId());
            if (article == null) {
                return;
            }
            Integer receiverId;
            MessageTypeEnum type;
            if (comment.getParentId() == null) {
                receiverId = article.getUserId();
                type = MessageTypeEnum.COMMENT;
            } else {
                // 回复只通知被回复的人：一条回复同时给文章作者再发一条，噪声大于价值
                Comment parent = commentMapper.selectById(comment.getParentId());
                if (parent == null) {
                    return;
                }
                receiverId = parent.getUserId();
                type = MessageTypeEnum.REPLY;
            }
            save(receiverId, comment.getUserId(), type, article, snippet(comment.getContent()));
        } catch (Exception e) {
            log.warn("生成评论消息失败，不影响评论本身，articleId={}", comment.getArticleId(), e);
        }
    }

    @Override
    public void notifyOnInteraction(Integer articleId, Integer actorId, MessageTypeEnum type, boolean active) {
        if (articleId == null || actorId == null
                || (type != MessageTypeEnum.LIKE && type != MessageTypeEnum.COLLECT)) {
            return;
        }
        try {
            if (!active) {
                withdraw(articleId, actorId, type);
                return;
            }
            Article article = articleMapper.selectById(articleId);
            if (article == null) {
                return;
            }
            save(article.getUserId(), actorId, type, article, null);
        } catch (Exception e) {
            log.warn("生成互动消息失败，不影响本次操作，articleId={}，type={}", articleId, type, e);
        }
    }

    @Override
    public ResultUtil<List<Message>> getMyMessages(Integer userId, boolean onlyUnread, int limit) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getReceiverId, userId)
                .eq(onlyUnread, Message::getIsRead, false)
                .orderByDesc(Message::getCreatedAt)
                .orderByDesc(Message::getId)
                // limit 已夹在 1..MAX_LIST_LIMIT 的整数，拼接不引入外部输入
                .last("limit " + clampLimit(limit));
        return ResultUtil.success(messageMapper.selectList(wrapper));
    }

    @Override
    public ResultUtil<Integer> getUnreadCount(Integer userId) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getReceiverId, userId).eq(Message::getIsRead, false);
        return ResultUtil.success(Math.toIntExact(messageMapper.selectCount(wrapper)));
    }

    @Override
    public int markRead(Integer userId, Integer messageId, boolean read) {
        // 先取出来确认归属，再整行按主键更新：越权在这一步就被挡掉，也省掉一条 update 的条件包装器
        Message message = requireOwned(userId, messageId);
        message.setIsRead(read);
        return messageMapper.updateById(message);
    }

    @Override
    public int markAllRead(Integer userId) {
        LambdaUpdateWrapper<Message> update = new LambdaUpdateWrapper<>();
        update.eq(Message::getReceiverId, userId).eq(Message::getIsRead, false).set(Message::getIsRead, true);
        return messageMapper.update(null, update);
    }

    @Override
    public int deleteMessage(Integer userId, Integer messageId) {
        requireOwned(userId, messageId);
        return messageMapper.deleteById(messageId);
    }

    @Override
    public int clearMessages(Integer userId) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getReceiverId, userId);
        return messageMapper.delete(wrapper);
    }

    @Override
    public int sendSystemMessage(Integer receiverId, String title, String content) {
        if (StrUtil.isBlank(title)) {
            throw new BlogException(4106, "通知标题不能为空");
        }
        if (receiverId != null) {
            requireUser(receiverId);
            return insert(build(title, content, null)) ? 1 : 0;
        }
        List<User> users = userMapper.selectList(null);
        int count = 0;
        for (User user : users.stream().limit(MAX_BROADCAST_USERS).toList()) {
            if (user.getId() != null && insert(build(title, content, user.getId()))) {
                count++;
            }
        }
        return count;
    }

    /** 系统通知的接收者：显式指定就发给一个人，否则群发给全站用户 */
    private Message build(String title, String content, Integer receiverId) {
        Message message = new Message();
        message.setReceiverId(receiverId);
        message.setType(MessageTypeEnum.SYSTEM);
        message.setSenderName("系统");
        message.setTitle(title);
        message.setContent(snippet(content));
        message.setIsRead(false);
        return message;
    }

    private void requireUser(Integer userId) {
        if (userMapper.selectById(userId) == null) {
            throw new BlogException(4107, "接收用户不存在");
        }
    }

    /**
     * 写入一条通知。
     *
     * 自己触发的事件不打扰自己（评论自己的文章、给自己点赞），否则用户每次自测都会被自己的消息刷屏。
     */
    private void save(Integer receiverId, Integer senderId, MessageTypeEnum type, Article article, String quote) {
        if (receiverId == null || (senderId != null && receiverId.equals(senderId))) {
            return;
        }
        String actor = displayName(senderId);
        String articleTitle = StrUtil.blankToDefault(article.getTitle(), "未命名文章");
        Message message = new Message();
        message.setReceiverId(receiverId);
        message.setSenderId(senderId);
        message.setSenderName(actor);
        message.setType(type);
        message.setArticleId(article.getId());
        message.setIsRead(false);
        switch (type) {
            case COMMENT -> {
                message.setTitle("文章收到新评论");
                message.setContent(StrUtil.format("「{}」评论了你的文章《{}》{}", actor, articleTitle, quote));
            }
            case REPLY -> {
                message.setTitle("评论收到回复");
                message.setContent(StrUtil.format("「{}」回复了你在《{}》下的评论{}", actor, articleTitle, quote));
            }
            case LIKE -> {
                message.setTitle("文章收到点赞");
                message.setContent(StrUtil.format("「{}」赞了你的文章《{}》", actor, articleTitle));
            }
            case COLLECT -> {
                message.setTitle("文章被收藏");
                message.setContent(StrUtil.format("「{}」收藏了你的文章《{}》", actor, articleTitle));
            }
            default -> {
                return;
            }
        }
        insert(message);
    }

    private boolean insert(Message message) {
        return messageMapper.insert(message) > 0;
    }

    /**
     * 撤回此前由同一互动产生的通知。
     *
     * 已读与否都撤：取消点赞后那条"有人赞了你"已经是假信息，留着比标成已读更糟。
     */
    private void withdraw(Integer articleId, Integer actorId, MessageTypeEnum type) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getArticleId, articleId)
                .eq(Message::getSenderId, actorId)
                .eq(Message::getType, type);
        messageMapper.delete(wrapper);
    }

    /** 确认消息存在且属于当前用户，否则按"不存在或无权限"处理，不泄露别人的消息是否存在 */
    private Message requireOwned(Integer userId, Integer messageId) {
        Message message = messageMapper.selectById(messageId);
        if (message == null || !message.getReceiverId().equals(userId)) {
            throw new BlogException(4105, "消息不存在或无权限");
        }
        return message;
    }

    private String displayName(Integer userId) {
        if (userId == null) {
            return "系统";
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            return "匿名用户";
        }
        return StrUtil.blankToDefault(user.getAuthorName(), StrUtil.blankToDefault(user.getUsername(), "匿名用户"));
    }

    /** 把引用内容压成一行短摘录，超长省略，避免消息正文撑爆列 */
    private String snippet(String content) {
        if (StrUtil.isBlank(content)) {
            return "";
        }
        String flat = content.replaceAll("\\s+", " ").trim();
        if (flat.isEmpty()) {
            return "";
        }
        return flat.length() > SNIPPET_LENGTH
                ? "：" + flat.substring(0, SNIPPET_LENGTH) + "…"
                : "：" + flat;
    }

    private int clampLimit(int limit) {
        return Math.min(Math.max(limit, 1), MAX_LIST_LIMIT);
    }
}
