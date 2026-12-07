package org.t13.app.springwebsockets.controller;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;
import org.springframework.web.util.HtmlUtils;
import org.t13.app.springwebsockets.model.ChatMessage;
import org.t13.app.springwebsockets.model.HelloMessage;

@Controller
public class ChatController {

    @MessageMapping("/chat")
    @SendTo("/topic/messages")
    public ChatMessage sendMessage(HelloMessage message) {
        //String safeContent = HtmlUtils.htmlEscape(message.name());
        return new ChatMessage("Hello" + message.name() + "!");
    }
}
