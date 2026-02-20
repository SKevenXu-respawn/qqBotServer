package org.sk.sksite.bean;

import com.google.gson.JsonElement;

import java.util.List;

public class LLBotSendBean {
    public static class send_private_message{
        public send_private_message(long user_id, List<Message> message) {
            this.user_id = user_id;
            this.message = message;
        }


        /**
         * group_id : 370450326
         * message : [{"type":"text","data":{"text":"HelloKitty"}}]
         */
        public long user_id;
        public List<Message> message;


    }
    public static class send_group_message{

        public send_group_message(long group_id, List<Message> message) {
            this.group_id = group_id;
            this.message = message;
        }


        /**
         * group_id : 370450326
         * message : [{"type":"text","data":{"text":"HelloKitty"}}]
         */
        public long user_id;
        public long group_id;
        public List<Message> message;

    }


}
