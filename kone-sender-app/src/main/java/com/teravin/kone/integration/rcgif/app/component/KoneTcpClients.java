package com.teravin.kone.integration.rcgif.app.component;

import com.teravin.kone.integration.rcgif.app.config.DisconnectProperties;
import com.teravin.kone.integration.rcgif.app.config.HostProperties;
import com.teravin.kone.integration.rcgif.app.config.TimeoutProperties;
import com.teravin.kone.integration.rcgif.app.converter.ByteConverter;
import com.teravin.kone.integration.rcgif.app.domain.MessageCall;
import com.teravin.kone.integration.rcgif.app.domain.TcpHost;
import com.teravin.kone.integration.rcgif.app.dto.DisconnectCallDto;
import com.teravin.kone.integration.rcgif.app.dto.SubHeaderDto;
import com.teravin.kone.integration.rcgif.app.dto.TransportationCallDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.DecoderException;
import org.apache.commons.codec.binary.Hex;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@Slf4j
public abstract class KoneTcpClients {

    private final HostProperties hostProperties;

    private final  DisconnectProperties disconnectProperties;

    private final TimeoutProperties timeoutProperties;

    protected final MessageIDGenerator messageIDGenerator;

    protected final Executor taskExecutor;

    //host impl
    private final Map<String, Socket> sockets = new ConcurrentHashMap<>();
    private final Map<String, InputStream> inputStreams = new ConcurrentHashMap<>();
    private final Map<String, OutputStream> outputStreams = new ConcurrentHashMap<>();
    private final Map<String, ScheduledFuture<?>> timeoutTasks = new ConcurrentHashMap<>();
    private final Map<String, ScheduledFuture<?>> heartbeatTasks = new ConcurrentHashMap<>();

    //disconnect/reconnection impl
    private final ConcurrentMap<String, CompletableFuture<byte[]>> responseFutures = new ConcurrentHashMap<>();
    private final Map<String, CompletableFuture<Void>> reconnectingHosts = new ConcurrentHashMap<>();

    private final ScheduledExecutorService timeoutScheduler;

    @Value("${teravin.kone.heartbeat.interval}")
    private int heartbeatInterval;

    public KoneTcpClients(HostProperties hostProperties, DisconnectProperties disconnectProperties, TimeoutProperties timeoutProperties, MessageIDGenerator messageIDGenerator, Executor taskExecutor) {
        this.hostProperties = hostProperties;
        this.disconnectProperties = disconnectProperties;
        this.timeoutProperties = timeoutProperties;
        this.messageIDGenerator = messageIDGenerator;
        this.taskExecutor = taskExecutor;
        timeoutScheduler = Executors.newScheduledThreadPool(hostProperties.getHosts().size());
    }

    public abstract void sendDisconnectMessage(DisconnectCallDto disconnectCallDto) throws DecoderException;
    public abstract void sendDisconnectMessage(DisconnectCallDto disconnectCallDto, String connectionType) throws DecoderException;
    public abstract void sendHeartbeatMessage(String connectionType) throws DecoderException;

    @PostConstruct
    public void init() {
        hostProperties.getHosts().forEach((hostName, tcpHost) -> taskExecutor.execute(() -> connectToHost(hostName, tcpHost)));
    }

    @PreDestroy
    public void close() {
        try {
            sendPredefinedDisconnectMessage((short) 0);
            stopHeartbeatTasks();
        } catch (DecoderException | InterruptedException e) {
            throw new RuntimeException(e);
        }

        hostProperties.getHosts().forEach((hostName, tcpHost) -> {
            try {
                if (inputStreams.get(hostName) != null) inputStreams.get(hostName).close();
                if (outputStreams.get(hostName) != null) outputStreams.get(hostName).close();
                if (sockets.get(hostName) != null) sockets.get(hostName).close();
                if(timeoutTasks.get(hostName) != null) timeoutTasks.get(hostName).cancel(false);
                log.info("Closed connection for host: {}", hostName);
            } catch (Exception e) {
                log.error("Error closing connection for host: {}", hostName, e);
            }
        });
        timeoutScheduler.shutdown();
    }

    @Async
    private void connectToHost(String hostName, TcpHost tcpHost) {
        try {
            if(!sockets.containsKey(hostName) || sockets.get(hostName).isClosed()) {
                Socket socket = new Socket(tcpHost.getIp(), tcpHost.getPort());
                InputStream inputStream = socket.getInputStream();
                OutputStream outputStream = socket.getOutputStream();

                sockets.put(hostName, socket);
                inputStreams.put(hostName, inputStream);
                outputStreams.put(hostName, outputStream);
                startHeartbeatTasks(hostName);

                new Thread(() -> receiveData(inputStream, hostName)).start();

                log.info("Connected to {}", hostName);
            }

        } catch (Exception e) {
            if (!reconnectingHosts.containsKey(hostName)) reconnect(hostName);
        }
    }

