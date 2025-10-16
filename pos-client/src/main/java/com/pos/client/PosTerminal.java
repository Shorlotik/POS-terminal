package com.pos.client;

import com.pos.client.network.TcpClient;
import com.pos.common.model.Transaction;
import com.pos.common.model.TransactionResponse;
import com.pos.common.tlv.TransactionData;
import com.pos.common.tlv.TlvEncoder;
import com.pos.common.util.ByteUtils;
import com.pos.crypto.CryptoService;
import com.pos.crypto.KeyManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.SecretKey;
import java.security.PublicKey;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * POS-терминал
 */
public class PosTerminal {
    private static final Logger logger = LoggerFactory.getLogger(PosTerminal.class);
    
    private final CryptoService cryptoService;
    private final KeyManager keyManager;
    private final TcpClient tcpClient;
    private final TlvEncoder tlvEncoder;
    private final Random random = new Random();
    
    // Конфигурация
    private final String merchantId;
    private final String serverHost;
    private final int serverPort;
    
    public PosTerminal(String merchantId, String serverHost, int serverPort) {
        this.merchantId = merchantId;
        this.serverHost = serverHost;
        this.serverPort = serverPort;
        
        this.cryptoService = new CryptoService();
        this.keyManager = new KeyManager(cryptoService);
        this.tcpClient = new TcpClient(serverHost, serverPort, 3000, 2); // 3 сек таймаут, 2 повтора
        this.tlvEncoder = new TlvEncoder();
        
        logger.info("POS-терминал инициализирован для мерчанта: {}", merchantId);
    }

    /**
     * Обрабатывает транзакцию
     */
    public TransactionResponse processTransaction(String cardPan, long amount) {
        try {
            logger.info("Начинаем обработку транзакции: PAN={}, Amount={}", maskCardPan(cardPan), amount);
            
            // Создаём транзакцию
            Transaction transaction = new Transaction(cardPan, amount, merchantId);
            
            // Проверяем необходимость смены ключей
            boolean keyRotated = keyManager.checkAndRotateKeys();
            if (keyRotated) {
                logger.info("Выполнена смена ключей");
            }
            
            // Создаём пакет
            byte[] packet = createPacket(transaction);
            
            // Отправляем пакет
            TransactionResponse response = tcpClient.sendPacket(packet);
            
            logger.info("Транзакция обработана: {}", response.getStatus());
            return response;
            
        } catch (Exception e) {
            logger.error("Ошибка обработки транзакции", e);
            return new TransactionResponse(TransactionResponse.Status.DECLINED, null, System.currentTimeMillis());
        }
    }

    /**
     * Создаёт пакет для отправки на сервер
     */
    private byte[] createPacket(Transaction transaction) throws Exception {
        // Создаём TLV данные
        TransactionData transactionData = new TransactionData(
            transaction.getCardPan(),
            transaction.getAmount(),
            transaction.getTransactionId(),
            transaction.getMerchantId(),
            System.currentTimeMillis()
        );
        
        byte[] tlvData = tlvEncoder.encodeTransaction(transactionData);
        
        // Проверяем на подозрительные байты
        if (ByteUtils.containsSuspiciousByte(tlvData)) {
            logger.warn("Обнаружены подозрительные байты в данных транзакции");
        }
        
        // Получаем ключи
        SecretKey hmacKey = keyManager.getCurrentHmacKey();
        SecretKey aesKey = keyManager.getCurrentAesKey();
        PublicKey rsaPublicKey = keyManager.getRsaPublicKey();
        
        // Шифруем AES ключ с помощью RSA
        byte[] encryptedAesKey = cryptoService.encryptRsaOaep(aesKey, rsaPublicKey);
        
        // Шифруем TLV данные с помощью AES-GCM
        byte[] encryptedTlvData = cryptoService.encryptAesGcm(tlvData, aesKey);
        
        // Создаём HMAC подпись
        byte[] dataToSign = new byte[encryptedAesKey.length + encryptedTlvData.length];
        System.arraycopy(encryptedAesKey, 0, dataToSign, 0, encryptedAesKey.length);
        System.arraycopy(encryptedTlvData, 0, dataToSign, encryptedAesKey.length, encryptedTlvData.length);
        
        byte[] hmac = cryptoService.generateHmac(dataToSign, hmacKey.getEncoded());
        
        // Создаём финальный пакет
        return createFinalPacket(encryptedAesKey, encryptedTlvData, hmac);
    }

    /**
     * Создаёт финальный пакет в формате [HEADER][ENCRYPTED_SESSION_KEY][IV][HMAC][ENCRYPTED_TLV_DATA]
     */
    private byte[] createFinalPacket(byte[] encryptedAesKey, byte[] encryptedTlvData, byte[] hmac) {
        int totalLength = 4 + encryptedAesKey.length + 12 + hmac.length + encryptedTlvData.length;
        
        byte[] packet = new byte[totalLength];
        int offset = 0;
        
        // HEADER (4 байта)
        packet[offset++] = 0x01; // версия протокола
        packet[offset++] = 0x01; // тип сообщения (транзакция)
        
        // Длина пакета (2 байта в Middle-Endian)
        byte[] lengthBytes = ByteUtils.shortToMiddleEndian((short) (totalLength - 4));
        packet[offset++] = lengthBytes[0];
        packet[offset++] = lengthBytes[1];
        
        // ENCRYPTED_SESSION_KEY
        System.arraycopy(encryptedAesKey, 0, packet, offset, encryptedAesKey.length);
        offset += encryptedAesKey.length;
        
        // IV (12 байт) - извлекаем из зашифрованных данных
        System.arraycopy(encryptedTlvData, 0, packet, offset, 12);
        offset += 12;
        
        // HMAC
        System.arraycopy(hmac, 0, packet, offset, hmac.length);
        offset += hmac.length;
        
        // ENCRYPTED_TLV_DATA (без IV)
        System.arraycopy(encryptedTlvData, 12, packet, offset, encryptedTlvData.length - 12);
        
        return packet;
    }

    /**
     * Маскирует номер карты
     */
    private String maskCardPan(String cardPan) {
        if (cardPan == null || cardPan.length() < 8) {
            return cardPan;
        }
        
        String start = cardPan.substring(0, 4);
        String end = cardPan.substring(cardPan.length() - 4);
        return start + "********" + end;
    }

    /**
     * Генерирует случайную транзакцию для тестирования
     */
    public TransactionResponse generateRandomTransaction() {
        String[] cardPans = {
            "4242424242424242",
            "5555555555554444",
            "378282246310005",
            "6011111111111117"
        };
        
        String cardPan = cardPans[random.nextInt(cardPans.length)];
        long amount = 1000 + random.nextInt(9000); // от 10.00 до 100.00
        
        return processTransaction(cardPan, amount);
    }

    /**
     * Запускает терминал в режиме тестирования
     */
    public void startTestMode() {
        logger.info("Запуск тестового режима POS-терминала");
        
        try {
            for (int i = 0; i < 15; i++) {
                logger.info("=== Транзакция {} ===", i + 1);
                
                TransactionResponse response = generateRandomTransaction();
                logger.info("Результат: {}", response);
                
                TimeUnit.SECONDS.sleep(2);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.info("Тестовый режим прерван");
        }
        
        logger.info("Тестовый режим завершён");
    }

    public static void main(String[] args) {
        String merchantId = "MERCHANT_001";
        String serverHost = "localhost";
        int serverPort = 8080;
        
        PosTerminal terminal = new PosTerminal(merchantId, serverHost, serverPort);
        terminal.startTestMode();
    }
}

