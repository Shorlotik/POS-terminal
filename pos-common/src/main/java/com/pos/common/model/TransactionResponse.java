package com.pos.common.model;

/**
 * Ответ сервера на транзакцию
 */
public class TransactionResponse {
    public enum Status {
        APPROVED, DECLINED, TIMEOUT
    }

    private Status status;
    private String authCode;
    private long timestamp;
    private String errorMessage;

    public TransactionResponse() {
    }

    public TransactionResponse(Status status, String authCode, long timestamp) {
        this.status = status;
        this.authCode = authCode;
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public String getAuthCode() {
        return authCode;
    }

    public void setAuthCode(String authCode) {
        this.authCode = authCode;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    @Override
    public String toString() {
        return "TransactionResponse{" +
                "status=" + status +
                ", authCode='" + authCode + '\'' +
                ", timestamp=" + timestamp +
                ", errorMessage='" + errorMessage + '\'' +
                '}';
    }
}

