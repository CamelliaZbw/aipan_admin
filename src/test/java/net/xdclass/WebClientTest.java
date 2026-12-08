package net.xdclass;

import lombok.extern.slf4j.Slf4j;
import net.xdclass.util.JsonUtil;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@SpringBootTest
@Slf4j
public class WebClientTest {

    @Test
    public void WebClient(){
        Map<String, Object> body = new HashMap<>();
        body.put("url", "https://www.runoob.com/python3/python3-function.html");
        body.put("summary_type", "简洁点");
        body.put("language", "中文");

        String json = JsonUtil.obj2Json(body);
        log.info(json);

        //创建WebClient
        WebClient webClient = WebClient.builder()
                .baseUrl("http://localhost:8000")
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_OCTET_STREAM_VALUE)
                .build();

        Flux<String> resposnse = webClient.post()
                .uri("/api/document/stream")
                .bodyValue(json)
                .retrieve()
                .bodyToFlux(String.class);

        resposnse.subscribe(chunk -> {
            log.info("chunk:{}",chunk);
        } , error -> {
            log.error("error:{}", error);
        }, () ->{
            log.info("completed完成");
        });

        resposnse.blockLast(Duration.ofSeconds(300));
    }
}
