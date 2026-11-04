/*
 Navicat Premium Data Transfer

 Source Server         : ZbyMysql
 Source Server Type    : MySQL
 Source Server Version : 80039
 Source Host           : localhost:3306
 Source Schema         : blog_db

 Target Server Type    : MySQL
 Target Server Version : 80039
 File Encoding         : 65001

 Date: 02/04/2025 16:38:36
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for article
-- ----------------------------
DROP TABLE IF EXISTS `article`;
CREATE TABLE `article`  (
  `id` int(0) UNSIGNED NOT NULL AUTO_INCREMENT,
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '标题',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '文章内容',
  `summary` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '摘要',
  `cover_image` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '封面图片',
  `user_id` int(0) UNSIGNED NOT NULL COMMENT '用户id',
  `category_id` int(0) UNSIGNED NOT NULL COMMENT '分类id',
  `status` int(0) NOT NULL COMMENT '状态: 0草稿,1发布,2删除',
  `view_count` int(0) UNSIGNED NOT NULL DEFAULT 0,
  `created_at` datetime(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0),
  `updated_at` datetime(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) ON UPDATE CURRENT_TIMESTAMP(0),
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `author_id`(`user_id`) USING BTREE,
  INDEX `category_id`(`category_id`) USING BTREE,
  INDEX `idx_status_deleted`(`status`, `is_deleted`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 9 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of article
-- ----------------------------
INSERT INTO `article` VALUES (5, 'mybatis的动态sql问题', '动态 SQL 是 MyBatis 的强大特性之一。如果你使用过 JDBC 或其它类似的框架，你应该能理解根据不同条件拼接 SQL 语句有多痛苦，例如拼接时要确保不能忘记添加必要的空格，还要注意去掉列表最后一个列名的逗号。利用动态 SQL，可以彻底摆脱这种痛苦。使用动态 SQL 并非一件易事，但借助可用于任何 SQL 映射语句中的强大的动态 SQL 语言，MyBatis 显著地提升了这一特性的易用性。如果你之前用过 JSTL 或任何基于类 XML 语言的文本处理器，你对动态 SQL 元素可能会感觉似曾相识。在 MyBatis 之前的版本中，需要花时间了解大量的元素。借助功能强大的基于 OGNL 的表达式，MyBatis 3 替换了之前的大部分元素，大大精简了元素种类，现在要学习的元素种类比原来的一半还要少。', 'mybatis的问题', NULL, 6, 2, 1, 0, '2025-03-24 21:46:42', '2025-03-27 17:40:36', 0);
INSERT INTO `article` VALUES (6, '测试', '动态 SQL 是 MyBatis 的强大特性之一。如果你使用过 JDBC 或其它类似的框架，你应该能理解根据不同条件拼接 SQL 语句有多痛苦，例如拼接时要确保不能忘记添加必要的空格，还要注意去掉列表最后一个列名的逗号。利用动态 SQL，可以彻底摆脱这种痛苦。使用动态 SQL 并非一件易事，但借助可用于任何 SQL 映射语句中的强大的动态 SQL 语言，MyBatis 显著地提升了这一特性的易用性。如果你之前用过 JSTL 或任何基于类 XML 语言的文本处理器，你对动态 SQL 元素可能会感觉似曾相识。在 MyBatis 之前的版本中，需要花时间了解大量的元素。借助功能强大的基于 OGNL 的表达式，MyBatis 3 替换了之前的大部分元素，大大精简了元素种类，现在要学习的元素种类比原来的一半还要少。', NULL, NULL, 6, 1, 2, 0, '2025-03-26 17:36:43', '2025-03-26 17:36:43', 0);
INSERT INTO `article` VALUES (7, '测试', '动态 SQL 是 MyBatis 的强大特性之一。如果你使用过 JDBC 或其它类似的框架，你应该能理解根据不同条件拼接 SQL 语句有多痛苦，例如拼接时要确保不能忘记添加必要的空格，还要注意去掉列表最后一个列名的逗号。利用动态 SQL，可以彻底摆脱这种痛苦。使用动态 SQL 并非一件易事，但借助可用于任何 SQL 映射语句中的强大的动态 SQL 语言，MyBatis 显著地提升了这一特性的易用性。如果你之前用过 JSTL 或任何基于类 XML 语言的文本处理器，你对动态 SQL 元素可能会感觉似曾相识。在 MyBatis 之前的版本中，需要花时间了解大量的元素。借助功能强大的基于 OGNL 的表达式，MyBatis 3 替换了之前的大部分元素，大大精简了元素种类，现在要学习的元素种类比原来的一半还要少。', NULL, NULL, 6, 1, 2, 0, '2025-03-26 17:40:14', '2025-03-26 17:40:14', 0);
INSERT INTO `article` VALUES (8, '我在测试文章发布功能', '<h1 class=\"ql-align-center\"><span style=\"background-color: rgb(255, 255, 255); color: rgb(126, 136, 139);\">语法高亮(syntax)</span></h1><p class=\"ql-align-center\"><br></p><p><br></p><ol><li data-list=\"bullet\" class=\"ql-indent-1\"><span class=\"ql-ui\" contenteditable=\"false\"></span><a href=\"https://www.kancloud.cn/liuwave/quill/1409382#Example_13\" rel=\"noopener noreferrer\" target=\"_blank\" style=\"color: rgb(65, 131, 196); background-color: transparent;\">Example</a></li></ol><p><span style=\"background-color: rgb(255, 255, 255); color: rgb(82, 82, 82);\">语法模块通过自动检测和应用语法高亮来增强代码块的格式。优秀库</span><a href=\"https://highlightjs.org/\" rel=\"noopener noreferrer\" target=\"_blank\" style=\"background-color: transparent; color: rgb(65, 131, 196);\">highlight.js</a><span style=\"background-color: rgb(255, 255, 255); color: rgb(82, 82, 82);\">被用作依赖库来解析和标记代码块。</span></p><p><span style=\"background-color: rgb(255, 255, 255); color: rgb(82, 82, 82);\">一般的，你可能需要</span><a href=\"https://highlightjs.readthedocs.io/en/latest/api.html#configure-options\" rel=\"noopener noreferrer\" target=\"_blank\" style=\"background-color: transparent; color: rgb(65, 131, 196);\">configure</a><span style=\"background-color: rgb(255, 255, 255); color: rgb(82, 82, 82);\"> highlight.js。但，在Quill中预计要求设置</span><code style=\"background-color: rgb(247, 247, 247); color: rgb(82, 82, 82);\">useBR</code><span style=\"background-color: rgb(255, 255, 255); color: rgb(82, 82, 82);\">选项为</span><code style=\"background-color: rgb(247, 247, 247); color: rgb(82, 82, 82);\">false</code><span style=\"background-color: rgb(255, 255, 255); color: rgb(82, 82, 82);\">。</span></p><h2><span style=\"background-color: rgb(255, 255, 255); color: rgb(82, 82, 82);\">Example</span></h2><div class=\"ql-code-block-container\" spellcheck=\"false\"><div class=\"ql-code-block\" data-language=\"plain\">解释</div><div class=\"ql-code-block\" data-language=\"plain\"><br></div><div class=\"ql-code-block\" data-language=\"plain\">&lt;!-- Include your favorite highlight.js stylesheet --&gt;</div><div class=\"ql-code-block\" data-language=\"plain\">&lt;link href=\"highlight.js/monokai-sublime.min.css\" rel=\"stylesheet\"&gt;</div><div class=\"ql-code-block\" data-language=\"plain\"><br></div><div class=\"ql-code-block\" data-language=\"plain\">&lt;!-- Include the highlight.js library --&gt;</div><div class=\"ql-code-block\" data-language=\"plain\">&lt;script href=\"highlight.js\"&gt;&lt;/script&gt;</div><div class=\"ql-code-block\" data-language=\"plain\"><br></div><div class=\"ql-code-block\" data-language=\"plain\">&lt;script&gt;</div><div class=\"ql-code-block\" data-language=\"plain\">hljs.configure({   // optionally configure hljs</div><div class=\"ql-code-block\" data-language=\"plain\">  languages: [\'javascript\', \'ruby\', \'python\']</div><div class=\"ql-code-block\" data-language=\"plain\">});</div><div class=\"ql-code-block\" data-language=\"plain\"><br></div><div class=\"ql-code-block\" data-language=\"plain\">var quill = new Quill(\'#editor\', {</div><div class=\"ql-code-block\" data-language=\"plain\">  modules: {</div><div class=\"ql-code-block\" data-language=\"plain\">    syntax: true,              // Include syntax module</div><div class=\"ql-code-block\" data-language=\"plain\">    toolbar: [[\'code-block\']]  // Include button in toolbar</div><div class=\"ql-code-block\" data-language=\"plain\">  },</div><div class=\"ql-code-block\" data-language=\"plain\">  theme: \'snow\'</div><div class=\"ql-code-block\" data-language=\"plain\">});</div><div class=\"ql-code-block\" data-language=\"plain\">&lt;/script&gt;</div></div><p><br></p>', '测试发布功能成功', NULL, 6, 3, 1, 0, '2025-03-31 20:29:27', '2025-03-31 20:29:27', 0);

-- ----------------------------
-- Table structure for article_tags
-- ----------------------------
DROP TABLE IF EXISTS `article_tags`;
CREATE TABLE `article_tags`  (
  `id` int(0) NOT NULL AUTO_INCREMENT,
  `article_id` int(0) NULL DEFAULT NULL COMMENT '关联文章ID',
  `tag_id` int(0) NULL DEFAULT NULL COMMENT '关联标签ID\r\n',
  `created_at` timestamp(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) COMMENT '创建时间',
  `updated_at` timestamp(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) ON UPDATE CURRENT_TIMESTAMP(0) COMMENT '更新时间',
  `is_deleted` int(0) NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of article_tags
-- ----------------------------

-- ----------------------------
-- Table structure for category
-- ----------------------------
DROP TABLE IF EXISTS `category`;
CREATE TABLE `category`  (
  `id` int(0) UNSIGNED NOT NULL AUTO_INCREMENT,
  `name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `created_at` datetime(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0),
  `updated_at` datetime(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) ON UPDATE CURRENT_TIMESTAMP(0),
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `name`(`name`) USING BTREE,
  INDEX `idx_name_deleted`(`name`, `is_deleted`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of category
-- ----------------------------
INSERT INTO `category` VALUES (1, 'Java', 'java', '2025-03-24 16:14:14', '2025-03-24 16:14:14', 0);
INSERT INTO `category` VALUES (2, 'Python', 'python', '2025-03-24 16:26:13', '2025-03-24 16:27:55', 0);
INSERT INTO `category` VALUES (3, '前端', '前端', '2025-03-24 16:26:54', '2025-03-24 16:27:59', 0);
INSERT INTO `category` VALUES (4, '默认版块', '默认', '2025-03-24 16:27:51', '2025-03-24 16:28:02', 0);

-- ----------------------------
-- Table structure for comment
-- ----------------------------
DROP TABLE IF EXISTS `comment`;
CREATE TABLE `comment`  (
  `id` int(0) UNSIGNED NOT NULL AUTO_INCREMENT,
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `article_id` int(0) UNSIGNED NOT NULL,
  `user_id` int(0) UNSIGNED NULL DEFAULT NULL,
  `parent_id` int(0) UNSIGNED NULL DEFAULT NULL,
  `created_at` datetime(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0),
  `updated_at` datetime(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) ON UPDATE CURRENT_TIMESTAMP(0),
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `user_id`(`user_id`) USING BTREE,
  INDEX `parent_id`(`parent_id`) USING BTREE,
  INDEX `idx_article_deleted`(`article_id`, `is_deleted`) USING BTREE,
  CONSTRAINT `comment_ibfk_1` FOREIGN KEY (`article_id`) REFERENCES `article` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `comment_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT,
  CONSTRAINT `comment_ibfk_3` FOREIGN KEY (`parent_id`) REFERENCES `comment` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of comment
-- ----------------------------

-- ----------------------------
-- Table structure for content_blocks
-- ----------------------------
DROP TABLE IF EXISTS `content_blocks`;
CREATE TABLE `content_blocks`  (
  `id` int(0) NOT NULL AUTO_INCREMENT,
  `article_id` int(0) NULL DEFAULT NULL COMMENT '关联文章ID',
  `block_type` int(0) NULL DEFAULT NULL COMMENT '内容类型',
  `order` int(0) NULL DEFAULT NULL COMMENT '排序序号（用于重组内容）',
  `depth` int(0) NULL DEFAULT NULL COMMENT '内容层级',
  `raw_content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '原始内容（Markdown 格式）',
  `rendered_content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '渲染后的内容（HTML 格式，用于前端直接展示）\r\n',
  `created_at` timestamp(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) COMMENT '创建时间',
  `updated_at` timestamp(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) ON UPDATE CURRENT_TIMESTAMP(0) COMMENT '更新时间',
  `is_deleted` int(0) NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of content_blocks
-- ----------------------------

-- ----------------------------
-- Table structure for tags
-- ----------------------------
DROP TABLE IF EXISTS `tags`;
CREATE TABLE `tags`  (
  `id` int(0) NOT NULL AUTO_INCREMENT COMMENT '标签ID',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '标签名称',
  `created_at` timestamp(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) COMMENT '创建时间',
  `updated_at` timestamp(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) ON UPDATE CURRENT_TIMESTAMP(0) COMMENT '更新时间',
  `is_deleted` int(0) NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of tags
-- ----------------------------

-- ----------------------------
-- Table structure for toc
-- ----------------------------
DROP TABLE IF EXISTS `toc`;
CREATE TABLE `toc`  (
  `id` int(0) NOT NULL AUTO_INCREMENT,
  `article_id` int(0) NULL DEFAULT NULL COMMENT '关联文章ID',
  `content_block_id` int(0) NULL DEFAULT NULL COMMENT '关联内容块ID',
  `parent_id` int(0) NULL DEFAULT NULL COMMENT '父级目录项ID（支持多级）',
  `depth` tinyint(0) NULL DEFAULT NULL COMMENT '目录层级（如1=h2, 2=h3）',
  `order` int(0) NULL DEFAULT NULL COMMENT '排序序号',
  `is_deleted` int(0) NULL DEFAULT NULL,
  `created_at` timestamp(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) COMMENT '创建时间',
  `updated_at` timestamp(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) ON UPDATE CURRENT_TIMESTAMP(0) COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of toc
-- ----------------------------

-- ----------------------------
-- Table structure for user
-- ----------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user`  (
  `id` int(0) UNSIGNED NOT NULL AUTO_INCREMENT,
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户名',
  `password` varchar(60) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '密码',
  `authorname` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '作者名',
  `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '头像',
  `role` tinyint(0) NOT NULL COMMENT '0是用户1是管理员',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮箱',
  `created_at` datetime(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) COMMENT '创建时间',
  `updated_at` datetime(0) NOT NULL DEFAULT CURRENT_TIMESTAMP(0) ON UPDATE CURRENT_TIMESTAMP(0) COMMENT '修改时间',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT '0-未删除 1-已删除',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `username`(`username`) USING BTREE,
  INDEX `idx_is_deleted`(`is_deleted`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of user
-- ----------------------------
INSERT INTO `user` VALUES (1, '测试', '$2a$10$IuHK0FiGeSmgIuLDw3Z.AObTtu45ANo9z6De84Yw7AAjWfNG65KTa', '小张', NULL, 1, 'test@example.com', '2025-03-22 20:53:44', '2025-03-26 18:31:03', 0);
INSERT INTO `user` VALUES (2, 'admin', '$2a$10$3bUczyGVl1tVkMy7m.BJ5O4pn3ebyo3ZQMuG8PTd3w9svfJzTyi66', '小李', NULL, 1, 'test@example.com', '2025-03-23 14:16:22', '2025-03-26 18:31:42', 0);
INSERT INTO `user` VALUES (4, '测试2', '$2a$10$PmLV7uz85K5az4gtkP73rexWzC6Uch7ESgMDIWom9B/uBUMkPAiYu', NULL, NULL, 2, 'test@example.com', '2025-03-23 15:33:15', '2025-03-23 15:33:15', 0);
INSERT INTO `user` VALUES (5, '测试3', '$2a$10$1fULNz1XI9ehANdjnL9qneeFKo9du9mcYlGfItLOwsm4CH9Dq.gc2', NULL, NULL, 0, 'test@example.com', '2025-03-23 16:09:45', '2025-03-23 16:09:45', 0);
INSERT INTO `user` VALUES (6, 'user', '$2a$10$POiN1R8neL328mvCO34MFOFWh9Y30afJC.SSbXnDoFdGZ7WcONW5C', '阿义在测试', NULL, 0, '1503507904@qq.com', '2025-03-23 16:10:40', '2025-03-31 20:10:38', 0);

-- ----------------------------
-- Table structure for user_info
-- ----------------------------
DROP TABLE IF EXISTS `user_info`;
CREATE TABLE `user_info`  (
  `id` int(0) UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` int(0) NULL DEFAULT NULL COMMENT '用户id',
  `introduce` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '介绍',
  `article_count` int(0) NULL DEFAULT NULL COMMENT '作品数',
  `fans_count` int(0) NULL DEFAULT NULL COMMENT '粉丝数',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of user_info
-- ----------------------------

SET FOREIGN_KEY_CHECKS = 1;
