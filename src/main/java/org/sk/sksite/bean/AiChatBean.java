package org.sk.sksite.bean;

import java.util.List;

public class AiChatBean {
    String model;
    boolean stream;
    List<messages> messages;
    extra_body extra_body;
    boolean enable_thinking;

    public AiChatBean(String model, boolean stream, List<AiChatBean.messages> messages,boolean think,boolean enable_thinking) {
        this.model = model;
        this.stream = stream;
        this.messages = messages;
        // ✅ 初始化 extra_body 及其嵌套对象
        this.extra_body = new extra_body();
        this.extra_body.chat_template_kwargs = new chat_template_kwargs();
        this.extra_body.chat_template_kwargs.enable_thinking = think;
        this.enable_thinking=enable_thinking;
    }
//    public AiChatBean(String model, boolean stream,int n,List<AiChatBean.messages> messages) {
//        this.model = model;
//        this.stream = stream;
//        this.n=n;
//        this.messages = messages;
//
//    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public boolean isStream() {
        return stream;
    }

    public void setStream(boolean stream) {
        this.stream = stream;
    }

    public List<AiChatBean.messages> getMessages() {
        return messages;
    }

    public void setMessages(List<AiChatBean.messages> messages) {
        this.messages = messages;
    }
    public static class extra_body{
        public chat_template_kwargs chat_template_kwargs;
    }
    public static class chat_template_kwargs{
        public boolean enable_thinking;
    }
    public static class messages {
        String role;
        String content;

        public messages(String role, String content) {
            this.role = role;
            this.content = content;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }
}
