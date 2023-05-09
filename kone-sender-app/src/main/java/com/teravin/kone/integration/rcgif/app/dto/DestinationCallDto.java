package com.teravin.kone.integration.rcgif.app.dto;

import com.teravin.kone.integration.rcgif.app.EndianSize;
import lombok.Getter;
import lombok.Setter;
import org.apache.commons.codec.DecoderException;
import org.apache.commons.codec.binary.Hex;

import java.math.BigInteger;
import java.nio.ByteBuffer;

@Setter
@Getter
public class DestinationCallDto extends SubHeaderDto{

    private short terminalId;

    private short destinationCallType;

    private byte callState;

    private String passengerId;

    private byte sourceFloor;

    private byte sourceSide;

    private byte destinationFloor;

    private byte destinationSide;

    private byte numberOfPassanger;

    private byte lift;
}
