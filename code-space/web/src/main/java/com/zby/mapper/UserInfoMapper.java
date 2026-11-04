package com.zby.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zby.model.pojo.User;
import com.zby.model.pojo.UserInfo;
import com.zby.vo.UserInfoVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author wuyanzhu
 */
@Mapper
public interface UserInfoMapper extends BaseMapper<UserInfo> {

    void insertData(@Param("userId") int userId);

    int insertUserInfo(@Param("userInfo") UserInfo userInfo);

    UserInfo selectByUserId(@Param("userId") Integer userId);


    int updateUserInfo(@Param("userInfo") UserInfo userInfo);

    int clearUserInfo(@Param("userId") Integer userId);

    UserInfoVo selectUserInfo(@Param("userId") int userId);
}
