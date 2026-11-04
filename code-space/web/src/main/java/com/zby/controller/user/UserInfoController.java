package com.zby.controller.user;

import com.zby.common.utils.ResultUtil;
import com.zby.service.UserInfoService;
import com.zby.vo.UserInfoVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/userInfo")
@Tag(name = "用户详情管理")
public class UserInfoController {
    @Autowired
    private UserInfoService userInfoService;


    //    查询用户详情
//    插入用户详情
    @Operation(summary = "修改用户详情")
    @RequestMapping(value = "/updateUserInfo", method = {RequestMethod.POST, RequestMethod.PUT})
    public ResultUtil<UserInfoVo> updateUserInfo(@RequestBody UserInfoVo userInfo) {
        userInfoService.updateUserInfo(userInfo);
        return ResultUtil.success(userInfoService.selectUserInfo());
    }

    //    获取用户详情
    @Operation(summary = "获取用户详情")
    @GetMapping(value = "/selectUserInfo")
    public ResultUtil<UserInfoVo> selectUserInfo() {
        UserInfoVo userInfo = userInfoService.selectUserInfo();
        return ResultUtil.success(userInfo);
    }

    @Operation(summary = "清空个人资料")
    @DeleteMapping(value = "/deleteUserInfo")
    public ResultUtil<Void> deleteUserInfo() {
        userInfoService.clearUserInfo();
        return ResultUtil.success();
    }


}
