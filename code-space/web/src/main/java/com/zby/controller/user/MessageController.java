package com.zby.controller.user;

import com.zby.common.utils.ResultUtil;
import com.zby.model.pojo.BlogUserDetails;
import com.zby.model.pojo.Message;
import com.zby.service.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 站内消息全部按登录身份取人，接口不接收 userId 参数：
 * 否则任何人都能靠改参数读走、删掉别人的消息。
 *
 * @author wuyanzhu
 */
@RestController
@RequestMapping("/message")
@Tag(name = "站内消息")
public class MessageController {
    /** 单次最多拉取条数，与 Service 侧上限一致 */
    private static final int MAX_LIMIT = 200;

    @Autowired
    private MessageService messageService;

    /** 系统通知入参：receiverId 为空表示群发全站 */
    public record SystemMessageRequest(Integer receiverId, String title, String content) {
    }

    @Operation(summary = "我的消息列表")
    @GetMapping("/list")
    public ResultUtil<List<Message>> list(@RequestParam(value = "onlyUnread", defaultValue = "false") boolean onlyUnread,
                                          @RequestParam(value = "limit", defaultValue = "50") int limit,
                                          Authentication authentication) {
        return messageService.getMyMessages(currentUserId(authentication), onlyUnread,
                Math.min(Math.max(limit, 1), MAX_LIMIT));
    }

    @Operation(summary = "未读消息数")
    @GetMapping("/unreadCount")
    public ResultUtil<Integer> unreadCount(Authentication authentication) {
        return messageService.getUnreadCount(currentUserId(authentication));
    }

    @Operation(summary = "标记已读/未读")
    @PutMapping("/read/{id}")
    public ResultUtil<Integer> markRead(@PathVariable("id") Integer id,
                                        @RequestParam(value = "read", defaultValue = "true") boolean read,
                                        Authentication authentication) {
        return ResultUtil.success(messageService.markRead(currentUserId(authentication), id, read));
    }

    @Operation(summary = "全部标记已读")
    @PutMapping("/readAll")
    public ResultUtil<Integer> markAllRead(Authentication authentication) {
        return ResultUtil.success(messageService.markAllRead(currentUserId(authentication)));
    }

    @Operation(summary = "删除一条消息")
    @DeleteMapping("/{id}")
    public ResultUtil<Integer> delete(@PathVariable("id") Integer id, Authentication authentication) {
        return ResultUtil.success(messageService.deleteMessage(currentUserId(authentication), id));
    }

    @Operation(summary = "清空我的消息")
    @DeleteMapping
    public ResultUtil<Integer> clearAll(Authentication authentication) {
        return ResultUtil.success(messageService.clearMessages(currentUserId(authentication)));
    }

    @Operation(summary = "发送系统通知（管理员）")
    @PostMapping("/system")
    @PreAuthorize("hasRole('ADMIN')")
    public ResultUtil<Integer> sendSystem(@RequestBody SystemMessageRequest request, Authentication authentication) {
        return ResultUtil.success(
                messageService.sendSystemMessage(request.receiverId(), request.title(), request.content()));
    }

    private Integer currentUserId(Authentication authentication) {
        return ((BlogUserDetails) authentication.getPrincipal()).getUserId();
    }
}
