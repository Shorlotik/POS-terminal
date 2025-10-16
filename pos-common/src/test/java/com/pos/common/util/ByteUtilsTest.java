package com.pos.common.util;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Тесты для ByteUtils
 */
public class ByteUtilsTest {

    @Test
    public void testMiddleEndianInt() {
        int value = 0x12345678;
        byte[] bytes = ByteUtils.intToMiddleEndian(value);
        int result = ByteUtils.middleEndianToInt(bytes);
        assertEquals(value, result);
    }

    @Test
    public void testMiddleEndianLong() {
        long value = 0x123456789ABCDEF0L;
        byte[] bytes = ByteUtils.longToMiddleEndian(value);
        long result = ByteUtils.middleEndianToLong(bytes);
        assertEquals(value, result);
    }

    @Test
    public void testMiddleEndianShort() {
        short value = 0x1234;
        byte[] bytes = ByteUtils.shortToMiddleEndian(value);
        short result = ByteUtils.middleEndianToShort(bytes);
        assertEquals(value, result);
    }

    @Test
    public void testContainsSuspiciousByte() {
        byte[] normalData = {0x01, 0x02, 0x03, 0x04};
        assertFalse(ByteUtils.containsSuspiciousByte(normalData));
        
        byte[] suspiciousData = {0x01, (byte) 0xFF, 0x03, 0x04};
        assertTrue(ByteUtils.containsSuspiciousByte(suspiciousData));
    }

    @Test
    public void testBytesToHex() {
        byte[] data = {0x01, 0x02, (byte) 0xFF, 0x04};
        String hex = ByteUtils.bytesToHex(data);
        assertEquals("0102ff04", hex);
    }
}

