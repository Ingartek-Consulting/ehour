package net.rrm.ehour.ui.listener;

import net.rrm.ehour.appconfig.EhourHomeUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

/**
 * @author thies (Thies Edeling - thies@te-con.nl)
 *         Created on: 1/23/11 - 2:17 AM
 */
public class EnvInitListener implements ServletContextListener {
    private static final Logger LOG = LogManager.getLogger(EnvInitListener.class);

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        String home = getEhourHomePath(sce);

        if (StringUtils.isBlank(home)) {
            throw new IllegalArgumentException("EHOUR_HOME environment variable or context parameter not defined - exiting");
        }

        EhourHomeUtil.setEhourHome(home);

        configureLog4j();

        LOG.info("EHOUR_HOME set to " + home);
    }

    private String getEhourHomePath(ServletContextEvent sce) {
        String home = EhourHomeUtil.getEhourHome();

        if (StringUtils.isBlank(home)) {
            home = sce.getServletContext().getInitParameter(EhourHomeUtil.EHOUR_HOME);
        }

        return home;
    }

    private void configureLog4j() {
        // Log4j2 auto-configures from log4j2.xml or log4j2.properties on classpath
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
    }
}
