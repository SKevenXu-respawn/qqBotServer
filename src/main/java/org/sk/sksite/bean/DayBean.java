package org.sk.sksite.bean;

public class DayBean {

    /**
     * code : 200
     * success : true
     * data : {"url":"https://cdn.lewz.cn/my/moyu_20260217.jpg","cached":false,"filename":"moyu_20260217.jpg","filesize":"2344965 bytes","timestamp":"2026-02-17 00:00:18"}
     * date : 2026-02-17
     * cached_time : 2026-02-17 00:00:18
     */

    public int code;
    public boolean success;
    public Data data;
    public String date;
    public String cached_time;

    public static class Data {
        /**
         * url : https://cdn.lewz.cn/my/moyu_20260217.jpg
         * cached : false
         * filename : moyu_20260217.jpg
         * filesize : 2344965 bytes
         * timestamp : 2026-02-17 00:00:18
         */

        public String url;
        public boolean cached;
        public String filename;
        public String filesize;
        public String timestamp;
    }
}
