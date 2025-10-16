package com.pos.common.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Модель транзакции
 */
public class Transaction {
    private String cardPan;
    private long amount; // в копейках/центах
    private String transactionId;
    private String merchantId;
    private LocalDateTime timestamp;

    public Transaction() {
        this.timestamp = LocalDateTime.now();
    }

    public Transaction(String cardPan, long amount, String merchantId) {
        this();
        this.cardPan = cardPan;
        this.amount = amount;
        this.merchantId = merchantId;
        this.transactionId = UUID.randomUUID().toString() + "_" + System.currentTimeMillis();
    }

    // Getters and Setters
    public String getCardPan() {
        return cardPan;
    }

    public void setCardPan(String cardPan) {
        this.cardPan = cardPan;
    }

    public long getAmount() {
        return amount;
    }

    public void setAmount(long amount) {
        this.amount = amount;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public String getMerchantId() {
        return merchantId;
    }

    public void setMerchantId(String merchantId) {
        this.merchantId = merchantId;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    @Override
    public String toString() {
        return "Transaction{" +
                "cardPan='" + cardPan + '\'' +
                ", amount=" + amount +
                ", transactionId='" + transactionId + '\'' +
                ", merchantId='" + merchantId + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}

