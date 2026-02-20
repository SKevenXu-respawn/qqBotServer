package org.sk.sksite.sql;

import org.sk.sksite.bean.SqlGroupMessageBean;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RegisterDAO {
    private static final String TABLE_NAME = "register_forward";
    /**
     * 插入用户数据
     * @param group_id 用户对象
     * @return 是否插入成功
     */
    public boolean insertGroupMessage(long group_id) {
        String sql = "INSERT INTO "+TABLE_NAME+" (group_id) VALUES (?)";
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);

            // 设置参数
            pstmt.setLong(1, group_id);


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
    public List<Long> findAllGroupRegister() {
        String sql = "SELECT * FROM "+TABLE_NAME;
        List<Long> groupList = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            rs = pstmt.executeQuery();

            while (rs.next()) {
                groupList.add(rs.getLong("group_id"));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(conn, pstmt, rs);
        }

        return groupList;
    }

    /**
     * 删除群记录（硬删除）
     */
    public boolean deleteGroupMessage(long groupId) {
        String sql = "DELETE FROM " + TABLE_NAME + " WHERE group_id = ?";

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, groupId);
            int affected = pstmt.executeUpdate();

            System.out.println("删除群 " + groupId + "，影响行数: " + affected);
            return affected > 0;

        } catch (SQLException e) {
            System.err.println("删除失败: " + e.getMessage());
            throw new RuntimeException("删除群记录失败", e);
        }
    }
}
