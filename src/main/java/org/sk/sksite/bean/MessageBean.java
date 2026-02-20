package org.sk.sksite.bean;

import org.sk.sksite.builder.MilkyMessageBuilder;

import java.util.List;

public class MessageBean {

    /**
     * time : 1771040389
     * self_id : 1775923395
     * event_type : message_receive
     * data : {"message_scene":"group","peer_id":1009623489,"message_seq":12277,"sender_id":1990614908,"time":1771040385,"segments":[{"type":"text","data":{"text":"4"}}],"group":{"group_id":1009623489,"group_name":"csmc大军","member_count":7,"max_member_count":200},"group_member":{"user_id":1990614908,"nickname":"Igallta forever！","sex":"unknown","group_id":1009623489,"card":"","title":"","level":2,"role":"owner","join_time":1732279900,"last_sent_time":1771040184}}
     */

    public long time;
    public long self_id;
    public String event_type;
    public DataX data;

    public static class DataX {
        /**
         * message_scene : group
         * peer_id : 1009623489
         * message_seq : 12277
         * sender_id : 1990614908
         * time : 1771040385
         * segments : [{"type":"text","data":{"text":"4"}}]
         * group : {"group_id":1009623489,"group_name":"csmc大军","member_count":7,"max_member_count":200}
         * group_member : {"user_id":1990614908,"nickname":"Igallta forever！","sex":"unknown","group_id":1009623489,"card":"","title":"","level":2,"role":"owner","join_time":1732279900,"last_sent_time":1771040184}
         */

        public String message_scene;
        public long peer_id;
        public long message_seq;
        public long sender_id;
        public long time;
        public Group group;
        public GroupMember group_member;
        public List<Segments> segments;

        public static class Group {
            /**
             * group_id : 1009623489
             * group_name : csmc大军
             * member_count : 7
             * max_member_count : 200
             */

            public long group_id;
            public String group_name;
            public int member_count;
            public int max_member_count;
        }

        public static class GroupMember {
            /**
             * user_id : 1990614908
             * nickname : Igallta forever！
             * sex : unknown
             * group_id : 1009623489
             * card :
             * title :
             * level : 2
             * role : owner
             * join_time : 1732279900
             * last_sent_time : 1771040184
             */

            public long user_id;
            public String nickname;
            public String sex;
            public long group_id;
            public String card;
            public String title;
            public int level;
            public String role;
            public int join_time;
            public int last_sent_time;
        }

        public static class Segments {
            /**
             * type : text
             * data : {"text":"4"}
             */

            public String type;
            public Data data;

            public static class Data {
                /**
                 * text : 4
                 */

                public String text;
                public long user_id;
                public String forward_id;
                public String title;
                public String[] preview;
                public String summary;
            }
        }
    }
    public static class OutgoingForwardedMessage{
        public long group_id;
        public List<MilkyMessageBuilder.OutgoingSegment> message;
    }
}
