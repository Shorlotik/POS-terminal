package com.pos.server.network;

import com.pos.common.model.Transaction;
import com.pos.common.tlv.TransactionData;
import com.pos.common.tlv.TlvDecoder;
import com.pos.common.util.ByteUtils;
import com.pos.crypto.CryptoService;
import com.pos.crypto.KeyManager;
import com.pos.server.database.TransactionRepository;
import com.pos.server.service.TransactionProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.Random;

/**
 * Обработчик клиентских соединений на сервере
 */
public class ServerHandler implements Runnable {
    private static final Logger logger = LoggerFactory.getLogger(ServerHandler.class);
    
    private final Socket clientSocket;
    private final TransactionRepository transactionRepository;
    private final CryptoService cryptoService;
    private final KeyManager keyManager;
    private final TlvDecoder tlvDecoder;
    private final TransactionProcessor transactionProcessor;
    private final Random random = new Random();

    public ServerHandler(Socket clientSocket, TransactionRepository transactionRepository) {
        this.clientSocket = clientSocket;
        this.transactionRepository = transactionRepository;
        this.cryptoService = new CryptoService();
        this.keyManager = new KeyManager(cryptoService);
        this.tlvDecoder = new TlvDecoder();
        this.transactionProcessor = new TransactionProcessor();
    }

    @Override
    public void run() {
        try (InputStream in = clientSocket.getInputStream();
             OutputStream out = clientSocket.getOutputStream()) {
            
            logger.info("Обработка соединения от {}", clientSocket.getRemoteSocketAddress());
            
            // Читаем пакет
            byte[] packet = readPacket(in);
            if (packet == null) {
                logger.warn("Не удалось прочитать пакет от клиента");
                return;
            }
            
            logger.debug("Получен пакет размером {} байт", packet.length);
            logger.debug("Hex пакета: {}", ByteUtils.bytesToHex(packet));
            
            // Обрабатываем пакет
            byte[] response = processPacket(packet);
            
            // Отправляем ответ
            out.write(response);
            out.flush();
            
            logger.debug("Отправлен ответ размером {} байт", response.length);
            logger.debug("Hex ответа: {}", ByteUtils.bytesToHex(response));
            
        } catch (Exception e) {
            logger.error("Ошибка обработки соединения", e);
        } finally {
            try {
                clientSocket.close();
            } catch (IOException e) {
                logger.warn("Ошибка при закрытии соединения", e);
            }
        }
    }

