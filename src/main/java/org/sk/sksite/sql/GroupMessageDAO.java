package org.sk.sksite.sql;

import org.sk.sksite.bean.SqlGroupMessageBean;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class GroupMessageDAO {
    private static final String TABLE_NAME = "group_context";

    /**
     * 插入用户数据
     * @param groupMessage 用户对象
     * @return 是否插入成功
     */
    public boolean insertGroupMessage(SqlGroupMessageBean groupMessage) {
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

    /**
     * 查询所有用户
     * @return 用户列表
     */
    public List<SqlGroupMessageBean> findAllGroupMessages() {
        String sql = "SELECT * FROM "+TABLE_NAME;
        List<SqlGroupMessageBean> groupMessageList = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            rs = pstmt.executeQuery();

            while (rs.next()) {
                SqlGroupMessageBean user = new SqlGroupMessageBean();
                user.setGroup_id(rs.getLong("group_id"));
                user.setUser_id(rs.getLong("user_id"));
                user.setNickname(rs.getString("nickname"));
                user.setText(rs.getString("text"));
                groupMessageList.add(user);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(conn, pstmt, rs);
        }

        return groupMessageList;
    }

    /**
     * 根据ID查询用户
     * @param id 用户ID
     * @return 用户对象
     */
    public SqlGroupMessageBean findGroupMessageById(int id) {
        String sql = "SELECT * FROM "+TABLE_NAME+" WHERE id = ?";
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        SqlGroupMessageBean groupMessage = null;

        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, id);
            rs = pstmt.executeQuery();

            if (rs.next()) {
                groupMessage = new SqlGroupMessageBean();
                groupMessage.setGroup_id(rs.getLong("group_id"));
                groupMessage.setUser_id(rs.getLong("user_id"));
                groupMessage.setNickname(rs.getString("nickname"));
                groupMessage.setText(rs.getString("text"));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(conn, pstmt, rs);
        }

        return groupMessage;
    }
    /**
     * 根据群组ID和用户ID查询该用户在特定群组中的所有消息
     * @param groupId 群组ID
     * @param userId 用户ID
     * @return 消息列表（按时间升序排列）
     */
    public List<SqlGroupMessageBean> findMessagesByGroupAndUser(long groupId, long userId) {
        String sql = "SELECT * FROM "+TABLE_NAME+" WHERE group_id = ? AND user_id = ? ORDER BY `time` ASC";
        List<SqlGroupMessageBean> messageList = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setLong(1, groupId);
            pstmt.setLong(2, userId);
            rs = pstmt.executeQuery();

            while (rs.next()) {
                SqlGroupMessageBean message = new SqlGroupMessageBean();
                message.setGroup_id(rs.getLong("group_id"));
                message.setUser_id(rs.getLong("user_id"));
                message.setNickname(rs.getString("nickname"));
                message.setText(rs.getString("text"));
                messageList.add(message);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(conn, pstmt, rs);
        }

        return messageList;
    }
    /**
     * 根据群组ID和用户ID查询该用户在特定群组中的所有消息
     * @param groupId 群组ID
     * @return 消息列表（按时间升序排列）
     */
    public List<SqlGroupMessageBean> findMessagesByGroup(long groupId) {
        String sql = "SELECT * FROM "+TABLE_NAME+" WHERE group_id = ?";
        List<SqlGroupMessageBean> messageList = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setLong(1, groupId);
            rs = pstmt.executeQuery();

            while (rs.next()) {
                SqlGroupMessageBean message = new SqlGroupMessageBean();
                message.setGroup_id(rs.getLong("group_id"));
                message.setUser_id(rs.getLong("user_id"));
                message.setNickname(rs.getString("nickname"));
                message.setText(rs.getString("text"));
                messageList.add(message);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(conn, pstmt, rs);
        }

        return messageList;
    }
    /**
     * 根据用户名模糊查询
     * @param keyword 关键字
     * @return 用户列表
     */
    public List<SqlGroupMessageBean> findGroupMessagesByUsername(String keyword) {
        String sql = "SELECT * FROM "+TABLE_NAME+" WHERE nickname LIKE ?";
        List<SqlGroupMessageBean> groupMessageList = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, "%" + keyword + "%");
            rs = pstmt.executeQuery();

            while (rs.next()) {
                SqlGroupMessageBean groupMessage = new SqlGroupMessageBean();
                groupMessage.setGroup_id(rs.getLong("group_id"));
                groupMessage.setUser_id(rs.getLong("user_id"));
                groupMessage.setNickname(rs.getString("nickname"));
                groupMessage.setText(rs.getString("text"));
                groupMessageList.add(groupMessage);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(conn, pstmt, rs);
        }

        return groupMessageList;
    }
}
