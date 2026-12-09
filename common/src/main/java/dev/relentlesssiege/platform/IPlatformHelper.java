package dev.relentlesssiege.platform;

import java.nio.file.Path;

/** The few things the shared code needs from the mod loader. */
public interface IPlatformHelper {
    /** Name of the loader, for log messages. */
    String getPlatformName();

    /** The game's config directory. */
    Path getConfigDir();
}
