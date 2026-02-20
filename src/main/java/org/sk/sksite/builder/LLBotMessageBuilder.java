package org.sk.sksite.builder;

import java.util.List;

public class LLBotMessageBuilder {
    public long group_id;
    List<messages> messages;
    public static class messages{
        public String type;
        public Object data;
    }
    public static class forward{
        public long uin;
        public String name;
        public List<messages> content;

    }
}
