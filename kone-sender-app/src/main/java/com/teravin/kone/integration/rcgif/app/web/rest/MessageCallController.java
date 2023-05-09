package com.teravin.kone.integration.rcgif.app.web.rest;

import com.teravin.kone.integration.rcgif.app.dto.DestinationCallDto;
import com.teravin.kone.integration.rcgif.app.dto.DisconnectCallDto;
import com.teravin.kone.integration.rcgif.app.dto.TransportationCallDto;
import com.teravin.kone.integration.rcgif.app.service.SocketManagerService;
import org.apache.commons.codec.DecoderException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/message")
public class MessageCallController {

    @Autowired
    private SocketManagerService socketManagerService;

    @PostMapping("/send")
    public TransportationCallDto sendMessage(@RequestBody DestinationCallDto destinationCallDto) throws DecoderException, InterruptedException {
        return socketManagerService.sendDestinationCallMessage(destinationCallDto);
    }

    @PostMapping("send/disconnect")
    public void sendMessage(@RequestBody DisconnectCallDto disconnectCallDto) throws DecoderException, InterruptedException {
        socketManagerService.sendDisconnectMessage(disconnectCallDto);
    }
}
