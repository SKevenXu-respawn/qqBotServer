package org.sk.sksite.sql;

import org.sk.sksite.bean.SqlPrivateMessageBean;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PrivateMessageDAO {

    private static final String TABLE_NAME = "private_context";
    private static final int MAX_MESSAGES = 20; // 每个belong_id保留20条

    /**
     * 插入消息（自动维护每个belong_id最多20条，超限时删除最旧的）
     */
    public boolean insertPrivateMessage(SqlPrivateMessageBean msg) {
        Connection conn = null;
        PreparedStatement insertStmt = null;

        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            // 1. 插入新记录
            String insertSql = "INSERT INTO " + TABLE_NAME + " (user_id, belong_id, text) VALUES (?, ?, ?)";
            insertStmt = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS);
            insertStmt.setLong(1, msg.getUser_id());
            insertStmt.setLong(2, msg.getBelong_id());
            insertStmt.setString(3, msg.getText());

            if (insertStmt.executeUpdate() <= 0) {
                conn.rollback();
                return false;
            }

            // 2. 清理旧消息（利用自增ID有序特性，id小的就是旧的）
            cleanupOldMessages(conn, msg.getBelong_id());

            conn.commit();
            return true;

        } catch (SQLException e) {
            rollbackQuietly(conn);
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(conn, insertStmt, null);
        }
    }

    /**
     * 清理旧消息：只保留最新的20条（id最大的20条）
     */
    private void cleanupOldMessages(Connection conn, long belongId) throws SQLException {
        // 单条SQL原子操作：删除id小于该belong_id第20大id的所有记录
        String deleteSql = "DELETE FROM " + TABLE_NAME + " " +
                "WHERE belong_id = ? " +
                "AND id < (" +
                "    SELECT min_id FROM (" +
                "        SELECT MIN(id) as min_id FROM (" +
                "            SELECT id FROM " + TABLE_NAME + " " +
                "            WHERE belong_id = ? " +
                "            ORDER BY id DESC " +
                "            LIMIT ?" +
                "        ) AS latest" +
                "    ) AS tmp" +
                ")";

        PreparedStatement deleteStmt = null;
        try {
            deleteStmt = conn.prepareStatement(deleteSql);
            deleteStmt.setLong(1, belongId);
            deleteStmt.setLong(2, belongId);
            deleteStmt.setInt(3, MAX_MESSAGES);

            int deleted = deleteStmt.executeUpdate();
            if (deleted > 0) {
                System.out.println("belong_id=" + belongId + " 清理旧消息 " + deleted + " 条");
            }
        } finally {
            if (deleteStmt != null) deleteStmt.close();
        }
    }

    /**
     * 查询消息（按id升序，旧的在前，符合对话顺序）
     */
    public List<SqlPrivateMessageBean> findMessagesByBelong(long belongId) {
        String sql = "SELECT * FROM " + TABLE_NAME + " WHERE belong_id = ? ORDER BY id ASC";
        return executeQuery(sql, belongId);
    }

    /**
     * 查询最新的N条（用于AI上下文）
     */
    public List<SqlPrivateMessageBean> findRecent(long belongId, int limit) {
        // 先按id倒序取最新，再反转让旧的在前
        String sql = "SELECT * FROM " + TABLE_NAME + " WHERE belong_id = ? ORDER BY id DESC LIMIT ?";
        List<SqlPrivateMessageBean> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setLong(1, belongId);
            pstmt.setInt(2, limit);
            rs = pstmt.executeQuery();

            while (rs.next()) {
                list.add(0, mapRow(rs)); // 头部插入实现反转
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(conn, pstmt, rs);
        }
        return list;
    }

    /**
     * 批量插入（同一belong_id的事务优化版）
     */
    public boolean insertBatch(List<SqlPrivateMessageBean> messages) {
        if (messages == null || messages.isEmpty()) return true;

        Connection conn = null;
        PreparedStatement insertStmt = null;

        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            String sql = "INSERT INTO " + TABLE_NAME + " (user_id, belong_id, text) VALUES (?, ?, ?)";
            insertStmt = conn.prepareStatement(sql);

            // 按belong_id分组，最后统一清理
            java.util.Set<Long> belongIds = new java.util.HashSet<>();

            for (SqlPrivateMessageBean msg : messages) {
                insertStmt.setLong(1, msg.getUser_id());
                insertStmt.setLong(2, msg.getBelong_id());
                insertStmt.setString(3, msg.getText());
                insertStmt.addBatch();
                belongIds.add(msg.getBelong_id());
            }

            insertStmt.executeBatch();

            // 批量清理（每个belong_id只清理一次）
            for (Long belongId : belongIds) {
                cleanupOldMessages(conn, belongId);
            }

            conn.commit();
            return true;

        } catch (SQLException e) {
            rollbackQuietly(conn);
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(conn, insertStmt, null);
        }
    }

    // ============ 原有方法保留 ============

    public boolean deleteByBelong(long belongId) {
        String sql = "DELETE FROM " + TABLE_NAME + " WHERE belong_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, belongId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("删除失败", e);
        }
    }

    public int countByBelong(long belongId) {
        String sql = "SELECT COUNT(*) FROM " + TABLE_NAME + " WHERE belong_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setLong(1, belongId);
            ResultSet rs = pstmt.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    // ============ 工具方法 ============

    private List<SqlPrivateMessageBean> executeQuery(String sql, long belongId) {
        List<SqlPrivateMessageBean> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setLong(1, belongId);
            rs = pstmt.executeQuery();

            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(conn, pstmt, rs);
        }
        return list;
    }

    private SqlPrivateMessageBean mapRow(ResultSet rs) throws SQLException {
        SqlPrivateMessageBean msg = new SqlPrivateMessageBean();
        msg.setId(rs.getInt("id"));
        msg.setUser_id(rs.getLong("user_id"));
        msg.setBelong_id(rs.getLong("belong_id"));
        msg.setText(rs.getString("text"));
        return msg;
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try { conn.rollback(); } catch (SQLException ignored) {}
        }
    }
}