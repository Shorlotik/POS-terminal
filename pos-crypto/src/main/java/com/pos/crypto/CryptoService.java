package com.pos.crypto;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;

/**
 * Сервис для криптографических операций
 */
public class CryptoService {
    private static final Logger logger = LoggerFactory.getLogger(CryptoService.class);
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String AES_ALGORITHM = "AES";
    private static final String AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String RSA_ALGORITHM = "RSA";
    private static final String RSA_OAEP_TRANSFORMATION = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 16;
    private static final int AES_KEY_LENGTH = 256;

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    /**
     * Генерирует HMAC-SHA-256 подпись для данных
     */
    public byte[] generateHmac(byte[] data, byte[] key) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        SecretKeySpec secretKeySpec = new SecretKeySpec(key, HMAC_ALGORITHM);
        mac.init(secretKeySpec);
        return mac.doFinal(data);
    }

    /**
     * Проверяет HMAC подпись
     */
    public boolean verifyHmac(byte[] data, byte[] signature, byte[] key) throws Exception {
        byte[] calculatedHmac = generateHmac(data, key);
        return Arrays.equals(calculatedHmac, signature);
    }

    /**
     * Генерирует случайный AES ключ
     */
    public SecretKey generateAesKey() throws Exception {
        KeyGenerator keyGenerator = KeyGenerator.getInstance(AES_ALGORITHM);
        keyGenerator.init(AES_KEY_LENGTH);
        return keyGenerator.generateKey();
    }

    /**
     * Шифрует данные с помощью AES-GCM
     */
    public byte[] encryptAesGcm(byte[] data, SecretKey key) throws Exception {
        Cipher cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key);
        
        byte[] iv = cipher.getIV();
        byte[] encryptedData = cipher.doFinal(data);
        
        // Объединяем IV и зашифрованные данные
        byte[] result = new byte[iv.length + encryptedData.length];
        System.arraycopy(iv, 0, result, 0, iv.length);
        System.arraycopy(encryptedData, 0, result, iv.length, encryptedData.length);
        
        return result;
    }

    /**
     * Расшифровывает данные с помощью AES-GCM
     */
    public byte[] decryptAesGcm(byte[] encryptedData, SecretKey key) throws Exception {
        Cipher cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION);
        
        // Извлекаем IV и зашифрованные данные
        byte[] iv = Arrays.copyOfRange(encryptedData, 0, GCM_IV_LENGTH);
        byte[] ciphertext = Arrays.copyOfRange(encryptedData, GCM_IV_LENGTH, encryptedData.length);
        
        GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH * 8, iv);
        cipher.init(Cipher.DECRYPT_MODE, key, gcmSpec);
        
        return cipher.doFinal(ciphertext);
    }

    /**
     * Шифрует AES ключ с помощью RSA-OAEP
     */
    public byte[] encryptRsaOaep(SecretKey aesKey, PublicKey rsaPublicKey) throws Exception {
        Cipher cipher = Cipher.getInstance(RSA_OAEP_TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, rsaPublicKey);
        return cipher.doFinal(aesKey.getEncoded());
    }

    /**
     * Расшифровывает AES ключ с помощью RSA-OAEP
     */
    public SecretKey decryptRsaOaep(byte[] encryptedAesKey, PrivateKey rsaPrivateKey) throws Exception {
        Cipher cipher = Cipher.getInstance(RSA_OAEP_TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, rsaPrivateKey);
        byte[] aesKeyBytes = cipher.doFinal(encryptedAesKey);
        return new SecretKeySpec(aesKeyBytes, AES_ALGORITHM);
    }

    /**
     * Генерирует пару RSA ключей
     */
    public KeyPair generateRsaKeyPair() throws Exception {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance(RSA_ALGORITHM);
        keyPairGenerator.initialize(2048);
        return keyPairGenerator.generateKeyPair();
    }

    /**
     * Конвертирует PublicKey в байты
     */
    public byte[] publicKeyToBytes(PublicKey publicKey) {
        return publicKey.getEncoded();
    }

    /**
     * Конвертирует байты в PublicKey
     */
    public PublicKey bytesToPublicKey(byte[] keyBytes) throws Exception {
        X509EncodedKeySpec keySpec = new X509EncodedKeySpec(keyBytes);
        KeyFactory keyFactory = KeyFactory.getInstance(RSA_ALGORITHM);
        return keyFactory.generatePublic(keySpec);
    }

    /**
     * Конвертирует PrivateKey в байты
     */
    public byte[] privateKeyToBytes(PrivateKey privateKey) {
        return privateKey.getEncoded();
    }

    /**
     * Конвертирует байты в PrivateKey
     */
    public PrivateKey bytesToPrivateKey(byte[] keyBytes) throws Exception {
        PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(keyBytes);
        KeyFactory keyFactory = KeyFactory.getInstance(RSA_ALGORITHM);
        return keyFactory.generatePrivate(keySpec);
    }
}

