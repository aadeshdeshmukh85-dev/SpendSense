package app;

import com.fasterxml.jackson.databind.*;
import org.springframework.stereotype.Component;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.Map;

@Component
class Risk {
    private final ObjectMapper mapper = new ObjectMapper();
    private final JsonNode forest;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build();

    Risk() throws Exception {
        try(var stream = Risk.class.getResourceAsStream("/forest.json")){
            forest = mapper.readTree(stream);
        }
    }
    int local(double amount, boolean abroad, int recent) {
        double[] x = {amount, abroad ? 1 : 0, recent};
        double sum = 0;
        for (JsonNode tree: forest) {
            JsonNode node = tree.get(0);
            while (node.get(0).asInt() >= 0) {
                boolean left = x[node.get(0).asInt()] <= node.get(1).asDouble();
                node = tree.get(node.get(left ? 2 : 3).asInt());
            }
            sum += node.get(4).asDouble();
        }
        return (int)Math.round(sum*100/forest.size());
    }
    int score(double amount, boolean abroad, int recent) {
        if ("true".equalsIgnoreCase(System.getenv("USE_FASTAPI"))) {
            try {
                String body = mapper.writeValueAsString(Map.of("amount",amount,"abroad",abroad,"recent",recent));
                var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:8000/score"))
                    .timeout(Duration.ofSeconds(2)).header("Content-Type","application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
                var response = http.send(req,HttpResponse.BodyHandlers.ofString());
                var result = mapper.readTree(response.body()).path("score");
                if(response.statusCode()==200 && result.isInt() && result.asInt()>=0 && result.asInt()<=100)
                    return result.asInt();
            } catch(InterruptedException e) { Thread.currentThread().interrupt(); }
              catch(Exception e) { System.err.println("Scoring service unavailable. Using embedded model."); }
        }
        return local(amount,abroad,recent);
    }
}