    public void sendWoHeartbeat(MessageCall data, String connectionType) {
        stopHeartbeatTasks(connectionType);
        send(data, connectionType);
        startHeartbeatTasks(connectionType, heartbeatInterval);
    }

    public void send(MessageCall data, String connectionType){
        if(!reconnectingHosts.containsKey(connectionType)) {
            try {
                outputStreams.get(connectionType).write(data.getMessage());
                outputStreams.get(connectionType).flush();
                log.info("Sent data to {}: {}", connectionType, Hex.encodeHexString(data.getMessage()));
            } catch (Exception e) {
                log.error("Error sending data to host: {}, retrying connection", connectionType, e);
                terminateRequest(connectionType);
                reconnect(connectionType);
            }
        }
    }

    public void sendAll(MessageCall data) {
//        outputStreams.forEach((hostName, outputStream) -> {
//            send(data, hostName);
//        });
        sendWoHeartbeat(data, "primary");
        sendWoHeartbeat(data, "backup");
    }

    public void sendAndReceive(MessageCall data, String messageId, String connectionType, List<CompletableFuture<byte[]>> futures) {
        stopHeartbeatTasks(connectionType);
        if(!reconnectingHosts.containsKey(connectionType)) {

            CompletableFuture<byte[]> future = new CompletableFuture<>();
            responseFutures.put(messageId + connectionType, future);
            futures.add(future);

            try {
                outputStreams.get(connectionType).write(data.getMessage());
                outputStreams.get(connectionType).flush();
                log.info("sendAndReceive data to {}: {}", connectionType, Hex.encodeHexString(data.getMessage()));
            } catch (Exception e) {
                terminateRequest(connectionType);
                reconnect(connectionType);
            }
        }
        startHeartbeatTasks(connectionType, heartbeatInterval);
    }

    public CompletableFuture<List<byte[]>> sendAndReceiveAll(MessageCall data, String messageId) {
        List<CompletableFuture<byte[]>> futures = new ArrayList<>();

        log.info("Send Message with ID {}", messageId);
//        outputStreams.forEach((hostName, outputStream) -> {
//          sendAndReceive(data, messageId, hostName, futures);
//        });

        sendAndReceive(data, messageId, "primary", futures);
        sendAndReceive(data, messageId, "backup", futures);

        CountDownLatch latch = new CountDownLatch(1);
        CompletableFuture<List<byte[]>> timeoutFuture = new CompletableFuture<>();
        CompletableFuture<List<byte[]>> combinedFuture = CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> futures.stream()
                        .map(CompletableFuture::join)
                        .collect(Collectors.toList()));


        new Thread(() -> {
            try {
                boolean completedBeforeTimeout = latch.await(timeoutProperties.getRequestTimeout(), TimeUnit.MILLISECONDS);
                if (!completedBeforeTimeout) {
                    List<byte[]> results = futures.stream()
                            .map(future -> future.getNow(null))
                            .filter(Objects::nonNull)
                            .collect(Collectors.toList());
                    timeoutFuture.complete(results);
                    log.warn("Timeout occurred, returning available results");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                timeoutFuture.completeExceptionally(e);
            }
        }).start();

        combinedFuture.whenComplete((result, ex) -> latch.countDown());
        return combinedFuture.applyToEither(timeoutFuture, result -> {
            responseFutures.remove(messageId + "primary");
            responseFutures.remove(messageId + "backup");
            return result;
        });
    }

