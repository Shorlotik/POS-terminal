package com.pos.common.tlv;

/**
 * Данные транзакции для TLV кодирования
 */
public class TransactionData {
    private String cardPan;
    private long amount;
    private String transactionId;
    private String merchantId;
    private long timestamp;

    public TransactionData() {
    }

    public TransactionData(String cardPan, long amount, String transactionId, String merchantId, long timestamp) {
        this.cardPan = cardPan;
        this.amount = amount;
        this.transactionId = transactionId;
        this.merchantId = merchantId;
        this.timestamp = timestamp;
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

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    @Override
    public String toString() {
        return "TransactionData{" +
                "cardPan='" + cardPan + '\'' +
                ", amount=" + amount +
                ", transactionId='" + transactionId + '\'' +
                ", merchantId='" + merchantId + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}

