package com.teravin.kone.integration.rcgif.app.component;

import com.teravin.kone.integration.rcgif.app.config.DisconnectProperties;
import com.teravin.kone.integration.rcgif.app.config.HostProperties;
import com.teravin.kone.integration.rcgif.app.converter.ByteConverter;
import com.teravin.kone.integration.rcgif.app.domain.MessageCall;
import com.teravin.kone.integration.rcgif.app.domain.TcpHost;
import com.teravin.kone.integration.rcgif.app.dto.SubHeaderDto;
import com.teravin.kone.integration.rcgif.app.dto.TransportationCallDto;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Hex;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

@Slf4j
@Data
@Component
@EnableConfigurationProperties({HostProperties.class, DisconnectProperties.class})
public class TcpClients {

    @Autowired
    private HostProperties hostProperties;

    @Autowired
    private DisconnectProperties disconnectProperties;

    private final Map<String, Socket> sockets = new HashMap<>();
    private final Map<String, InputStream> inputStreams = new HashMap<>();
    private final Map<String, OutputStream> outputStreams = new HashMap<>();
    private final ConcurrentMap<String, CompletableFuture<byte[]>> responseFutures = new ConcurrentHashMap<>();
    private final Map<String, CompletableFuture<Void>> reconnectingHosts = new ConcurrentHashMap<>();

    private static final int RECONNECT_DELAY = 5000;

    @PostConstruct
    public void init() {
        hostProperties.getHosts().forEach(this::connectToHost);
    }

    public void sendData(MessageCall data) {
//        outputStreams.forEach((hostName, outputStream) -> {
//            if(!reconnectingHosts.containsKey(hostName)) {
//                try {
//                    outputStream.write(data.getMessage());
//                    outputStream.flush();
//                    log.info("Sent data to {}: {}", hostName, Hex.encodeHexString(data.getMessage()));
//                } catch (Exception e) {
//                    log.error("Error sending data to host: {}, retrying connection", hostName, e);
//                    terminateRequest(hostName);
//                    reconnect(hostName);
//                }
//            }
//        });

        if(!reconnectingHosts.containsKey("primary")) {
            try {
                outputStreams.get("primary").write(data.getMessage());
                outputStreams.get("primary").flush();
                log.info("Sent data to primary: {}", Hex.encodeHexString(data.getMessage()));
            } catch (Exception e) {
                log.error("Error sending data to host: {}, retrying connection", "primary", e);
                terminateRequest("primary");
                reconnect("primary");
            }
        }

        if(!reconnectingHosts.containsKey("backup")) {
            try {
                outputStreams.get("backup").write(data.getMessage());
                outputStreams.get("backup").flush();
                log.info("Sent data to backup: {}", Hex.encodeHexString(data.getMessage()));
            } catch (Exception e) {
                log.error("Error sending data to host: {}, retrying connection", "backup", e);
                terminateRequest("backup");
                reconnect("backup");
            }
        }
    }

