package com.zby.model.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import org.dromara.autotable.annotation.AutoTable;
import org.dromara.autotable.annotation.AutoColumn;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

@Data
@TableName("operation_log")
@AutoTable(value = "operation_log", comment = "操作日志")
@TableIndex(name = "idx_operation_log_business_created", fields = {"businessType", "createdAt"})
@TableIndex(name = "idx_operation_log_operator_created", fields = {"operator", "createdAt"})
public class OperationLog extends BasePojo {
    // 操作人（用户名 or "anonymous"）
    @AutoColumn(length = 50, comment = "操作人")
    private String operator;
    // 操作描述，如 "发布文章"
    @AutoColumn(length = 255, comment = "操作描述")
    private String operation;
    // 业务类型：ARTICLE_CREATE, COMMENT_POST 等
    @AutoColumn(length = 64, comment = "业务类型")
    private String businessType;
    // POST/PUT/DELETE
    @AutoColumn(length = 16, comment = "请求方法")
    private String requestMethod;
    // 请求路径，如 /api/articles
    @AutoColumn(length = 1024, comment = "请求路径")
    private String uri;
    // 用户 IP
    @AutoColumn(length = 45, comment = "用户IP")
    private String ip;
    // 浏览器信息（可选）
    @AutoColumn(length = 1024, comment = "浏览器信息")
    private String userAgent;
    // 请求参数（JSON 格式，脱敏后）
    @AutoColumn(type = MysqlTypeConstant.TEXT, comment = "请求参数")
    private String params;
    // 0=成功, 1=失败
    @AutoColumn(type = MysqlTypeConstant.TINYINT, defaultValue = "0", notNull = true, comment = "操作状态")
    private Integer status = 0;
    // 错误信息（仅失败时）
    @AutoColumn(type = MysqlTypeConstant.TEXT, comment = "错误信息")
    private String errorMsg;
    // 耗时（毫秒）
    @AutoColumn(type = MysqlTypeConstant.BIGINT, defaultValue = "0", notNull = true, comment = "耗时（毫秒）")
    private Long costTime = 0L;
}
