package com.teravin.kone.integration.rcgif.app.service;

import com.teravin.base.BusinessException;
import com.teravin.kone.integration.rcgif.app.domain.KoneSettings;
import com.teravin.kone.integration.rcgif.app.domain.MessageCall;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@Slf4j
public abstract class AbstractSocketManagerService {

    @Autowired
    protected List<SocketClientService> socketClientServices;

    @Autowired
    protected SchedulerService schedulerService;

    @Autowired
    protected KoneSettings koneSettings;

    protected void disconnect(CountDownLatch countDownLatch){
        socketClientServices.forEach(SocketClientService::disconnect);

        if (countDownLatch.getCount() > 0){
            reconnect(koneSettings.getStartReconnect(), koneSettings.getEndReconnect(), countDownLatch);
        }
    }

    protected void reconnect(int delayStart, int delayEnd, CountDownLatch countDownLatch) {
        log.info("RECONNECTING IN {}", delayStart);
        schedulerService.reconnectionScheduler(() -> {
            try {
                socketClientServices.forEach(socketClientService -> {
                    try {
                        socketClientService.connect();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                });
                log.info("CONNECTION ESTABLISHED");
                countDownLatch.countDown();
            } catch (RuntimeException e) {
                if(delayStart >= delayEnd){
                    reconnect(delayStart, delayEnd, countDownLatch);
                }
                else {
                    reconnect(delayStart * 2, delayEnd, countDownLatch); // Schedule next attempt
                }
            }

        }, delayStart);
    }

    protected void sendMessage(MessageCall messageCall){
        socketClientServices.forEach(socketClientService -> {
            socketClientService.sendMessage(messageCall);
        });
    }

    protected List<byte[]> sendMessageWithResponse(MessageCall messageCall) {
        if (socketClientServices.isEmpty()) {
            throw new BusinessException("SKT-00001", "No Socket Connection");
        }

        ExecutorService executorService = Executors.newFixedThreadPool(socketClientServices.size());
        List<CompletableFuture<byte[]>> futures = new ArrayList<>();
        List<byte[]> responses = new CopyOnWriteArrayList<>();

        socketClientServices.forEach(socketClientService -> {
            CompletableFuture<byte[]> future = CompletableFuture.supplyAsync(() -> {
                byte[] response = socketClientService.sendMessageWithResponse(messageCall);
                responses.add(response);
                return response;
            }, executorService);
            futures.add(future);
        });

        CompletableFuture<Object> anyOfFuture = CompletableFuture.anyOf(futures.toArray(new CompletableFuture[0]));

        try {
            anyOfFuture.get();
            futures.forEach(future -> future.cancel(true));
            return new ArrayList<>(responses);
        } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException("Failed to get response", e);
        } finally {
            executorService.shutdown();
        }
    }
}
