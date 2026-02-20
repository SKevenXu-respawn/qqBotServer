package org.sk.sksite.bean;

import java.util.List;

public class DuckPhotoBean {

    /**
     * errCode : 200
     * success : true
     * message : 成功
     * data : [{"pid":115170877,"uid":55999316,"title":"屈してしまった堀北さん","author":"やすのはる","width":1228,"height":868,"ext":"png","aiType":1,"tagsList":[{"tagName":"R-18"},{"tagName":"ようこそ実力至上主義の教室へ","tagEn":"欢迎来到实力至上主义的教室"},{"tagName":"堀北鈴音","tagEn":"Suzune Horikita"},{"tagName":"正常位","tagEn":"正常体位"},{"tagName":"中出し","tagEn":"中出"},{"tagName":"ずらし挿入","tagEn":"扒开内裤插入"},{"tagName":"すじ","tagEn":"骆驼趾"},{"tagName":"ぱんつ","tagEn":"胖次"}],"urlsList":[{"urlSize":"original","url":"https://i.pixiv.re/img-original/img/2024/01/14/21/12/15/115170877_p0.png"},{"urlSize":"original","url":"https://i.pixiv.re/img-original/img/2024/01/14/21/12/15/115170877_p1.png"},{"urlSize":"original","url":"https://i.pixiv.re/img-original/img/2024/01/14/21/12/15/115170877_p2.png"}],"pcreateDate":1705234320000,"puploadDate":1705234320000}]
     */

    public String errCode;
    public boolean success;
    public String message;
    public List<Data> data;

    public static class Data {
        /**
         * pid : 115170877
         * uid : 55999316
         * title : 屈してしまった堀北さん
         * author : やすのはる
         * width : 1228
         * height : 868
         * ext : png
         * aiType : 1
         * tagsList : [{"tagName":"R-18"},{"tagName":"ようこそ実力至上主義の教室へ","tagEn":"欢迎来到实力至上主义的教室"},{"tagName":"堀北鈴音","tagEn":"Suzune Horikita"},{"tagName":"正常位","tagEn":"正常体位"},{"tagName":"中出し","tagEn":"中出"},{"tagName":"ずらし挿入","tagEn":"扒开内裤插入"},{"tagName":"すじ","tagEn":"骆驼趾"},{"tagName":"ぱんつ","tagEn":"胖次"}]
         * urlsList : [{"urlSize":"original","url":"https://i.pixiv.re/img-original/img/2024/01/14/21/12/15/115170877_p0.png"},{"urlSize":"original","url":"https://i.pixiv.re/img-original/img/2024/01/14/21/12/15/115170877_p1.png"},{"urlSize":"original","url":"https://i.pixiv.re/img-original/img/2024/01/14/21/12/15/115170877_p2.png"}]
         * pcreateDate : 1705234320000
         * puploadDate : 1705234320000
         */

        public int pid;
        public int uid;
        public String title;
        public String author;
        public int width;
        public int height;
        public String ext;
        public int aiType;
        public long pcreateDate;
        public long puploadDate;
        public List<TagsList> tagsList;
        public List<UrlsList> urlsList;

        public static class TagsList {
            /**
             * tagName : R-18
             * tagEn : 欢迎来到实力至上主义的教室
             */

            public String tagName;
            public String tagEn;
        }

        public static class UrlsList {
            /**
             * urlSize : original
             * url : https://i.pixiv.re/img-original/img/2024/01/14/21/12/15/115170877_p0.png
             */

            public String urlSize;
            public String url;
        }
    }
}
