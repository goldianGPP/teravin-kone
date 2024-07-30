package com.teravin.kone.integration.rcgif.app.service;

import com.teravin.base.BusinessException;
import com.teravin.kone.integration.rcgif.app.MessageType;
import com.teravin.kone.integration.rcgif.app.domain.MessageCall;
import com.teravin.kone.integration.rcgif.app.dto.DestinationCallDto;
import com.teravin.kone.integration.rcgif.app.dto.DisconnectCallDto;
import com.teravin.kone.integration.rcgif.app.dto.TransportationCallDto;
import com.teravin.kone.integration.rcgif.app.utils.MessageCallUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.DecoderException;
import org.apache.commons.codec.binary.Hex;
import org.springframework.stereotype.Service;

import java.util.concurrent.CountDownLatch;

@Service
@Slf4j
public class SocketManagerService extends AbstractSocketManagerService{

    public TransportationCallDto sendDestinationCallMessage(DestinationCallDto destinationCallDto) throws DecoderException, InterruptedException {
        MessageCall messageCall = MessageCall.builder(MessageType.DESTINATION_CALL, this.koneSettings.getEndian())
                .nextValue(destinationCallDto.getTerminalId())
                .nextValue(destinationCallDto.getDestinationCallType())
                .nextValue(destinationCallDto.getCallState())
                .nextValue(destinationCallDto.getPassengerId())
                .nextValue(destinationCallDto.getSourceFloor())
                .nextValue(destinationCallDto.getSourceSide())
                .nextValue(destinationCallDto.getDestinationFloor())
                .nextValue(destinationCallDto.getDestinationSide())
                .nextValue(destinationCallDto.getNumberOfPassenger())
                .nextValue(destinationCallDto.getLift())
                .build();

        TransportationCallDto transportationCallDto;
        try {
            log.info("SENDING DESTINATION_CALL MESSAGE {}", Hex.encodeHexString(messageCall.getMessage()));
            this.schedulerService.stopScheduler();
            for (byte[] message : this.sendMessageWithResponse(messageCall)) {
                transportationCallDto = MessageCallUtils.toTransportationCallDto(message);
                if (transportationCallDto.getResponseCode() != 9){
                    this.sendHeartbeatMessage();
                    return transportationCallDto;
                }
            }
            throw new BusinessException("MSG-00001", "no available response");
        } catch (BusinessException e){
            DisconnectCallDto disconnectCallDto = new DisconnectCallDto();
            if (e.getCode().equalsIgnoreCase("SKT-00002")){
                disconnectCallDto.setReason((short) 0);
                disconnectCallDto.setReconnect(true);
                this.sendDisconnectMessage(disconnectCallDto);
            }
            else {
                disconnectCallDto.setReason((short) 0);
                disconnectCallDto.setReconnect(false);
                this.sendDisconnectMessage(disconnectCallDto);
            }
            throw e;
        }
    }

    public void sendDisconnectMessage(DisconnectCallDto disconnectCallDto) throws DecoderException, InterruptedException {
        CountDownLatch countDownLatch = new CountDownLatch(disconnectCallDto.isReconnect() ? 1 : 0);
        MessageCall messageCall = MessageCall.builder(MessageType.DISCONNECT_CALL, this.koneSettings.getEndian())
                .nextValue(disconnectCallDto.getReason())
                .build();

        log.info("SENDING DISCONNECT MESSAGE {}", Hex.encodeHexString(messageCall.getMessage()));
        this.schedulerService.stopScheduler();
        this.sendMessage(messageCall);
        Thread.sleep(500);
        this.disconnect(countDownLatch);

        try {
            countDownLatch.await();
            if (disconnectCallDto.isReconnect()){
                this.sendHeartbeatMessage();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    public void sendHeartbeatMessage() {
        this.schedulerService.heartBeatScheduler(() -> {
            try {
                MessageCall messageCall = MessageCall.builder(MessageType.HEART_BEAT, this.koneSettings.getEndian()).build();

                log.info("SENDING HEARTBEAT MESSAGE {}", Hex.encodeHexString(messageCall.getMessage()));
                this.sendMessage(messageCall);
            } catch (DecoderException e) {
                throw new RuntimeException(e);
            } catch (BusinessException e){
                this.schedulerService.stopScheduler();
            }
        }, this.koneSettings.getHeartbeat());

    }
}
