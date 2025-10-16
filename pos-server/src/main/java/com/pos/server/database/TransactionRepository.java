package com.pos.server.database;

import com.pos.common.model.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Репозиторий для работы с транзакциями в H2 базе данных
 */
public class TransactionRepository {
    private static final Logger logger = LoggerFactory.getLogger(TransactionRepository.class);
    
    private static final String DB_URL = "jdbc:h2:mem:posdb;DB_CLOSE_DELAY=-1";
    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "";
    
    static {
        initializeDatabase();
    }

    /**
     * Инициализация базы данных
     */
    private static void initializeDatabase() {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
            String createTableSQL = "CREATE TABLE IF NOT EXISTS transactions (" +
                "id BIGINT AUTO_INCREMENT PRIMARY KEY," +
                "card_pan VARCHAR(20) NOT NULL," +
                "amount BIGINT NOT NULL," +
                "transaction_id VARCHAR(100) UNIQUE NOT NULL," +
                "merchant_id VARCHAR(50) NOT NULL," +
                "timestamp TIMESTAMP NOT NULL," +
                "status VARCHAR(20) NOT NULL," +
                "auth_code VARCHAR(10)," +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")";
            
            try (Statement stmt = conn.createStatement()) {
                stmt.execute(createTableSQL);
                logger.info("База данных инициализирована");
            }
            
        } catch (SQLException e) {
            logger.error("Ошибка инициализации базы данных", e);
            throw new RuntimeException("Не удалось инициализировать базу данных", e);
        }
    }

    /**
     * Сохраняет транзакцию
     */
    public void save(Transaction transaction) {
        String sql = "INSERT INTO transactions (card_pan, amount, transaction_id, merchant_id, timestamp, status, auth_code) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, transaction.getCardPan());
            stmt.setLong(2, transaction.getAmount());
            stmt.setString(3, transaction.getTransactionId());
            stmt.setString(4, transaction.getMerchantId());
            stmt.setTimestamp(5, Timestamp.valueOf(transaction.getTimestamp()));
            stmt.setString(6, "PROCESSING");
            stmt.setString(7, null);
            
            stmt.executeUpdate();
            logger.debug("Транзакция сохранена: {}", transaction.getTransactionId());
            
        } catch (SQLException e) {
            logger.error("Ошибка сохранения транзакции", e);
            throw new RuntimeException("Не удалось сохранить транзакцию", e);
        }
    }

    /**
     * Обновляет статус транзакции
     */
    public void updateStatus(String transactionId, String status, String authCode) {
        String sql = "UPDATE transactions SET status = ?, auth_code = ? WHERE transaction_id = ?";
        
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, status);
            stmt.setString(2, authCode);
            stmt.setString(3, transactionId);
            
            int rowsUpdated = stmt.executeUpdate();
            if (rowsUpdated > 0) {
                logger.debug("Статус транзакции обновлён: {} -> {}", transactionId, status);
            } else {
                logger.warn("Транзакция не найдена для обновления: {}", transactionId);
            }
            
        } catch (SQLException e) {
            logger.error("Ошибка обновления статуса транзакции", e);
        }
    }

    /**
     * Получает транзакцию по ID
     */
    public Transaction findById(String transactionId) {
        String sql = "SELECT * FROM transactions WHERE transaction_id = ?";
        
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, transactionId);
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToTransaction(rs);
                }
            }
            
        } catch (SQLException e) {
            logger.error("Ошибка поиска транзакции", e);
        }
        
        return null;
    }

    /**
     * Получает все транзакции
     */
    public List<Transaction> findAll() {
        String sql = "SELECT * FROM transactions ORDER BY created_at DESC";
        List<Transaction> transactions = new ArrayList<>();
        
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                transactions.add(mapResultSetToTransaction(rs));
            }
            
        } catch (SQLException e) {
            logger.error("Ошибка получения транзакций", e);
        }
        
        return transactions;
    }

    /**
     * Получает статистику транзакций
     */
    public TransactionStats getStats() {
        String sql = "SELECT " +
            "COUNT(*) as total_count," +
            "SUM(CASE WHEN status = 'APPROVED' THEN 1 ELSE 0 END) as approved_count," +
            "SUM(CASE WHEN status = 'DECLINED' THEN 1 ELSE 0 END) as declined_count," +
            "SUM(CASE WHEN status = 'APPROVED' THEN amount ELSE 0 END) as total_amount " +
            "FROM transactions";
        
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            if (rs.next()) {
                return new TransactionStats(
                    rs.getInt("total_count"),
                    rs.getInt("approved_count"),
                    rs.getInt("declined_count"),
                    rs.getLong("total_amount")
                );
            }
            
        } catch (SQLException e) {
            logger.error("Ошибка получения статистики", e);
        }
        
        return new TransactionStats(0, 0, 0, 0);
    }

    /**
     * Маппинг ResultSet в Transaction
     */
    private Transaction mapResultSetToTransaction(ResultSet rs) throws SQLException {
        Transaction transaction = new Transaction();
        transaction.setCardPan(rs.getString("card_pan"));
        transaction.setAmount(rs.getLong("amount"));
        transaction.setTransactionId(rs.getString("transaction_id"));
        transaction.setMerchantId(rs.getString("merchant_id"));
        transaction.setTimestamp(rs.getTimestamp("timestamp").toLocalDateTime());
        return transaction;
    }

    /**
     * Класс для статистики транзакций
     */
    public static class TransactionStats {
        private final int totalCount;
        private final int approvedCount;
        private final int declinedCount;
        private final long totalAmount;

        public TransactionStats(int totalCount, int approvedCount, int declinedCount, long totalAmount) {
            this.totalCount = totalCount;
            this.approvedCount = approvedCount;
            this.declinedCount = declinedCount;
            this.totalAmount = totalAmount;
        }

        public int getTotalCount() { return totalCount; }
        public int getApprovedCount() { return approvedCount; }
        public int getDeclinedCount() { return declinedCount; }
        public long getTotalAmount() { return totalAmount; }

        @Override
        public String toString() {
            return String.format("Stats{total=%d, approved=%d, declined=%d, amount=%d}",
                totalCount, approvedCount, declinedCount, totalAmount);
        }
    }
}

