package net.rrm.ehour.update;

import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.jetty.server.Request;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.handler.AbstractHandler;
import org.junit.jupiter.api.Test;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

import static org.junit.Assert.assertEquals;

public class LatestVersionFetcherHttpImplTest {
    @Test
    public void should_get_latest_version_number() throws Exception {
        Server server = new Server(8100);
        server.setHandler(new AbstractHandler() {
            @Override
            public void handle(String target, Request baseRequest, HttpServletRequest request, HttpServletResponse response) throws IOException, ServletException {
                response.setContentType("text/html;charset=utf-8");
                response.setStatus(HttpServletResponse.SC_OK);
                baseRequest.setHandled(true);
                response.getWriter().println("1.2.1");
            }
        });

        server.start();

        LatestVersionFetcherHttpImpl fetcherHttp = new LatestVersionFetcherHttpImpl("http://localhost:8100/");
        Optional<String> latestVersionNumber = fetcherHttp.getLatestVersionNumber("1.3", true);

        server.stop();


        assertEquals("1.2.1", StringUtils.chomp(latestVersionNumber.get()));
    }
}
