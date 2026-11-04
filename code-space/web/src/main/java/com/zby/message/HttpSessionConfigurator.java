package com.zby.message;

import jakarta.websocket.HandshakeResponse;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpointConfig;
import org.springframework.web.socket.server.support.HttpSessionHandshakeInterceptor;

import java.net.http.HttpRequest;

// 自定义 Configurator，用于在握手时获取 HTTP Session
public class HttpSessionConfigurator extends ServerEndpointConfig.Configurator {
}