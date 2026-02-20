package org.sk.sksite.bean;

public  class Message {
    public Message(String type, Object data) {
        this.type = type;
        this.data = data;
    }

    /**
     * type : text
     * data : {"text":"HelloKitty"}
     */

    public String type;
    public Object data;
    public static class Reply{
        public Reply(long message_id) {
            this.message_id = message_id;
        }

        public long message_id;
    }
    public static class Text {
        /**
         * text : HelloKitty
         */
        public Text(String text) {
            this.text = text;
        }

        public String text;

    }
    public static class Image {
        /**
         * text : HelloKitty
         */
        public Image(String file) {
            this.file = file;
        }

        public String file;

    }
}
