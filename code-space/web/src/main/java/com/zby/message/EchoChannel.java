package com.zby.message;

import com.zby.common.exception.BlogException;
import com.zby.common.utils.JwtUtils;
import com.zby.common.utils.ResultEnum;
import io.jsonwebtoken.Claims;
import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * @author wuyanzhu
 */
// 使用 @ServerEndpoint 注解表示此类是一个 WebSocket 端点
// 通过 value 注解，指定 websocket 的路径
@Component
@ServerEndpoint(value = "/channel/echo/{token}")
public class EchoChannel {
    // 日志记录器
    private static final Logger LOGGER = LoggerFactory.getLogger(EchoChannel.class);

    // JWT密钥和过期时间（从配置文件中获取）
    private static String secret = "123456abcdefghijklmnopqrstuvwxyz";
    private static int expireTime = 7;

    //创建安全线程集合
    private static final Set<Map<String, String>> SESSIONST = Collections.synchronizedSet(new HashSet<>());
    /**
     * 会话ID -> 用户ID。
     *
     * 容器每个连接会 new 一个新的 EchoChannel 实例，广播"谁加入/谁离开"时需要在
     * 别的实例里认出这个连接，所以身份要按 sessionId 存成静态表，
     * 而不是所有连接共用一个字面量 key。
     */
    private static final ConcurrentHashMap<String, String> userBySession = new ConcurrentHashMap<>();
    private static final Set<Session> SESSIONS = Collections.synchronizedSet(new HashSet<>());
    // 获取当前会话
    private Session session;

    // 用户ID
    private String userId;

    // 在线人数计数器
    private static final AtomicInteger onlineCount = new AtomicInteger(0);

    // 收消息
    @OnMessage
    public void onMessage(String message) throws IOException {
        LOGGER.info("[websocket] 收到消息：userId={}，id={}，message={}", this.userId, this.session.getId(), message);

        if ("bye".equalsIgnoreCase(message)) {
            // 由服务器主动关闭连接。状态码为 NORMAL_CLOSURE（正常关闭）。
            this.session.close(new CloseReason(CloseReason.CloseCodes.NORMAL_CLOSURE, "Bye"));
            return;
        }

        // 广播消息给所有客户端（包括自己，前端可忽略自己的消息）
        // 署名用鉴权时解析出的 userId；session.getId() 是容器生成的随机串，前端无法对应到人
        String broadcastMsg = "[" + Instant.now().toEpochMilli() + "] " + this.userId + ": " + message;
        broadcast(broadcastMsg);

    }

    // 连接打开
    @OnOpen
    public void onOpen(Session session, @PathParam("token") String token) {
        this.session = session;

        // 鉴权必须在 try 内：parseToken 失败抛的是 BlogException，放在 try 外会让 onOpen
        // 直接异常退出，下面两个 catch 永远进不去，前端只能看到连接莫名断开。
        // 同时只有鉴权通过的会话才登记和计数，否则未登录的连接会收到广播并虚增在线数。
        try {
            JwtUtils jwtUtils = new JwtUtils(secret, expireTime);
            Claims claims = jwtUtils.parseToken(token);
            this.userId = claims.get("id", String.class);

            SESSIONS.add(session);
            userBySession.put(session.getId(), this.userId);

            // 在线人数增加
            int currentOnlineCount = onlineCount.incrementAndGet();

            LOGGER.info("[websocket] 用户 {} 连接打开：id={}", this.userId, session.getId());
            // 广播消息，包含当前在线人数
            broadcast("系统消息：用户 " + this.userId + " 加入了聊天室，当前在线人数：" + currentOnlineCount);
        } catch (BlogException e) {
            // 处理token验证失败的情况
            LOGGER.error("[websocket] token验证失败：{}", e.getMessage());
            closeUnauthenticated(session, CloseReason.CloseCodes.VIOLATED_POLICY,
                    "Token验证失败", "连接验证失败，原因：" + e.getMessage());
        } catch (Exception e) {
            LOGGER.error("[websocket] 连接出现异常", e);
            closeUnauthenticated(session, CloseReason.CloseCodes.UNEXPECTED_CONDITION,
                    "服务器内部错误", "连接出现异常");
        }
    }

    /**
     * 回发失败原因后关闭未通过鉴权的连接。
     *
     * 只发给这个连接本身，不广播：原因里带 JWT 内部错误信息，广播给全房间既是
     * 噪音也是信息泄露，而且任何人用坏 token 反复重连就能刷屏。
     * 用 basic remote 同步发送，避免紧随其后的 close 把消息丢掉。
     */
    private void closeUnauthenticated(Session session, CloseReason.CloseCodes code, String reason, String notice) {
        try {
            session.getBasicRemote().sendText("系统消息：" + notice);
        } catch (Exception e) {
            LOGGER.warn("[websocket] 回发失败原因出错：id={}", session.getId(), e);
        }
        try {
            session.close(new CloseReason(code, reason));
        } catch (IOException ioException) {
            LOGGER.error("[websocket] 关闭连接失败", ioException);
        }
    }

    // 断开连接
    @OnClose
    public void onClose(Session session, CloseReason closeReason) {
        // 取不到身份说明这个连接从未通过鉴权，它既没被计入在线数也没收到广播，不能发"离开"通知
        String leavingUserId = userBySession.remove(session.getId());
        if (leavingUserId == null) {
            LOGGER.info("[websocket] 未鉴权连接关闭：id={}, closeReason={}", session.getId(), closeReason);
            return;
        }

        synchronized (SESSIONS) {
            SESSIONS.remove(session);
        }

        // 在线人数减少
        int currentOnlineCount = onlineCount.decrementAndGet();

        LOGGER.info("[websocket] 用户 {} 断开连接：id={}, closeReason={}", leavingUserId, session.getId(), closeReason);
        // 广播用户离开，包含当前在线人数
        broadcast("系统消息：用户 " + leavingUserId + " 离开了聊天室，当前在线人数：" + currentOnlineCount);
    }

    // 出错
    @OnError
    public void onError(Session session, Throwable throwable) throws IOException {
        LOGGER.error("[websocket] 用户 {} 出错：id={}", this.userId, session.getId(), throwable);
        // 关闭连接。状态码为 UNEXPECTED_CONDITION（意料之外的异常）
        this.session.close(new CloseReason(CloseReason.CloseCodes.UNEXPECTED_CONDITION, throwable.getMessage()));
        broadcast("系统消息：用户 " + this.userId + " 连接异常断开");
    }

    // 广播消息到所有客户端
    private void broadcast(String message) {
        for (Session session : SESSIONS) {
            try {
                if (session.isOpen()) {
                    session.getAsyncRemote().sendText(message);
                }
            } catch (Exception e) {
                LOGGER.error("广播失败", e);
                SESSIONS.remove(session); // 移除异常连接
            }
        }
    }

    // 获取用户ID
    public String getUserId() {
        return userId;
    }

    // 获取当前在线人数
    public static int getOnlineCount() {
        return onlineCount.get();
    }

    // 设置JWT密钥
    @Value("${token.secret:123456abcdefghijklmnopqrstuvwxyz}")
    public void setSecret(String secret) {
        EchoChannel.secret = secret;
    }

    // 设置过期时间
    @Value("${token.expireTime:7}")
    public void setExpireTime(int expireTime) {
        EchoChannel.expireTime = expireTime;
    }
}