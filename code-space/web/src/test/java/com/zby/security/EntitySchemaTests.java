package com.zby.security;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zby.model.pojo.*;
import org.dromara.autotable.annotation.*;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EntitySchemaTests {
    @Test
    void tableNamesMatchBothPersistenceFrameworks() {
        for (Class<?> entity : new Class<?>[]{User.class, UserInfo.class, Article.class,
                Category.class, Tags.class, ArticleTags.class, Comment.class,
                Likes.class, ArticleCollection.class, ContentBlocks.class, Toc.class, OperationLog.class,
                Message.class}) {
            assertEquals(entity.getAnnotation(TableName.class).value(),
                    entity.getAnnotation(AutoTable.class).value(), entity.getSimpleName());
        }
    }

    @Test
    void primaryKeyAndAuditDefaultsSupportGeneratedAndCustomInserts() throws Exception {
        var id = BasePojo.class.getDeclaredField("id");
        assertEquals(IdType.AUTO, id.getAnnotation(TableId.class).type());
        assertTrue(id.getAnnotation(PrimaryKey.class).autoIncrement());
        for (String name : new String[]{"createdAt", "updatedAt"}) {
            var column = BasePojo.class.getDeclaredField(name).getAnnotation(AutoColumn.class);
            assertTrue(column.notNull());
            assertEquals("CURRENT_TIMESTAMP", column.defaultValue());
        }
        assertEquals("0", BasePojo.class.getDeclaredField("deleted")
                .getAnnotation(AutoColumn.class).defaultValue());
    }

    @Test
    void presentationFieldsAreNotColumnsAndReservedNamesAreMapped() throws Exception {
        var children = Comment.class.getDeclaredField("children");
        assertFalse(children.getAnnotation(TableField.class).exist());
        assertNotNull(children.getAnnotation(Ignore.class));
        var order = Toc.class.getDeclaredField("order");
        assertEquals("sort_order", order.getAnnotation(AutoColumn.class).value());
        assertEquals("sort_order", order.getAnnotation(TableField.class).value());
        assertEquals("user_id", Likes.class.getDeclaredField("userId")
                .getAnnotation(AutoColumn.class).value());
        assertEquals("article_id", Likes.class.getDeclaredField("articleId")
                .getAnnotation(AutoColumn.class).value());
        assertEquals("user_id", ArticleCollection.class.getDeclaredField("userId")
                .getAnnotation(AutoColumn.class).value());
        assertEquals("article_id", ArticleCollection.class.getDeclaredField("articleId")
                .getAnnotation(AutoColumn.class).value());
        // read 是 MySQL 保留字：列名和属性名都必须带 is 前缀，否则 MP 会生成 `is_read AS read`
        assertEquals("is_read", Message.class.getDeclaredField("isRead")
                .getAnnotation(AutoColumn.class).value());
        assertEquals("is_read", Message.class.getDeclaredField("isRead")
                .getAnnotation(TableField.class).value());
    }

    /**
     * 互动计数列都要能建出来（默认 0、非空），
     * 否则收藏数/点赞数会在老数据上读出 null。
     */
    @Test
    void engagementCountersHaveNonNullZeroDefaults() throws Exception {
        for (String name : new String[]{"viewCount", "likeCount", "collectCount"}) {
            var column = Article.class.getDeclaredField(name).getAnnotation(AutoColumn.class);
            assertTrue(column.notNull(), name);
            assertEquals("0", column.defaultValue(), name);
        }
    }

    @Test
    void profileUniquenessDoesNotBreakNullableProfileClearing() throws Exception {
        var userId = UserInfo.class.getDeclaredField("userId");
        assertTrue(userId.getAnnotation(AutoColumn.class).notNull());
        assertEquals(IndexTypeEnum.UNIQUE, userId.getAnnotation(Index.class).type());
        for (String name : new String[]{"date", "sex", "phone", "location", "introduce", "socialMedia"}) {
            assertFalse(UserInfo.class.getDeclaredField(name).getAnnotation(AutoColumn.class).notNull());
        }
    }

    @Test
    void likeLookupIsNotUniqueBecauseUnlikeKeepsHistory() {
        for (TableIndex index : Likes.class.getAnnotationsByType(TableIndex.class)) {
            assertNotEquals(IndexTypeEnum.UNIQUE, index.type());
        }
    }
}
