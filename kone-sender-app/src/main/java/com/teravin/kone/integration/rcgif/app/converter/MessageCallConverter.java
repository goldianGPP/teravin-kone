package com.teravin.kone.integration.rcgif.app.converter;

import com.teravin.kone.integration.rcgif.app.EndianSize;
import com.teravin.kone.integration.rcgif.app.domain.MessageCall;
import com.teravin.kone.integration.rcgif.app.dto.DestinationCallDto;
import com.teravin.kone.integration.rcgif.app.dto.DisconnectCallDto;
import com.teravin.kone.integration.rcgif.app.dto.HeaderDto;
import com.teravin.kone.integration.rcgif.app.dto.SubHeaderDto;
import org.apache.commons.codec.DecoderException;

public class MessageCallConverter {

    public static MessageCall toDestinationMessageCall(DestinationCallDto destinationCallDto, String messageId) throws DecoderException {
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

        return MessageCall.builder(headerDto, subHeaderDto)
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
    }

    public static MessageCall toDisconnectMessageCall(DisconnectCallDto disconnectCallDto, String messageId) throws DecoderException {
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

        return MessageCall.builder(headerDto, subHeaderDto)
                .nextValue(disconnectCallDto.getReason())
                .build();
    }

    public static MessageCall toHeartbeatMessageCall() throws DecoderException {
        HeaderDto headerDto = new HeaderDto();
        headerDto.setEndian(EndianSize.BIG.getEndian());
        headerDto.setLength("00000011");
        headerDto.setAppDestinationCall("8000");
        headerDto.setDestinationCall("8002");
        return MessageCall.builder(headerDto)
                .build();
    }
}
