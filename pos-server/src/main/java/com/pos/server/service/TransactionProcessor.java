package com.pos.server.service;

import com.pos.common.model.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Random;

/**
 * Сервис обработки транзакций
 */
public class TransactionProcessor {
    private static final Logger logger = LoggerFactory.getLogger(TransactionProcessor.class);
    private final Random random = new Random();

    /**
     * Обрабатывает транзакцию
     */
    public boolean processTransaction(Transaction transaction) {
        logger.info("Обработка транзакции: {}", transaction.getTransactionId());
        
        // Простая логика одобрения/отклонения
        // В реальной системе здесь была бы интеграция с банком-эмитентом
        
        // Проверяем сумму (отклоняем слишком большие суммы)
        if (transaction.getAmount() > 100000) { // больше 1000.00
            logger.info("Транзакция отклонена: слишком большая сумма {}", transaction.getAmount());
            return false;
        }
        
        // Проверяем PAN (отклоняем тестовые карты с определёнными номерами)
        String cardPan = transaction.getCardPan();
        if (cardPan != null && cardPan.startsWith("4000000000000002")) {
            logger.info("Транзакция отклонена: тестовая карта для отклонения");
            return false;
        }
        
        // Случайное одобрение/отклонение (90% одобрений)
        boolean approved = random.nextDouble() < 0.9;
        
        if (approved) {
            logger.info("Транзакция одобрена: {}", transaction.getTransactionId());
        } else {
            logger.info("Транзакция отклонена: {}", transaction.getTransactionId());
        }
        
        return approved;
    }
}

