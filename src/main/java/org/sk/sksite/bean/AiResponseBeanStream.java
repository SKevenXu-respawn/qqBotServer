package org.sk.sksite.bean;

import java.util.List;

public class AiResponseBeanStream {

    /**
     * choices : [{"finish_reason":null,"logprobs":null,"delta":{"content":"哈"},"index":0}]
     * object : chat.completion.chunk
     * usage : null
     * created : 1771044072
     * system_fingerprint : null
     * model : qwen-plus-character
     * id : chatcmpl-3e3ea722-72b3-9f24-b1d8-68ce557c5f26
     */

    public String object;
    public Object usage;
    public int created;
    public Object system_fingerprint;
    public String model;
    public String id;
    public List<Choices> choices;

    public static class Choices {
        /**
         * finish_reason : null
         * logprobs : null
         * delta : {"content":"哈"}
         * index : 0
         */

        public Object finish_reason;
        public Object logprobs;
        public Delta delta;
        public int index;

        public static class Delta {
            /**
             * content : 哈
             */

            public String content;
        }
    }
}
