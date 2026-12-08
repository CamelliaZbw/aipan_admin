package net.xdclass.controller;

import net.xdclass.service.StreamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/chat")
public class StreamController {

    @Autowired
    private StreamService streamService;

    @PostMapping(value = "/stream" , produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> ChatStream(@RequestHeader("token") String token, @RequestBody String message) {
        return streamService.handleChatStream(token, message);
    }
}