    private void receiveData(InputStream inputStream, String connectionType) {
        createOrReplaceHostTimeout(connectionType);

        try {
            byte[] buffer = new byte[1024];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                byte[] response = new byte[bytesRead];
                System.arraycopy(buffer, 0, response, 0, bytesRead);

                SubHeaderDto subHeaderDto = ByteConverter.toHeartBeatDto(response);
                if (subHeaderDto.getDestinationCall().equals("8002")) {
                    log.info("Heartbeat from {}: {}", connectionType, Hex.encodeHexString(response));
                } else {
                    TransportationCallDto transportationCallDto = ByteConverter.toTransportationCallDto(response);
                    log.info("Transportation Response Received with ID {}", transportationCallDto.getResponseId());
                    CompletableFuture<byte[]> future = responseFutures.remove(transportationCallDto.getResponseId() + connectionType);
                    if (future != null) {
                        future.complete(response);
                    }
                }

                createOrReplaceHostTimeout(connectionType);
            }
        } catch (Exception e) {
            log.error("Error receiving data from host: {}, retrying connection", connectionType, e);
            reconnect(connectionType);
            terminateRequest(connectionType);
        }
    }

    private void createOrReplaceHostTimeout(String connectionType) {
        ScheduledFuture<?> existingTask = timeoutTasks.get(connectionType);
        if (existingTask != null && !existingTask.isCancelled()) {
            existingTask.cancel(false);
        }

        ScheduledFuture<?> timeoutTask = timeoutScheduler.schedule(() -> {
            log.warn("No data received for {} milliseconds on {}", timeoutProperties.getHostTimeout(), connectionType);

            try {
                sendPredefinedDisconnectMessage((short) 0, connectionType);
                reconnect(connectionType);
            } catch (DecoderException e) {
                log.error("failed to send pre defined disconnect Message", e);
                throw new RuntimeException(e);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }, timeoutProperties.getHostTimeout(), TimeUnit.MILLISECONDS);

        timeoutTasks.put(connectionType, timeoutTask);
    }

    private void terminateRequest(String connectionType) {
        responseFutures.forEach((taskName, completableFuture) -> {
            if(taskName.endsWith(connectionType)) {
                CompletableFuture<byte[]> future = responseFutures.remove(taskName);
                if (future != null) {
                    future.complete(null);
                }
            }
        });
    }

    @Async
    private void reconnect(String connectionType) {
        reconnectingHosts.computeIfAbsent(connectionType, host -> {
            return CompletableFuture.runAsync(() -> {
                int retryCount = 0;
                int initialDelay = disconnectProperties.getMinDelay();
                int maxDelay = disconnectProperties.getMaxDelay();
                int baseDelay = disconnectProperties.getMinDelay() * 2;

                if (sockets.containsKey(connectionType)) {
                    try {
                        inputStreams.get(connectionType).close();
                        outputStreams.get(connectionType).close();
                        sockets.get(connectionType).close();
                    } catch (IOException ioException) {
                        log.error("Error closing connections for host: {}", connectionType, ioException);
                    }
                }

                try {
                    log.info("start reconnecting to host: {}, reconnect in {}ms", connectionType, initialDelay * Math.pow(2, retryCount));
                    Thread.sleep(initialDelay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }

                while (true) {

                    try {
                        connectToHost(connectionType, hostProperties.getHosts().get(connectionType));
                        Thread.sleep(1000);

                        if (sockets.containsKey(connectionType) && !sockets.get(connectionType).isClosed()) {
                            log.info("Reconnected to {}", connectionType);
                            reconnectingHosts.remove(connectionType);
                            break;
                        } else {
                            throw new Exception("Reconnection failed");
                        }
                    } catch (Exception e) {
                        log.error("Error reconnecting to host: {}, reconnect in {}ms", connectionType, baseDelay * Math.pow(2, retryCount), e);

                        long delay = Math.min(baseDelay * (int) Math.pow(2, retryCount), maxDelay);
                        retryCount++;

                        try {
                            Thread.sleep(delay);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                        }
                    }
                }
            });
        }).join();
    }

    private void startHeartbeatTasks(String connectionType) {
        startHeartbeatTasks(connectionType,0);
    }

    private void startHeartbeatTasks() {
        startHeartbeatTasks(0);
    }

    private void startHeartbeatTasks(int delay) {
        hostProperties.getHosts().forEach((connectionType, tcpHost) -> {
            startHeartbeatTasks(connectionType, delay);
        });
    }

    private void startHeartbeatTasks(String connectionType, int delay) {
        stopHeartbeatTasks(connectionType);
        ScheduledFuture<?> heartbeatTask = timeoutScheduler.scheduleAtFixedRate(
                () -> {
                    try {
                        sendHeartbeatMessage(connectionType);
                    } catch (DecoderException e) {
                        throw new RuntimeException(e);
                    }
                },
                delay,
                heartbeatInterval,
                TimeUnit.MILLISECONDS
        );
        heartbeatTasks.put(connectionType, heartbeatTask);
    }

    public void stopHeartbeatTasks(String connectionType) {
        ScheduledFuture<?> heartbeatTask = heartbeatTasks.get(connectionType);
        if (heartbeatTask != null && !heartbeatTask.isCancelled()) {
            heartbeatTask.cancel(false);
        }
    }

    public void stopHeartbeatTasks() {
        heartbeatTasks.forEach((hostName, heartbeatTask) -> {
            if (heartbeatTask != null && !heartbeatTask.isCancelled()) {
                heartbeatTask.cancel(false);
            }
        });
    }

    private void sendPredefinedDisconnectMessage(short code) throws DecoderException, InterruptedException {
        sendDisconnectMessage(new DisconnectCallDto(code));
        Thread.sleep(2000);
    }

    private void sendPredefinedDisconnectMessage(short code, String connectionType) throws DecoderException, InterruptedException {
        sendDisconnectMessage(new DisconnectCallDto(code), connectionType);
        Thread.sleep(2000);
    }
}

