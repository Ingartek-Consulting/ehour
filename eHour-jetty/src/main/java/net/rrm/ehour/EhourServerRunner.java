package net.rrm.ehour;

import net.rrm.ehour.appconfig.EhourHomeFinder;
import net.rrm.ehour.appconfig.EhourHomeUtil;

public class EhourServerRunner {

    private EhourServerRunner() {
    }

    public static void main(String[] args) throws Exception {
        startServer(args);
    }

    public static EhourServer startServer(String[] args) throws Exception {
        EhourHomeFinder.fixEhourHome();

        // log4j configuring
        // Log4j2 auto-configures from log4j2.xml or log4j2.properties on classpath

        String filename = args != null && args.length >= 1 ? args[0] : "${EHOUR_HOME}/conf/ehour.properties";

        EhourServer server = new EhourServer();
        server.start(filename);

        return server;
    }


}
