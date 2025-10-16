package com.pos.common.tlv;

import com.pos.common.util.ByteUtils;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Декодировщик TLV (Tag-Length-Value) данных
 */
public class TlvDecoder {
    
    /**
     * Декодирует TLV данные в TransactionData
     */
    public TransactionData decodeTransaction(byte[] tlvData) {
        Map<Byte, byte[]> fields = parseTlvData(tlvData);
        
        TransactionData transaction = new TransactionData();
        
        // PAN
        if (fields.containsKey(TlvEncoder.TAG_PAN)) {
            transaction.setCardPan(new String(fields.get(TlvEncoder.TAG_PAN), StandardCharsets.UTF_8));
        }
        
        // Amount
        if (fields.containsKey(TlvEncoder.TAG_AMOUNT)) {
            byte[] amountBytes = fields.get(TlvEncoder.TAG_AMOUNT);
            transaction.setAmount(ByteUtils.middleEndianToLong(amountBytes));
        }
        
        // Transaction ID
        if (fields.containsKey(TlvEncoder.TAG_TRANSACTION_ID)) {
            transaction.setTransactionId(new String(fields.get(TlvEncoder.TAG_TRANSACTION_ID), StandardCharsets.UTF_8));
        }
        
        // Merchant ID
        if (fields.containsKey(TlvEncoder.TAG_MERCHANT_ID)) {
            transaction.setMerchantId(new String(fields.get(TlvEncoder.TAG_MERCHANT_ID), StandardCharsets.UTF_8));
        }
        
        // Timestamp
        if (fields.containsKey(TlvEncoder.TAG_TIMESTAMP)) {
            byte[] timestampBytes = fields.get(TlvEncoder.TAG_TIMESTAMP);
            transaction.setTimestamp(ByteUtils.middleEndianToLong(timestampBytes));
        }
        
        return transaction;
    }

    /**
     * Парсит TLV данные в Map<tag, value>
     */
    private Map<Byte, byte[]> parseTlvData(byte[] tlvData) {
        Map<Byte, byte[]> fields = new HashMap<>();
        int offset = 0;
        
        while (offset < tlvData.length) {
            if (offset + 3 > tlvData.length) {
                break; // Недостаточно данных для полного TLV поля
            }
            
            // Читаем TAG
            byte tag = tlvData[offset];
            offset++;
            
            // Читаем LENGTH (2 байта в Middle-Endian)
            byte[] lengthBytes = new byte[2];
            lengthBytes[0] = tlvData[offset];
            lengthBytes[1] = tlvData[offset + 1];
            short length = ByteUtils.middleEndianToShort(lengthBytes);
            offset += 2;
            
            // Проверяем, что у нас достаточно данных для VALUE
            if (offset + length > tlvData.length) {
                break;
            }
            
            // Читаем VALUE
            byte[] value = new byte[length];
            System.arraycopy(tlvData, offset, value, 0, length);
            offset += length;
            
            fields.put(tag, value);
        }
        
        return fields;
    }

    /**
     * Проверяет, является ли TLV данные запросом на смену ключа
     */
    public boolean isKeyRotationRequest(byte[] tlvData) {
        Map<Byte, byte[]> fields = parseTlvData(tlvData);
        return fields.containsKey((byte) 0x90);
    }
}

