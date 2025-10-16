package com.pos.client.network;

import com.pos.common.model.TransactionResponse;
import com.pos.common.util.ByteUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;
import java.util.concurrent.TimeUnit;

/**
 * TCP клиент для отправки данных на сервер
 */
public class TcpClient {
    private static final Logger logger = LoggerFactory.getLogger(TcpClient.class);
    
    private final String serverHost;
    private final int serverPort;
    private final int timeoutMs;
    private final int maxRetries;

    public TcpClient(String serverHost, int serverPort, int timeoutMs, int maxRetries) {
        this.serverHost = serverHost;
        this.serverPort = serverPort;
        this.timeoutMs = timeoutMs;
        this.maxRetries = maxRetries;
    }

    /**
     * Отправляет пакет на сервер с повторными попытками
     */
    public TransactionResponse sendPacket(byte[] packet) {
        int attempt = 0;
        Exception lastException = null;
        
        while (attempt <= maxRetries) {
            try {
                logger.info("Попытка {} отправки пакета на {}:{}", attempt + 1, serverHost, serverPort);
                
                TransactionResponse response = sendPacketInternal(packet);
                if (response != null) {
                    logger.info("Пакет успешно отправлен, получен ответ: {}", response.getStatus());
                    return response;
                }
                
            } catch (Exception e) {
                lastException = e;
                logger.warn("Ошибка при отправке пакета (попытка {}): {}", attempt + 1, e.getMessage());
                
                if (attempt < maxRetries) {
                    try {
                        TimeUnit.MILLISECONDS.sleep(1000); // Пауза между попытками
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
            
            attempt++;
        }
        
        logger.error("Не удалось отправить пакет после {} попыток", maxRetries + 1);
        return new TransactionResponse(TransactionResponse.Status.TIMEOUT, null, System.currentTimeMillis());
    }

    /**
     * Внутренний метод отправки пакета
     */
    private TransactionResponse sendPacketInternal(byte[] packet) throws Exception {
        try (Socket socket = new Socket(serverHost, serverPort);
             OutputStream out = socket.getOutputStream();
             InputStream in = socket.getInputStream()) {
            
            socket.setSoTimeout(timeoutMs);
            
            // Отправляем пакет
            out.write(packet);
            out.flush();
            
            logger.debug("Отправлен пакет размером {} байт", packet.length);
            logger.debug("Hex пакета: {}", ByteUtils.bytesToHex(packet));
            
            // Читаем ответ
            byte[] responseData = readResponse(in);
            if (responseData == null || responseData.length == 0) {
                logger.warn("Получен пустой ответ от сервера");
                return null;
            }
            
            logger.debug("Получен ответ размером {} байт", responseData.length);
            logger.debug("Hex ответа: {}", ByteUtils.bytesToHex(responseData));
            
            return parseResponse(responseData);
            
        } catch (java.net.SocketTimeoutException e) {
            logger.warn("Таймаут при ожидании ответа от сервера");
            throw new Exception("Таймаут соединения", e);
        } catch (Exception e) {
            logger.error("Ошибка TCP соединения", e);
            throw e;
        }
    }

    /**
     * Читает ответ от сервера
     */
    private byte[] readResponse(InputStream in) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] data = new byte[1024];
        int bytesRead;
        
        while ((bytesRead = in.read(data)) != -1) {
            buffer.write(data, 0, bytesRead);
            
            // Проверяем, получили ли мы полный ответ
            // В реальной реализации здесь должна быть логика определения конца пакета
            if (bytesRead < data.length) {
                break;
            }
        }
        
        return buffer.toByteArray();
    }

    /**
     * Парсит ответ от сервера
     */
    private TransactionResponse parseResponse(byte[] responseData) {
        if (responseData.length < 1) {
            return new TransactionResponse(TransactionResponse.Status.DECLINED, null, System.currentTimeMillis());
        }
        
        // Простой парсинг ответа (в реальной реализации должен быть более сложный)
        byte statusByte = responseData[0];
        TransactionResponse.Status status;
        
        switch (statusByte) {
            case 0x01:
                status = TransactionResponse.Status.APPROVED;
                break;
            case 0x02:
                status = TransactionResponse.Status.DECLINED;
                break;
            default:
                status = TransactionResponse.Status.DECLINED;
        }
        
        String authCode = null;
        if (status == TransactionResponse.Status.APPROVED && responseData.length >= 7) {
            // Извлекаем 6-значный код авторизации
            byte[] authCodeBytes = new byte[6];
            System.arraycopy(responseData, 1, authCodeBytes, 0, 6);
            authCode = new String(authCodeBytes);
        }
        
        return new TransactionResponse(status, authCode, System.currentTimeMillis());
    }
}