    /**
     * Читает пакет от клиента
     */
    private byte[] readPacket(InputStream in) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] data = new byte[1024];
        int bytesRead;
        
        while ((bytesRead = in.read(data)) != -1) {
            buffer.write(data, 0, bytesRead);
            
            // В реальной реализации здесь должна быть логика определения конца пакета
            // Пока читаем до закрытия потока или таймаута
            if (bytesRead < data.length) {
                break;
            }
        }
        
        return buffer.toByteArray();
    }

    /**
     * Обрабатывает входящий пакет
     */
    private byte[] processPacket(byte[] packet) {
        try {
            // Парсим заголовок
            if (packet.length < 4) {
                logger.warn("Слишком короткий пакет");
                return createErrorResponse();
            }
            
            byte version = packet[0];
            byte messageType = packet[1];
            
            if (version != 0x01) {
                logger.warn("Неподдерживаемая версия протокола: {}", version);
                return createErrorResponse();
            }
            
            if (messageType == 0x01) {
                // Обработка транзакции
                return processTransactionPacket(packet);
            } else if (messageType == 0x02) {
                // Обработка запроса смены ключей
                return processKeyRotationPacket();
            } else {
                logger.warn("Неизвестный тип сообщения: {}", messageType);
                return createErrorResponse();
            }
            
        } catch (Exception e) {
            logger.error("Ошибка обработки пакета", e);
            return createErrorResponse();
        }
    }

    /**
     * Обрабатывает пакет транзакции
     */
    private byte[] processTransactionPacket(byte[] packet) {
        try {
            // Эмулируем сбои
            if (shouldSimulateTimeout()) {
                logger.info("Эмуляция таймаута сервера");
                Thread.sleep(5000); // Имитируем долгую обработку
                return createTimeoutResponse();
            }
            
            if (shouldSimulateDecline()) {
                logger.info("Эмуляция отклонения транзакции");
                return createDeclineResponse();
            }
            
            // Расшифровываем данные
            TransactionData transactionData = decryptTransactionData(packet);
            if (transactionData == null) {
                logger.warn("Не удалось расшифровать данные транзакции");
                return createErrorResponse();
            }
            
            // Проверяем на подозрительные байты
            if (ByteUtils.containsSuspiciousByte(transactionData.toString().getBytes())) {
                logger.warn("Обнаружена подозрительная транзакция с байтом 0xFF");
                // Логируем, но продолжаем обработку
            }
            
            // Создаём объект транзакции
            Transaction transaction = new Transaction();
            transaction.setCardPan(transactionData.getCardPan());
            transaction.setAmount(transactionData.getAmount());
            transaction.setTransactionId(transactionData.getTransactionId());
            transaction.setMerchantId(transactionData.getMerchantId());
            transaction.setTimestamp(LocalDateTime.now());
            
            // Сохраняем транзакцию
            transactionRepository.save(transaction);
            
            // Обрабатываем транзакцию
            boolean approved = transactionProcessor.processTransaction(transaction);
            
            if (approved) {
                String authCode = generateAuthCode();
                logger.info("Транзакция одобрена: {}, AuthCode: {}", transaction.getTransactionId(), authCode);
                return createApprovalResponse(authCode);
            } else {
                logger.info("Транзакция отклонена: {}", transaction.getTransactionId());
                return createDeclineResponse();
            }
            
        } catch (Exception e) {
            logger.error("Ошибка обработки транзакции", e);
            return createErrorResponse();
        }
    }

    /**
     * Расшифровывает данные транзакции
     */
    private TransactionData decryptTransactionData(byte[] packet) {
        try {
            // Парсим структуру пакета
            int offset = 4; // пропускаем заголовок
            
            // ENCRYPTED_SESSION_KEY (256 байт)
            byte[] encryptedAesKey = new byte[256];
            System.arraycopy(packet, offset, encryptedAesKey, 0, 256);
            offset += 256;
            
            // IV (12 байт)
            byte[] iv = new byte[12];
            System.arraycopy(packet, offset, iv, 0, 12);
            offset += 12;
            
            // HMAC (32 байта)
            byte[] hmac = new byte[32];
            System.arraycopy(packet, offset, hmac, 0, 32);
            offset += 32;
            
            // ENCRYPTED_TLV_DATA
            byte[] encryptedTlvData = new byte[packet.length - offset];
            System.arraycopy(packet, offset, encryptedTlvData, 0, encryptedTlvData.length);
            
            // Расшифровываем AES ключ
            var aesKey = cryptoService.decryptRsaOaep(encryptedAesKey, keyManager.getRsaPrivateKey());
            
            // Расшифровываем TLV данные
            byte[] tlvData = cryptoService.decryptAesGcm(encryptedTlvData, aesKey);
            
            // Проверяем HMAC
            byte[] dataToVerify = new byte[encryptedAesKey.length + encryptedTlvData.length];
            System.arraycopy(encryptedAesKey, 0, dataToVerify, 0, encryptedAesKey.length);
            System.arraycopy(encryptedTlvData, 0, dataToVerify, encryptedAesKey.length, encryptedTlvData.length);
            
            boolean hmacValid = cryptoService.verifyHmac(dataToVerify, hmac, keyManager.getCurrentHmacKey().getEncoded());
            if (!hmacValid) {
                logger.warn("Неверная HMAC подпись");
                return null;
            }
            
            // Декодируем TLV данные
            return tlvDecoder.decodeTransaction(tlvData);
            
        } catch (Exception e) {
            logger.error("Ошибка расшифровки данных", e);
            return null;
        }
    }

    /**
     * Обрабатывает запрос смены ключей
     */
    private byte[] processKeyRotationPacket() {
        logger.info("Обработка запроса смены ключей");
        keyManager.forceKeyRotation();
        return createKeyRotationResponse();
    }

    /**
     * Эмулирует таймаут (5% случаев)
     */
    private boolean shouldSimulateTimeout() {
        return random.nextDouble() < 0.05;
    }

    /**
     * Эмулирует отклонение (3% случаев)
     */
    private boolean shouldSimulateDecline() {
        return random.nextDouble() < 0.03;
    }

    /**
     * Генерирует 6-значный код авторизации
     */
    private String generateAuthCode() {
        return String.format("%06d", random.nextInt(1000000));
    }

    /**
     * Создаёт ответ об одобрении
     */
    private byte[] createApprovalResponse(String authCode) {
        byte[] response = new byte[7];
        response[0] = 0x01; // статус APPROVED
        System.arraycopy(authCode.getBytes(), 0, response, 1, 6);
        return response;
    }

    /**
     * Создаёт ответ об отклонении
     */
    private byte[] createDeclineResponse() {
        return new byte[]{0x02}; // статус DECLINED
    }

    /**
     * Создаёт ответ о таймауте
     */
    private byte[] createTimeoutResponse() {
        return new byte[]{0x03}; // статус TIMEOUT
    }

    /**
     * Создаёт ответ об ошибке
     */
    private byte[] createErrorResponse() {
        return new byte[]{0x04}; // статус ERROR
    }

    /**
     * Создаёт ответ на смену ключей
     */
    private byte[] createKeyRotationResponse() {
        return new byte[]{0x05}; // статус KEY_ROTATED
    }
}

