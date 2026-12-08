package teamproject.collab;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class BoardDAO {

    public static final String[] COLORS = {"노랑", "분홍", "하늘", "연두"};

    public static class Post {
        private final int postId;
        private final int userId;
        private final String writerName;
        private final String content;
        private final String color;
        private final int likes;
        private final Timestamp createdAt;

        public Post(int postId, int userId, String writerName, String content,
                    String color, int likes, Timestamp createdAt) {
            this.postId = postId;
            this.userId = userId;
            this.writerName = writerName;
            this.content = content;
            this.color = color;
            this.likes = likes;
            this.createdAt = createdAt;
        }

        public int getPostId() { return postId; }
        public int getUserId() { return userId; }
        public String getWriterName() { return writerName; }
        public String getContent() { return content; }
        public String getColor() { return color; }
        public int getLikes() { return likes; }
        public Timestamp getCreatedAt() { return createdAt; }
    }

    public static List<Post> loadPosts(Connection conn, int teamId) throws SQLException {

        String sql = "SELECT p.post_id, p.user_id, u.name, p.content, p.color, p.likes, p.created_at"
                + " FROM board_posts p"
                + " JOIN users u ON p.user_id = u.user_id"
                + " WHERE p.team_id = ?"
                + " ORDER BY p.post_id DESC";

        List<Post> posts = new ArrayList<>();

        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, teamId);

            rs = pstmt.executeQuery();
            while (rs.next()) {
                posts.add(new Post(
                        rs.getInt("post_id"),
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getString("content"),
                        rs.getString("color"),
                        rs.getInt("likes"),
                        rs.getTimestamp("created_at")));
            }
        } finally {
            if (rs != null) {
                rs.close();
            }
            if (pstmt != null) {
                pstmt.close();
            }
        }
        return posts;
    }

    public static void insertPost(Connection conn, int teamId, int userId,
                                  String content, String color) throws SQLException {

        String sql = "INSERT INTO board_posts (team_id, user_id, content, color) VALUES (?, ?, ?, ?)";

        PreparedStatement pstmt = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, teamId);
            pstmt.setInt(2, userId);
            pstmt.setString(3, content);
            pstmt.setString(4, color);
            pstmt.executeUpdate();
        } finally {
            if (pstmt != null) {
                pstmt.close();
            }
        }
    }

    public static void likePost(Connection conn, int postId) throws SQLException {

        String sql = "UPDATE board_posts SET likes = likes + 1 WHERE post_id = ?";

        PreparedStatement pstmt = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, postId);
            pstmt.executeUpdate();
        } finally {
            if (pstmt != null) {
                pstmt.close();
            }
        }
    }

    public static boolean deletePost(Connection conn, int postId, int userId) throws SQLException {

        String sql = "DELETE FROM board_posts WHERE post_id = ? AND user_id = ?";

        PreparedStatement pstmt = null;
        try {
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, postId);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        } finally {
            if (pstmt != null) {
                pstmt.close();
            }
        }
    }
}
