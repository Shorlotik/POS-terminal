package com.pos.server;

import com.pos.server.database.TransactionRepository;
import com.pos.server.network.ServerHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Сервер эквайринга
 */
public class ProcessingServer {
    private static final Logger logger = LoggerFactory.getLogger(ProcessingServer.class);
    
    private final int port;
    private final TransactionRepository transactionRepository;
    private final ExecutorService executorService;
    private volatile boolean running = false;
    private ServerSocket serverSocket;

    public ProcessingServer(int port) {
        this.port = port;
        this.transactionRepository = new TransactionRepository();
        this.executorService = Executors.newFixedThreadPool(10);
        
        logger.info("Сервер эквайринга инициализирован на порту {}", port);
    }

    /**
     * Запускает сервер
     */
    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        
        logger.info("Сервер эквайринга запущен на порту {}", port);
        
        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                logger.info("Новое соединение от {}", clientSocket.getRemoteSocketAddress());
                
                // Обрабатываем клиента в отдельном потоке
                executorService.submit(new ServerHandler(clientSocket, transactionRepository));
                
            } catch (IOException e) {
                if (running) {
                    logger.error("Ошибка при принятии соединения", e);
                }
            }
        }
    }

    /**
     * Останавливает сервер
     */
    public void stop() {
        running = false;
        
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            logger.error("Ошибка при закрытии сервера", e);
        }
        
        executorService.shutdown();
        logger.info("Сервер эквайринга остановлен");
    }

    public static void main(String[] args) {
        int port = 8080;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                logger.warn("Неверный порт, используем по умолчанию: {}", port);
            }
        }
        
        ProcessingServer server = new ProcessingServer(port);
        
        // Добавляем обработчик для graceful shutdown
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            logger.info("Получен сигнал завершения, останавливаем сервер...");
            server.stop();
        }));
        
        try {
            server.start();
        } catch (IOException e) {
            logger.error("Не удалось запустить сервер", e);
            System.exit(1);
        }
    }
}

