package org.sk.sksite.bean;

import java.util.List;

public class LLBotMessageBean {

    /**
     * self_id : 1775923395
     * user_id : 1990614908
     * time : 1771132605
     * message_id : -163953657
     * message_seq : 12930
     * message_type : group
     * sender : {"user_id":1990614908,"nickname":"Igallta forever！","card":"","role":"owner","title":""}
     * raw_message : [CQ:image,file=8B809B3B77BDF3D23A0EEF681C4ADA75.jpg,subType=0,url=https://multimedia.nt.qq.com.cn/download?appid=1407&amp;fileid=EhSYMr4PAWpLI-gD8QLc4MjoORbKWxjNtAcg_woouNr0jd_akgMyBHByb2RQgL2jAVoQCoG0MsX7_fL3uurr4NE2n3oCR0OCAQJneg&amp;spec=0&amp;rkey=CAISMG0kpMYpEXcK-l2mZQuLdudGGoSaTjHc8fFYoCtE_T8DNCk4RY_CuBlZ1HU_CLxUTA,file_size=121421]
     * font : 14
     * sub_type : normal
     * message : [{"type":"image","data":{"file":"8B809B3B77BDF3D23A0EEF681C4ADA75.jpg","subType":0,"url":"https://multimedia.nt.qq.com.cn/download?appid=1407&fileid=EhSYMr4PAWpLI-gD8QLc4MjoORbKWxjNtAcg_woouNr0jd_akgMyBHByb2RQgL2jAVoQCoG0MsX7_fL3uurr4NE2n3oCR0OCAQJneg&spec=0&rkey=CAISMG0kpMYpEXcK-l2mZQuLdudGGoSaTjHc8fFYoCtE_T8DNCk4RY_CuBlZ1HU_CLxUTA","file_size":"121421"}}]
     * message_format : array
     * post_type : message
     * raw_pb :
     * group_id : 1009623489
     * group_name : csmc大军
     */

    public long self_id;
    public long user_id;
    public long time;
    public long message_id;
    public long message_seq;
    public String message_type;
    public String request_type;
    public Sender sender;
    public String raw_message;
    public int font;
    public String sub_type;
    public String message_format;
    public String post_type;
    public String raw_pb;
    public long group_id;
    public String group_name;
    public List<Message> message;

    public static class Sender {
        /**
         * user_id : 1990614908
         * nickname : Igallta forever！
         * card :
         * role : owner
         * title :
         */

        public long user_id;
        public String nickname;
        public String card;
        public String role;
        public String title;
    }

    public static class Message {
        /**
         * type : image
         * data : {"file":"8B809B3B77BDF3D23A0EEF681C4ADA75.jpg","subType":0,"url":"https://multimedia.nt.qq.com.cn/download?appid=1407&fileid=EhSYMr4PAWpLI-gD8QLc4MjoORbKWxjNtAcg_woouNr0jd_akgMyBHByb2RQgL2jAVoQCoG0MsX7_fL3uurr4NE2n3oCR0OCAQJneg&spec=0&rkey=CAISMG0kpMYpEXcK-l2mZQuLdudGGoSaTjHc8fFYoCtE_T8DNCk4RY_CuBlZ1HU_CLxUTA","file_size":"121421"}
         */

        public String type;//消息类型 image,reply,text,forward
        public Data data;

        public static class Data {
            /**
             * file : 8B809B3B77BDF3D23A0EEF681C4ADA75.jpg
             * subType : 0
             * url : https://multimedia.nt.qq.com.cn/download?appid=1407&fileid=EhSYMr4PAWpLI-gD8QLc4MjoORbKWxjNtAcg_woouNr0jd_akgMyBHByb2RQgL2jAVoQCoG0MsX7_fL3uurr4NE2n3oCR0OCAQJneg&spec=0&rkey=CAISMG0kpMYpEXcK-l2mZQuLdudGGoSaTjHc8fFYoCtE_T8DNCk4RY_CuBlZ1HU_CLxUTA
             * file_size : 121421
             */
            public long id;
            public String text;
            public String file;
            public Integer subType;
            public String url;
            public String file_size;
        }
    }
}
