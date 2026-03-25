package net.rrm.ehour.update;

import java.util.Optional;

public interface LatestVersionFetcher {
    Optional<String> getLatestVersionNumber(String currentVersion, boolean isScheduled);
}
