package com.pos.common.util;

/**
 * Утилиты для работы с байтами и Middle-Endian порядком
 */
public class ByteUtils {

    /**
     * Конвертирует int в Middle-Endian порядок байт
     * Middle-Endian: 0x01 0x00 → 0x00 0x01
     */
    public static byte[] intToMiddleEndian(int value) {
        byte[] bytes = new byte[4];
        bytes[0] = (byte) (value & 0xFF);
        bytes[1] = (byte) ((value >> 8) & 0xFF);
        bytes[2] = (byte) ((value >> 16) & 0xFF);
        bytes[3] = (byte) ((value >> 24) & 0xFF);
        return bytes;
    }

    /**
     * Конвертирует long в Middle-Endian порядок байт
     */
    public static byte[] longToMiddleEndian(long value) {
        byte[] bytes = new byte[8];
        for (int i = 0; i < 8; i++) {
            bytes[i] = (byte) ((value >> (i * 8)) & 0xFF);
        }
        return bytes;
    }

    /**
     * Конвертирует Middle-Endian байты в int
     */
    public static int middleEndianToInt(byte[] bytes) {
        int result = 0;
        for (int i = 0; i < bytes.length; i++) {
            result |= ((bytes[i] & 0xFF) << (i * 8));
        }
        return result;
    }

    /**
     * Конвертирует Middle-Endian байты в long
     */
    public static long middleEndianToLong(byte[] bytes) {
        long result = 0;
        for (int i = 0; i < bytes.length; i++) {
            result |= ((long) (bytes[i] & 0xFF) << (i * 8));
        }
        return result;
    }

    /**
     * Конвертирует short в Middle-Endian порядок байт
     */
    public static byte[] shortToMiddleEndian(short value) {
        byte[] bytes = new byte[2];
        bytes[0] = (byte) (value & 0xFF);
        bytes[1] = (byte) ((value >> 8) & 0xFF);
        return bytes;
    }

    /**
     * Конвертирует Middle-Endian байты в short
     */
    public static short middleEndianToShort(byte[] bytes) {
        return (short) (((bytes[1] & 0xFF) << 8) | (bytes[0] & 0xFF));
    }

    /**
     * Проверяет наличие подозрительного байта 0xFF в данных
     */
    public static boolean containsSuspiciousByte(byte[] data) {
        for (byte b : data) {
            if (b == (byte) 0xFF) {
                return true;
            }
        }
        return false;
    }

    /**
     * Конвертирует массив байт в hex строку для отладки
     */
    public static String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }
}

