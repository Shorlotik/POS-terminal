package com.pos.crypto;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.SecretKey;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Менеджер для управления ключами
 */
public class KeyManager {
    private static final Logger logger = LoggerFactory.getLogger(KeyManager.class);
    
    private final CryptoService cryptoService;
    private final AtomicInteger transactionCount = new AtomicInteger(0);
    private final int keyRotationInterval = 10; // смена ключа каждые 10 транзакций
    
    private SecretKey currentHmacKey;
    private SecretKey currentAesKey;
    private KeyPair rsaKeyPair;
    
    public KeyManager(CryptoService cryptoService) {
        this.cryptoService = cryptoService;
        initializeKeys();
    }

    /**
     * Инициализация ключей
     */
    private void initializeKeys() {
        try {
            // Генерируем RSA ключи
            this.rsaKeyPair = cryptoService.generateRsaKeyPair();
            
            // Генерируем начальные симметричные ключи
            this.currentHmacKey = generateHmacKey();
            this.currentAesKey = cryptoService.generateAesKey();
            
            logger.info("Ключи инициализированы");
        } catch (Exception e) {
            logger.error("Ошибка инициализации ключей", e);
            throw new RuntimeException("Не удалось инициализировать ключи", e);
        }
    }

    /**
     * Генерирует новый HMAC ключ
     */
    private SecretKey generateHmacKey() throws Exception {
        return cryptoService.generateAesKey(); // Используем AES ключ как HMAC ключ
    }

    /**
     * Получает текущий HMAC ключ
     */
    public SecretKey getCurrentHmacKey() {
        return currentHmacKey;
    }

    /**
     * Получает текущий AES ключ
     */
    public SecretKey getCurrentAesKey() {
        return currentAesKey;
    }

    /**
     * Получает публичный RSA ключ
     */
    public PublicKey getRsaPublicKey() {
        return rsaKeyPair.getPublic();
    }

    /**
     * Получает приватный RSA ключ
     */
    public PrivateKey getRsaPrivateKey() {
        return rsaKeyPair.getPrivate();
    }

    /**
     * Проверяет необходимость смены ключей и выполняет её при необходимости
     */
    public boolean checkAndRotateKeys() {
        int count = transactionCount.incrementAndGet();
        if (count % keyRotationInterval == 0) {
            try {
                rotateKeys();
                logger.info("Ключи сменены после {} транзакций", count);
                return true;
            } catch (Exception e) {
                logger.error("Ошибка смены ключей", e);
                return false;
            }
        }
        return false;
    }

    /**
     * Смена ключей
     */
    private void rotateKeys() throws Exception {
        this.currentHmacKey = generateHmacKey();
        this.currentAesKey = cryptoService.generateAesKey();
    }

    /**
     * Принудительная смена ключей
     */
    public void forceKeyRotation() {
        try {
            rotateKeys();
            logger.info("Принудительная смена ключей выполнена");
        } catch (Exception e) {
            logger.error("Ошибка принудительной смены ключей", e);
        }
    }

    /**
     * Получает количество обработанных транзакций
     */
    public int getTransactionCount() {
        return transactionCount.get();
    }

    /**
     * Сбрасывает счётчик транзакций
     */
    public void resetTransactionCount() {
        transactionCount.set(0);
    }
}

