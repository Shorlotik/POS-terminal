package com.pos.common.tlv;

import com.pos.common.util.ByteUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Кодировщик TLV (Tag-Length-Value) данных
 */
public class TlvEncoder {
    
    // TLV теги для полей транзакции
    public static final byte TAG_PAN = 0x10;
    public static final byte TAG_AMOUNT = 0x20;
    public static final byte TAG_TRANSACTION_ID = 0x30;
    public static final byte TAG_MERCHANT_ID = 0x40;
    public static final byte TAG_TIMESTAMP = 0x50;

    /**
     * Кодирует транзакцию в TLV формат
     */
    public byte[] encodeTransaction(TransactionData transaction) {
        List<byte[]> tlvFields = new ArrayList<>();
        
        // PAN
        if (transaction.getCardPan() != null) {
            tlvFields.add(encodeTlvField(TAG_PAN, transaction.getCardPan().getBytes(StandardCharsets.UTF_8)));
        }
        
        // Amount (в Middle-Endian формате)
        if (transaction.getAmount() > 0) {
            byte[] amountBytes = ByteUtils.longToMiddleEndian(transaction.getAmount());
            tlvFields.add(encodeTlvField(TAG_AMOUNT, amountBytes));
        }
        
        // Transaction ID
        if (transaction.getTransactionId() != null) {
            tlvFields.add(encodeTlvField(TAG_TRANSACTION_ID, transaction.getTransactionId().getBytes(StandardCharsets.UTF_8)));
        }
        
        // Merchant ID
        if (transaction.getMerchantId() != null) {
            tlvFields.add(encodeTlvField(TAG_MERCHANT_ID, transaction.getMerchantId().getBytes(StandardCharsets.UTF_8)));
        }
        
        // Timestamp
        if (transaction.getTimestamp() > 0) {
            byte[] timestampBytes = ByteUtils.longToMiddleEndian(transaction.getTimestamp());
            tlvFields.add(encodeTlvField(TAG_TIMESTAMP, timestampBytes));
        }
        
        // Объединяем все поля
        int totalLength = tlvFields.stream().mapToInt(field -> field.length).sum();
        byte[] result = new byte[totalLength];
        int offset = 0;
        
        for (byte[] field : tlvFields) {
            System.arraycopy(field, 0, result, offset, field.length);
            offset += field.length;
        }
        
        return result;
    }

    /**
     * Кодирует одно TLV поле
     */
    private byte[] encodeTlvField(byte tag, byte[] value) {
        byte[] length = ByteUtils.shortToMiddleEndian((short) value.length);
        
        byte[] result = new byte[1 + 2 + value.length]; // TAG + LENGTH + VALUE
        result[0] = tag;
        result[1] = length[0];
        result[2] = length[1];
        System.arraycopy(value, 0, result, 3, value.length);
        
        return result;
    }

    /**
     * Кодирует запрос на смену ключа
     */
    public byte[] encodeKeyRotationRequest() {
        return encodeTlvField((byte) 0x90, new byte[0]); // Пустое значение для запроса смены ключа
    }
}

