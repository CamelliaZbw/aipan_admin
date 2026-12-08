package net.xdclass.service.impl;

import lombok.extern.slf4j.Slf4j;
import net.xdclass.config.WebClientConfig;
import net.xdclass.service.StreamService;
import net.xdclass.util.JsonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class StreamServiceImpl implements StreamService {
    @Autowired
    private WebClient webClient;

    @Autowired
    private WebClientConfig webClientConfig;

    @Override
    public Flux<String> handleChatStream(String token, String message) {
        Map<String , Object> body = new HashMap<>();
        body.put("message", message);

        return sendRequest(webClientConfig.getChatStreamPath() , body , token);

    }

    private Flux<String> sendRequest(String chatStreamPath, Map<String, Object> body, String token) {
        try{
            String requestBodyJson = JsonUtil.obj2Json(body);

            WebClient.RequestBodySpec requestBodySpec = webClient.post()
                    .uri(chatStreamPath)
                    .contentType(MediaType.APPLICATION_JSON);

            if (token != null) {
                requestBodySpec.header("token", token);
            }

            return requestBodySpec.bodyValue(requestBodyJson)
                    .retrieve()
                    .bodyToFlux(String.class)
                    .doOnError(error -> log.error("error:{}", error))
                    .doOnComplete(() -> log.info("completed"));

        }catch (Exception e){
            log.error("error:{}", e);
            return Flux.just("invalid request");
        }
    }
}
