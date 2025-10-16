package com.pos.crypto;

import org.junit.Test;
import static org.junit.Assert.*;

import javax.crypto.SecretKey;
import java.security.KeyPair;

/**
 * Тесты для CryptoService
 */
public class CryptoServiceTest {

    @Test
    public void testHmacGenerationAndVerification() throws Exception {
        CryptoService cryptoService = new CryptoService();
        byte[] data = "test data".getBytes();
        byte[] key = "test key".getBytes();
        
        byte[] hmac = cryptoService.generateHmac(data, key);
        assertNotNull(hmac);
        assertEquals(32, hmac.length); // SHA-256 produces 32 bytes
        
        boolean isValid = cryptoService.verifyHmac(data, hmac, key);
        assertTrue(isValid);
        
        // Test with wrong key
        byte[] wrongKey = "wrong key".getBytes();
        boolean isInvalid = cryptoService.verifyHmac(data, hmac, wrongKey);
        assertFalse(isInvalid);
    }

    @Test
    public void testAesGcmEncryptionDecryption() throws Exception {
        CryptoService cryptoService = new CryptoService();
        SecretKey aesKey = cryptoService.generateAesKey();
        byte[] data = "test data for encryption".getBytes();
        
        byte[] encrypted = cryptoService.encryptAesGcm(data, aesKey);
        assertNotNull(encrypted);
        assertTrue(encrypted.length > data.length); // Should include IV
        
        byte[] decrypted = cryptoService.decryptAesGcm(encrypted, aesKey);
        assertArrayEquals(data, decrypted);
    }

    @Test
    public void testRsaOaepEncryptionDecryption() throws Exception {
        CryptoService cryptoService = new CryptoService();
        KeyPair keyPair = cryptoService.generateRsaKeyPair();
        SecretKey aesKey = cryptoService.generateAesKey();
        
        byte[] encrypted = cryptoService.encryptRsaOaep(aesKey, keyPair.getPublic());
        assertNotNull(encrypted);
        assertEquals(256, encrypted.length); // 2048-bit RSA produces 256 bytes
        
        SecretKey decryptedKey = cryptoService.decryptRsaOaep(encrypted, keyPair.getPrivate());
        assertArrayEquals(aesKey.getEncoded(), decryptedKey.getEncoded());
    }

    @Test
    public void testKeySerialization() throws Exception {
        CryptoService cryptoService = new CryptoService();
        KeyPair keyPair = cryptoService.generateRsaKeyPair();
        
        // Test public key serialization
        byte[] publicKeyBytes = cryptoService.publicKeyToBytes(keyPair.getPublic());
        assertNotNull(publicKeyBytes);
        
        var deserializedPublicKey = cryptoService.bytesToPublicKey(publicKeyBytes);
        assertEquals(keyPair.getPublic(), deserializedPublicKey);
        
        // Test private key serialization
        byte[] privateKeyBytes = cryptoService.privateKeyToBytes(keyPair.getPrivate());
        assertNotNull(privateKeyBytes);
        
        var deserializedPrivateKey = cryptoService.bytesToPrivateKey(privateKeyBytes);
        assertEquals(keyPair.getPrivate(), deserializedPrivateKey);
    }
}

