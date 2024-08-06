package com.teravin.kone.integration.rcgif.app.service;

import com.teravin.kone.integration.rcgif.app.component.MessageIDGenerator;
import com.teravin.kone.integration.rcgif.app.component.KoneTcpClients;
import com.teravin.kone.integration.rcgif.app.config.DisconnectProperties;
import com.teravin.kone.integration.rcgif.app.config.HostProperties;
import com.teravin.kone.integration.rcgif.app.config.TimeoutProperties;
import com.teravin.kone.integration.rcgif.app.converter.ByteConverter;
import com.teravin.kone.integration.rcgif.app.converter.MessageCallConverter;
import com.teravin.kone.integration.rcgif.app.domain.MessageCall;
import com.teravin.kone.integration.rcgif.app.dto.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.DecoderException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;

@Slf4j
@Service
@EnableConfigurationProperties({HostProperties.class, DisconnectProperties.class, TimeoutProperties.class})
public class MessageService extends KoneTcpClients {

    @Autowired
    public MessageService(MessageIDGenerator messageIDGenerator, HostProperties hostProperties, DisconnectProperties disconnectProperties, TimeoutProperties timeoutProperties, Executor taskExecutor) {
        super(hostProperties, disconnectProperties, timeoutProperties, messageIDGenerator, taskExecutor);
    }

    public TransportationCallResponseDto sendDestinationCallMessage(DestinationCallDto destinationCallDto) throws DecoderException, InterruptedException {
        String messageId = messageIDGenerator.generateIncrementalHex();

        MessageCall messageCall = MessageCallConverter.toDestinationMessageCall(destinationCallDto, messageId);
        try {
            log.info("SENDING DESTINATION_CALL MESSAGE");
            List<byte[]> responses = this.sendAndReceiveAll(messageCall, messageId).get();
            responses.removeIf(Objects::isNull);
            if (responses.isEmpty()) {
                throw new RuntimeException("No response received for DESTINATION_CALL message");
            }

            TransportationCallResponseDto transportationCallResponseDto = new TransportationCallResponseDto();
            for (byte[] response : responses) {
                TransportationCallDto transportationCallDto = ByteConverter.toTransportationCallDto(response);

                if (transportationCallDto.getResponseCode() == 9) {
                    transportationCallResponseDto.setBackupTransportationCallDto(transportationCallDto);
                } else {
                    transportationCallResponseDto.setPrimaryTransportationCallDto(transportationCallDto);
                }
            }

            return transportationCallResponseDto;

        } catch (ExecutionException e) {
            throw new RuntimeException("Error executing sendAndReceive", e);
        }
    }

    @Override
    public void sendDisconnectMessage(DisconnectCallDto disconnectCallDto) throws DecoderException {
        String messageId = messageIDGenerator.generateIncrementalHex();
        MessageCall messageCall = MessageCallConverter.toDisconnectMessageCall(disconnectCallDto, messageId);

        log.info("SENDING DISCONNECT MESSAGE");
        this.sendAll(messageCall);
    }

    @Override
    public void sendDisconnectMessage(DisconnectCallDto disconnectCallDto, String connectionType) throws DecoderException {
        String messageId = messageIDGenerator.generateIncrementalHex();
        MessageCall messageCall = MessageCallConverter.toDisconnectMessageCall(disconnectCallDto, messageId);

        log.info("SENDING DISCONNECT MESSAGE to {}", connectionType);
        this.sendWoHeartbeat(messageCall, connectionType);
    }

    @Override
    public void sendHeartbeatMessage(String connectionType) {
        try {
            MessageCall messageCall = MessageCallConverter.toHeartbeatMessageCall();
            log.info("SENDING HEARTBEAT MESSAGE to {}", connectionType);
            this.send(messageCall, connectionType);
        } catch (DecoderException e) {
            throw new RuntimeException("Error executing sendData", e);
        }
    }
}
