package com.zby.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.zby.common.exception.BlogException;
import com.zby.mapper.ArticleMapper;
import com.zby.mapper.CommentMapper;
import com.zby.mapper.MessageMapper;
import com.zby.mapper.UserMapper;
import com.zby.model.enums.MessageTypeEnum;
import com.zby.model.pojo.Article;
import com.zby.model.pojo.Comment;
import com.zby.model.pojo.Message;
import com.zby.model.pojo.User;
import com.zby.service.imp.MessageServiceImp;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 通知写入的全部规则都在这里锁死：写给谁、什么情况下不写、失败能不能吞掉。
 *
 * 用纯 Mockito 而不是 MockMvc，因为这里的重点是"评论/点赞主流程绝不被通知带倒"。
 */
@ExtendWith(MockitoExtension.class)
class MessageServiceImpTests {
    @Mock
    private MessageMapper messageMapper;
    @Mock
    private ArticleMapper articleMapper;
    @Mock
    private CommentMapper commentMapper;
    @Mock
    private UserMapper userMapper;
    @InjectMocks
    private MessageServiceImp messageService;

    /**
     * 条件包装器要把 lambda 解析成列名，靠的是 MyBatis-Plus 启动时建的实体元数据缓存。
     * 纯 Mockito 环境里没有这一步，先手工登记，否则 set/eq 直接抛 "can not find lambda cache"。
     */
    @BeforeAll
    static void registerEntityMetadata() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Message.class);
    }

    private Article article(int id, int authorId) {
        Article article = new Article();
        article.setId(id);
        article.setUserId(authorId);
        article.setTitle("Vue 3 实战教程");
        return article;
    }

    private User user(int id, String authorName) {
        User user = new User();
        user.setId(id);
        user.setAuthorName(authorName);
        return user;
    }

    private Message insertCaptor() {
        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
        verify(messageMapper).insert(captor.capture());
        return captor.getValue();
    }

    @Test
    void rootCommentNotifiesArticleAuthor() {
        when(articleMapper.selectById(10)).thenReturn(article(10, 2));
        when(userMapper.selectById(3)).thenReturn(user(3, "前端小助手"));
        when(messageMapper.insert(any(Message.class))).thenReturn(1);

        Comment comment = new Comment();
        comment.setArticleId(10);
        comment.setUserId(3);
        comment.setContent("写得很清楚，感谢分享");
        messageService.notifyOnComment(comment);

        Message saved = insertCaptor();
        assertEquals(2, saved.getReceiverId(), "接收人应是文章作者");
        assertEquals(3, saved.getSenderId());
        assertEquals(MessageTypeEnum.COMMENT, saved.getType());
        assertEquals(10, saved.getArticleId());
        assertEquals("前端小助手", saved.getSenderName());
        assertFalse(saved.getIsRead());
        assertTrue(saved.getContent().contains("《Vue 3 实战教程》"), saved.getContent());
        assertTrue(saved.getContent().contains("写得很清楚"), saved.getContent());
    }

    @Test
    void replyNotifiesParentAuthorOnceInsteadOfBoth() {
        when(articleMapper.selectById(10)).thenReturn(article(10, 2));
        Comment parent = new Comment();
        parent.setId(7);
        parent.setUserId(4);
        when(commentMapper.selectById(7)).thenReturn(parent);
        when(userMapper.selectById(3)).thenReturn(user(3, "技术大牛"));
        when(messageMapper.insert(any(Message.class))).thenReturn(1);

        Comment reply = new Comment();
        reply.setArticleId(10);
        reply.setUserId(3);
        reply.setParentId(7);
        reply.setContent("补充一点");
        messageService.notifyOnComment(reply);

        Message saved = insertCaptor();
        assertEquals(4, saved.getReceiverId(), "回复应通知被回复的人");
        assertEquals(MessageTypeEnum.REPLY, saved.getType());
        // 文章作者（id=2）不应再收到第二条
        verify(messageMapper, times(1)).insert(any(Message.class));
    }

    @Test
    void actingOnYourOwnContentSendsNoNotification() {
        when(articleMapper.selectById(10)).thenReturn(article(10, 2));
        Comment comment = new Comment();
        comment.setArticleId(10);
        comment.setUserId(2);
        comment.setContent("自己顶一下");
        messageService.notifyOnComment(comment);

        messageService.notifyOnInteraction(10, 2, MessageTypeEnum.LIKE, true);

        verify(messageMapper, never()).insert(any(Message.class));
    }

    @Test
    void unlikeWithdrawsTheNotificationItCreated() {
        messageService.notifyOnInteraction(10, 3, MessageTypeEnum.LIKE, false);

        verify(messageMapper).delete(any(LambdaQueryWrapper.class));
        verify(messageMapper, never()).insert(any(Message.class));
    }

    @Test
    void collectNotifiesAuthorAndIsolatedFromLike() {
        when(articleMapper.selectById(10)).thenReturn(article(10, 2));
        when(userMapper.selectById(3)).thenReturn(user(3, "收藏党"));
        when(messageMapper.insert(any(Message.class))).thenReturn(1);

        messageService.notifyOnInteraction(10, 3, MessageTypeEnum.COLLECT, true);

        assertEquals(MessageTypeEnum.COLLECT, insertCaptor().getType());
    }

    @Test
    void failingNotificationNeverBreaksTheMainFlow() {
        when(articleMapper.selectById(10)).thenThrow(new RuntimeException("db offline"));

        Comment comment = new Comment();
        comment.setArticleId(10);
        comment.setUserId(3);
        comment.setContent("评论");
        assertDoesNotThrow(() -> messageService.notifyOnComment(comment));
        assertDoesNotThrow(() -> messageService.notifyOnInteraction(10, 3, MessageTypeEnum.LIKE, true));
        verify(messageMapper, never()).insert(any(Message.class));
    }

    @Test
    void longCommentsAreQuotedAsOneLineSnippet() {
        when(articleMapper.selectById(10)).thenReturn(article(10, 2));
        when(userMapper.selectById(3)).thenReturn(user(3, "长评用户"));
        when(messageMapper.insert(any(Message.class))).thenReturn(1);

        Comment comment = new Comment();
        comment.setArticleId(10);
        comment.setUserId(3);
        comment.setContent("第一行\n第二行 " + "细节".repeat(80));
        messageService.notifyOnComment(comment);

        String content = insertCaptor().getContent();
        assertFalse(content.contains("\n"), "消息正文不应带换行");
        assertTrue(content.length() < 200, "超长评论要截断，实际长度=" + content.length());
    }

    @Test
    void messagesOfOthersCannotBeReadOrMutated() {
        Message foreign = new Message();
        foreign.setId(5);
        foreign.setReceiverId(99);
        when(messageMapper.selectById(5)).thenReturn(foreign);

        BlogException error = assertThrows(BlogException.class, () -> messageService.markRead(1, 5, true));
        assertEquals(4105, error.getCode());
        assertThrows(BlogException.class, () -> messageService.deleteMessage(1, 5));
        verify(messageMapper, never()).updateById(any(Message.class));
    }

    @Test
    void markReadAppliesToOwnMessage() {
        Message mine = new Message();
        mine.setId(5);
        mine.setReceiverId(1);
        mine.setIsRead(false);
        when(messageMapper.selectById(5)).thenReturn(mine);
        when(messageMapper.updateById(any(Message.class))).thenReturn(1);

        assertEquals(1, messageService.markRead(1, 5, true));

        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
        verify(messageMapper).updateById(captor.capture());
        assertTrue(captor.getValue().getIsRead());
        assertEquals(1, captor.getValue().getReceiverId());
    }

    @Test
    void markAllReadOnlyTouchesUnreadRowsOfThisUser() {
        when(messageMapper.update(any(), any())).thenReturn(3);

        assertEquals(3, messageService.markAllRead(1));

        ArgumentCaptor<Wrapper<Message>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(messageMapper).update(any(), captor.capture());
        String sql = captor.getValue().getSqlSegment();
        assertTrue(sql.contains("receiver_id"), sql);
        assertTrue(sql.contains("is_read"), sql);
    }

    @Test
    void missingBroadcastTargetIsRejected() {
        when(userMapper.selectById(404)).thenReturn(null);
        assertThrows(BlogException.class, () -> messageService.sendSystemMessage(404, "维护通知", "今晚停机"));
        assertThrows(BlogException.class, () -> messageService.sendSystemMessage(1, " ", "内容"));
        verify(messageMapper, never()).insert(any(Message.class));
    }
}
