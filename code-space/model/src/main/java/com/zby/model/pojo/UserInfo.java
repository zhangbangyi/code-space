package com.zby.model.pojo;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.*;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_info")
@AutoTable(value = "user_info", comment = "用户详情")
@Schema(description = "用户详情")
public class UserInfo extends BasePojo {
    @Schema(description = "用户ID")
    @Index(name = "uk_user_info_user", type = IndexTypeEnum.UNIQUE)
    @AutoColumn(notNull = true, comment = "用户ID，每个用户一条详情")
    private Integer userId;

    @Schema(description = "出生时间")
    @AutoColumn(type = MysqlTypeConstant.DATETIME, comment = "出生时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime date;

    @Schema(description = "性别")
    @AutoColumn(type = MysqlTypeConstant.TINYINT, comment = "性别，允许未填写")
    private Integer sex;

    @Schema(description = "所在地")
    @AutoColumn(length = 255, comment = "所在地")
    private String location;

    @Schema(description = "个人介绍")
    @AutoColumn(length = 1000, comment = "个人介绍")
    private String introduce;

    @Schema(description = "手机号")
    @AutoColumn(length = 32, comment = "手机号")
    private String phone;

    @Schema(description = "社交媒体")
    @AutoColumn(length = 1024, comment = "社交媒体链接")
    private String socialMedia;

    @Schema(description = "作品数")
    @AutoColumn(defaultValue = "0", notNull = true, comment = "作品数")
    private Integer articleCount;

    @Schema(description = "粉丝数")
    @AutoColumn(defaultValue = "0", notNull = true, comment = "粉丝数")
    private Integer fansCount;
}