    public CompletableFuture<List<byte[]>> sendAndReceive(MessageCall data, String messageId) {
        List<CompletableFuture<byte[]>> futures = new ArrayList<>();

        log.info("Send Message with ID {}", messageId);
//        outputStreams.forEach((hostName, outputStream) -> {
//            if(!reconnectingHosts.containsKey(hostName)) {
//
//                CompletableFuture<byte[]> future = new CompletableFuture<>();
//                responseFutures.put(messageId + hostName, future);
//                futures.add(future);
//
//                try {
//                    outputStream.write(data.getMessage());
//                    outputStream.flush();
//                    log.info("sendAndReceive data to {}: {}", hostName, Hex.encodeHexString(data.getMessage()));
//                } catch (Exception e) {
//                    terminateRequest(hostName);
//                    reconnect(hostName);
//                }
//            }
//        });

        if(!reconnectingHosts.containsKey("primary")) {

            CompletableFuture<byte[]> future = new CompletableFuture<>();
            responseFutures.put(messageId + "primary", future);
            futures.add(future);

            try {
                outputStreams.get("primary").write(data.getMessage());
                outputStreams.get("primary").flush();
                log.info("sendAndReceive data to primary: {}", Hex.encodeHexString(data.getMessage()));
            } catch (Exception e) {
                terminateRequest("primary");
                reconnect("primary");
            }
        }

        if(!reconnectingHosts.containsKey("backup")) {

            CompletableFuture<byte[]> future = new CompletableFuture<>();
            responseFutures.put(messageId + "backup", future);
            futures.add(future);

            try {
                outputStreams.get("backup").write(data.getMessage());
                outputStreams.get("backup").flush();
                log.info("sendAndReceive data to backup: {}", Hex.encodeHexString(data.getMessage()));
            } catch (Exception e) {
                terminateRequest("backup");
                reconnect("backup");
            }
        }

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> futures.stream()
                        .map(CompletableFuture::join)
                        .collect(Collectors.toList()));
    }

    private void receiveData(InputStream inputStream, String connectionType) {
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
            }
        } catch (Exception e) {
            log.error("Error receiving data from host: {}, retrying connection", connectionType, e);
            reconnect(connectionType);
            terminateRequest(connectionType);
        }
    }

    private void connectToHost(String hostName, TcpHost tcpHost) {
        try {
            if(!sockets.containsKey(hostName) || sockets.get(hostName).isClosed()) {
                Socket socket = new Socket(tcpHost.getIp(), tcpHost.getPort());
                InputStream inputStream = socket.getInputStream();
                OutputStream outputStream = socket.getOutputStream();

                sockets.put(hostName, socket);
                inputStreams.put(hostName, inputStream);
                outputStreams.put(hostName, outputStream);

                new Thread(() -> receiveData(inputStream, hostName)).start();

                log.info("Connected to {}", hostName);
            }
        } catch (Exception e) {
            reconnect(hostName);
        }
    }

    @PreDestroy
    public void close() {
        hostProperties.getHosts().forEach((hostName, tcpHost) -> {
            try {
                if (inputStreams.get(hostName) != null) inputStreams.get(hostName).close();
                if (outputStreams.get(hostName) != null) outputStreams.get(hostName).close();
                if (sockets.get(hostName) != null) sockets.get(hostName).close();
                log.info("Closed connection for host: {}", hostName);
            } catch (Exception e) {
                log.error("Error closing connection for host: {}", hostName, e);
            }
        });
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

    private void reconnect(String connectionType) {
        reconnectingHosts.computeIfAbsent(connectionType, host -> {
            return CompletableFuture.runAsync(() -> {
                int retryCount = 0;
                int maxDelay = disconnectProperties.getMaxDelay();
                int baseDelay = disconnectProperties.getMinDelay();
                int initialDelay = disconnectProperties.getMinDelay();

                try {
                    log.info("start reconnecting to host: {}, reconnect in {}ms", connectionType, baseDelay * Math.pow(2, retryCount));
                    Thread.sleep(initialDelay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }

                while (true) {
                    try {
                        if (sockets.containsKey(connectionType)) {
                            try {
                                inputStreams.get(connectionType).close();
                                outputStreams.get(connectionType).close();
                                sockets.get(connectionType).close();
                            } catch (IOException ioException) {
                                log.error("Error closing connections for host: {}", connectionType, ioException);
                            }
                        }


                        connectToHost(connectionType, hostProperties.getHosts().get(connectionType));
                        Thread.sleep(1000);

                        // Check if reconnection was successful
                        if (sockets.containsKey(connectionType) && !sockets.get(connectionType).isClosed()) {
                            log.info("Reconnected to {}", connectionType);
                            reconnectingHosts.remove(connectionType); // Remove from map when done
                            break; // Exit the loop if connection is successful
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
}

