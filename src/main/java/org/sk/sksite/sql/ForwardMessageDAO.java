package org.sk.sksite.sql;

import org.sk.sksite.bean.SqlGroupMessageBean;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class ForwardMessageDAO {
    private static final String TABLE_NAME = "forward_table";
    /**
     * 插入用户数据
     * @param groupMessage 用户对象
     * @return 是否插入成功
     */
    public boolean insertForwardMessage(SqlGroupMessageBean groupMessage) {
        String sql = "INSERT INTO "+TABLE_NAME+" (group_id, user_id, nickname, text,time) VALUES (?, ?, ?, ?,?)";
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);

            // 设置参数
            pstmt.setLong(1, groupMessage.getGroup_id());
            pstmt.setLong(2, groupMessage.getUser_id());
            pstmt.setString(3, groupMessage.getNickname());
            pstmt.setString(4, groupMessage.getText());
            pstmt.setLong(5, groupMessage.getTime());

            // 执行插入
            int result = pstmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(conn, pstmt, null);
        }
    }
}
