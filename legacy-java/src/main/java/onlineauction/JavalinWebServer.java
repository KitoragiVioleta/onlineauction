package onlineauction;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.staticfiles.Location;
import io.javalin.util.JavalinBindException;
import java.math.BigDecimal;
import java.util.Objects;

/** Єдиний адаптер між Javalin/Jackson і MVC-застосунком. */
public final class JavalinWebServer implements WebServer {
    private final ObjectMapper objectMapper = createObjectMapper();
    private Javalin app;

    @Override
    public void start(OnlineAuctionController controller, int port) {
        Objects.requireNonNull(controller, "Контролер не може бути null");
        app = Javalin.create(config -> config.staticFiles.add(staticFiles -> {
            staticFiles.hostedPath = "/";
            staticFiles.directory = "/public";
            staticFiles.location = Location.CLASSPATH;
        }));

        app.get("/api/onlineauction", context -> writeResponse(context, controller.readBids()));
        app.post("/api/onlineauction", context -> {
            AddBidRequest request = readRequest(context, AddBidRequest.class);
            OnlineAuctionWebResponse response = request == null
                    ? controller.invalidRequest()
                    : controller.addBid(request.bidId(), request.amount(),
                            request.bidderId(), request.bidderName());
            writeResponse(context, response);
        });
        app.put("/api/onlineauction/{id}", context -> {
            UpdateBidRequest request = readRequest(context, UpdateBidRequest.class);
            OnlineAuctionWebResponse response = request == null
                    ? controller.invalidRequest()
                    : controller.updateBid(context.pathParam("id"), request.amount(),
                            request.bidderId(), request.bidderName());
            writeResponse(context, response);
        });
        app.delete("/api/onlineauction/{id}", context ->
                writeResponse(context, controller.deleteBid(context.pathParam("id"))));
        try {
            app.start("localhost", port);
        } catch (JavalinBindException exception) {
            throw new WebServerStartupException("Не вдалося прив’язати вебсервер до порту", exception);
        }
    }

    void stop() {
        if (app != null) {
            app.stop();
        }
    }

    private <T> T readRequest(Context context, Class<T> requestType) {
        try {
            return objectMapper.readValue(context.body(), requestType);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    private static ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.coercionConfigFor(BigDecimal.class)
                .setCoercion(CoercionInputShape.String, CoercionAction.Fail);
        mapper.coercionConfigFor(String.class)
                .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail);
        return mapper;
    }

    private void writeResponse(Context context, OnlineAuctionWebResponse response)
            throws JsonProcessingException {
        context.status(response.statusCode())
                .contentType("application/json; charset=utf-8")
                .result(objectMapper.writeValueAsString(response.body()));
    }

    public record AddBidRequest(String bidId, BigDecimal amount, String bidderId, String bidderName) {
    }

    public record UpdateBidRequest(BigDecimal amount, String bidderId, String bidderName) {
    }
}
