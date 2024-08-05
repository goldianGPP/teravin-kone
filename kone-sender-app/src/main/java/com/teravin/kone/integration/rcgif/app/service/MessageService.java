package com.teravin.kone.integration.rcgif.app.service;

import com.teravin.kone.integration.rcgif.app.EndianSize;
import com.teravin.kone.integration.rcgif.app.component.MessageIDGenerator;
import com.teravin.kone.integration.rcgif.app.component.TcpClients;
import com.teravin.kone.integration.rcgif.app.config.MessageHeadersProperties;
import com.teravin.kone.integration.rcgif.app.converter.ByteConverter;
import com.teravin.kone.integration.rcgif.app.domain.MessageCall;
import com.teravin.kone.integration.rcgif.app.dto.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.DecoderException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import javax.annotation.PreDestroy;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ScheduledFuture;

@Slf4j
@Service
@EnableConfigurationProperties({MessageHeadersProperties.class})
public class MessageService {

    @Autowired
    private TcpClients tcpClients;

    @Autowired
    private MessageHeadersProperties messageHeadersProperties;

    @Autowired
    private MessageIDGenerator messageIDGenerator;

    @Autowired
    private TaskScheduler taskScheduler;

    private ScheduledFuture<?> heartbeatFuture;

    @Value("${teravin.kone.heartbeat.interval}")
    private int heartbeatInterval = 5000;

    public TransportationCallDto sendDestinationCallMessage(DestinationCallDto destinationCallDto) throws DecoderException, InterruptedException {
        String messageId = messageIDGenerator.generateIncrementalHex();

        HeaderDto headerDto = new HeaderDto();
        headerDto.setEndian(EndianSize.BIG.getEndian());
        headerDto.setLength("00000038");
        headerDto.setAppDestinationCall("8000");
        headerDto.setDestinationCall("8000");

        SubHeaderDto subHeaderDto = new SubHeaderDto();
        subHeaderDto.setApplicationMessageType("0001");
        subHeaderDto.setMajorVersion("01");
        subHeaderDto.setMinorVersion("00");
        subHeaderDto.setMessageId(messageId);
        subHeaderDto.setResponseId("00000000");

        MessageCall messageCall = MessageCall.builder(headerDto, subHeaderDto)
                .nextValue(destinationCallDto.getTerminalId())
                .nextValue(destinationCallDto.getDestinationCallType())
                .nextValue(destinationCallDto.getCallState())
                .nextValue(destinationCallDto.getPassengerId())
                .nextValue(destinationCallDto.getSourceFloor())
                .nextValue(destinationCallDto.getSourceSide())
                .nextValue(destinationCallDto.getDestinationFloor())
                .nextValue(destinationCallDto.getDestinationSide())
                .nextValue(destinationCallDto.getNumberOfPassenger())
                .nextValue((byte) Integer.parseInt(destinationCallDto.getLift(), 2))
                .build();

        try {
            log.info("SENDING DESTINATION_CALL MESSAGE");
            restartHeartbeat();
            List<byte[]> responses = tcpClients.sendAndReceive(messageCall, messageId).get();
            responses.removeIf(Objects::isNull);
            if (responses.isEmpty()) {
                throw new RuntimeException("No response received for DESTINATION_CALL message");
            }

            TransportationCallDto transportationCallDto = new TransportationCallDto();
            for (byte[] response : responses) {
                transportationCallDto = ByteConverter.toTransportationCallDto(response);
            }
            return transportationCallDto;

        } catch (ExecutionException e) {
            throw new RuntimeException("Error executing sendAndReceive", e);
        }
    }

    public void sendDisconnectMessage(DisconnectCallDto disconnectCallDto) throws DecoderException, InterruptedException {
        String messageId = messageIDGenerator.generateIncrementalHex();

        HeaderDto headerDto = new HeaderDto();
        headerDto.setEndian(EndianSize.BIG.getEndian());
        headerDto.setLength("0000001f");
        headerDto.setAppDestinationCall("8000");
        headerDto.setDestinationCall("8000");

        SubHeaderDto subHeaderDto = new SubHeaderDto();
        subHeaderDto.setApplicationMessageType("0066");
        subHeaderDto.setProtocolVersion("0001");
        subHeaderDto.setMessageId(messageId);
        subHeaderDto.setResponseId("00000000");

        MessageCall messageCall = MessageCall.builder(headerDto, subHeaderDto)
                .nextValue(disconnectCallDto.getReason())
                .build();

        log.info("SENDING DISCONNECT MESSAGE");
        restartHeartbeat();
        tcpClients.sendData(messageCall);
    }

    public void sendHeartbeatMessage() {
        HeaderDto headerDto = new HeaderDto();
        headerDto.setEndian(EndianSize.BIG.getEndian());
        headerDto.setLength("00000011");
        headerDto.setAppDestinationCall("8000");
        headerDto.setDestinationCall("8002");

        try {
            MessageCall messageCall = MessageCall.builder(headerDto)
                    .build();
            log.info("SENDING HEARTBEAT MESSAGE");
            tcpClients.sendData(messageCall);
        } catch (DecoderException e) {
            throw new RuntimeException("Error executing sendData", e);
        }
    }

    @Scheduled(fixedDelayString = "${teravin.kone.heartbeat.interval}")
    public void heartbeatTask() {
        sendHeartbeatMessage();
    }

    private void restartHeartbeat() {
        startHeartbeatScheduler();
        stopHeartbeatScheduler();
    }

    public void startHeartbeatScheduler() {
        if (heartbeatFuture == null || heartbeatFuture.isCancelled()) {
            heartbeatFuture = taskScheduler.scheduleWithFixedDelay(this::heartbeatTask, heartbeatInterval);
            log.info("Heartbeat scheduler started");
        }
    }

    public void stopHeartbeatScheduler() {
        if (heartbeatFuture != null && !heartbeatFuture.isCancelled()) {
            heartbeatFuture.cancel(true);
            log.info("Heartbeat scheduler stopped");
        }
    }

    @PreDestroy
    public void cleanUp() {
        stopHeartbeatScheduler();
    }
}
